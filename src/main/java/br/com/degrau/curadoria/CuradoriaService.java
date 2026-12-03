package br.com.degrau.curadoria;

import br.com.degrau.common.ApiException;
import br.com.degrau.importador.Classificador;
import br.com.degrau.importador.HtmlTexto;
import br.com.degrau.vaga.StatusVaga;
import br.com.degrau.vaga.Vaga;
import br.com.degrau.vaga.VagaService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

/**
 * Ajuda nas vagas curadas: lê o link de uma vaga para preencher o formulário e, todo dia, confere se as vagas
 * curadas ainda estão abertas no site da empresa. Na dúvida (site fora do ar, bloqueio), a vaga continua no ar.
 */
@Service
public class CuradoriaService {

    private static final Logger log = LoggerFactory.getLogger(CuradoriaService.class);

    public record Encerrada(Long id, String titulo, String empresa, String motivo) {
    }

    public record Conferencia(int conferidas, int semResposta, List<Encerrada> encerradas) {
    }

    private static final Pattern FRASES_ENCERRADA = Pattern.compile(
            "vaga (foi )?encerrada|vagas? (esta )?encerrad|processo seletivo (foi )?encerrado|inscricoes encerradas|"
                    + "candidaturas encerradas|(esta )?vaga nao esta mais disponivel|vaga (nao existe mais|expirada|"
                    + "indisponivel|nao encontrada)|oportunidade (encerrada|nao esta mais disponivel)|"
                    + "job is no longer available|position (has been|is) (filled|closed)|"
                    + "no longer accepting applications|this job (has expired|is closed)|job not found");
    private static final Pattern ID_NO_LINK = Pattern.compile("\\d{4,}");

    private final LeitorDeLink leitor;
    private final JsonMapper json;
    private final VagaService vagaService;
    private final AtomicBoolean conferindo = new AtomicBoolean(false);

    @PersistenceContext
    private EntityManager em;

    public CuradoriaService(LeitorDeLink leitor, JsonMapper json, VagaService vagaService) {
        this.leitor = leitor;
        this.json = json;
        this.vagaService = vagaService;
    }

    private static final Pattern GREENHOUSE = Pattern.compile(
            "greenhouse\\.io/(?:embed/job_app\\?for=)?([a-z0-9_-]+)/jobs/(\\d{5,})", Pattern.CASE_INSENSITIVE);
    private static final Pattern GREENHOUSE_EMBED = Pattern.compile(
            "greenhouse\\.io/embed/job_app\\?(?:[^\"'\\s]*&)?for=([a-z0-9_-]+)[^\"'\\s]*?token=(\\d{5,})",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern LEVER = Pattern.compile(
            "jobs\\.(?:eu\\.)?lever\\.co/([a-z0-9_.-]+)/([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})",
            Pattern.CASE_INSENSITIVE);

    public ExtratorVaga.Sugestao lerLink(String url) {
        String link = url.trim();
        // Link direto do Greenhouse ou do Lever: nem precisa abrir a página
        ExtratorVaga.Sugestao direta = viaApi(link, link);
        if (direta != null) {
            return direta;
        }
        LeitorDeLink.Pagina pagina = leitor.ler(link);
        if (pagina.status() == 404 || pagina.status() == 410) {
            throw ApiException.invalido("Essa página não existe mais (a vaga pode ter sido encerrada).");
        }
        if (pagina.status() >= 400) {
            throw ApiException.invalido("O site respondeu com erro " + pagina.status()
                    + ". Alguns sites bloqueiam leitura automática; nesse caso preencha à mão.");
        }
        // Site da empresa com Greenhouse ou Lever por trás (ex.: carreiras.ifood.com.br)
        ExtratorVaga.Sugestao porTras = viaApi(pagina.urlFinal() + " " + pagina.html(), link);
        if (porTras != null) {
            return porTras;
        }
        return ExtratorVaga.extrair(pagina.html(), link, json);
    }

    /** Se o texto tiver um link de vaga do Greenhouse ou do Lever, busca a vaga pela API pública deles. */
    private ExtratorVaga.Sugestao viaApi(String texto, String linkOriginal) {
        try {
            Matcher gh = GREENHOUSE.matcher(texto);
            Matcher ghEmbed = GREENHOUSE_EMBED.matcher(texto);
            String quadro = null;
            String id = null;
            while (gh.find()) {
                // numa página com várias vagas, prefere a que tem o mesmo número do link colado
                if (quadro == null || linkOriginal.contains(gh.group(2))) {
                    quadro = gh.group(1).toLowerCase(java.util.Locale.ROOT);
                    id = gh.group(2);
                }
                if (linkOriginal.contains(id)) {
                    break;
                }
            }
            if (quadro == null && ghEmbed.find()) {
                quadro = ghEmbed.group(1).toLowerCase(java.util.Locale.ROOT);
                id = ghEmbed.group(2);
            }
            if (quadro != null && !quadro.equals("embed")) {
                LeitorDeLink.Pagina vaga = leitor.ler("https://boards-api.greenhouse.io/v1/boards/" + quadro + "/jobs/" + id);
                if (vaga.status() == 200) {
                    LeitorDeLink.Pagina info = leitor.ler("https://boards-api.greenhouse.io/v1/boards/" + quadro);
                    String empresa = info.status() == 200 ? json.readTree(info.html()).path("name").asString("") : "";
                    ExtratorVaga.Sugestao s = ExtratorVaga.deGreenhouse(json.readTree(vaga.html()), empresa, linkOriginal);
                    s.avisos().add(0, "Essa empresa usa Greenhouse (identificador \"" + quadro
                            + "\"). Adicione no Importador para as vagas dela chegarem sozinhas todo dia.");
                    return s;
                }
            }
            Matcher lv = LEVER.matcher(texto);
            if (lv.find()) {
                String site = lv.group(1).toLowerCase(java.util.Locale.ROOT);
                LeitorDeLink.Pagina vaga = leitor.ler("https://api.lever.co/v0/postings/" + site + "/" + lv.group(2));
                if (vaga.status() != 200) {
                    vaga = leitor.ler("https://api.eu.lever.co/v0/postings/" + site + "/" + lv.group(2));
                }
                if (vaga.status() == 200) {
                    ExtratorVaga.Sugestao s = ExtratorVaga.deLever(json.readTree(vaga.html()), "", linkOriginal);
                    s.avisos().add(0, "Essa empresa usa Lever (identificador \"" + site
                            + "\"). Adicione no Importador para as vagas dela chegarem sozinhas todo dia.");
                    return s;
                }
            }
        } catch (RuntimeException e) {
            log.debug("Curadoria: leitura pela API falhou, usando a página: {}", e.getMessage());
        }
        return null;
    }

    @Scheduled(cron = "${app.curadoria.cron:0 30 7 * * *}", zone = "America/Sao_Paulo")
    public void conferirTodoDia() {
        try {
            Conferencia c = conferirLinks();
            log.info("Curadoria: {} vaga(s) curada(s) conferida(s), {} sem resposta, {} encerrada(s)",
                    c.conferidas(), c.semResposta(), c.encerradas().size());
        } catch (RuntimeException e) {
            log.error("Curadoria: falha ao conferir links: {}", e.getMessage());
        }
    }

    /** Confere as vagas curadas no ar (não as do importador, que já se atualizam sozinhas). */
    public Conferencia conferirLinks() {
        if (!conferindo.compareAndSet(false, true)) {
            throw ApiException.conflito("A conferência já está rodando. Aguarde um pouco.");
        }
        try {
            int conferidas = 0;
            int semResposta = 0;
            List<Encerrada> encerradas = new ArrayList<>();
            for (Vaga v : curadasNoAr()) {
                conferidas++;
                String motivo;
                try {
                    motivo = motivoPelaApi(v.getLinkExterno());
                    if (motivo == null) {
                        motivo = motivoEncerramento(v.getLinkExterno(), leitor.ler(v.getLinkExterno()));
                    }
                } catch (RuntimeException falhaDeRede) {
                    semResposta++;
                    continue;
                }
                if (motivo != null) {
                    vagaService.encerrarImportada(v.getId());
                    encerradas.add(new Encerrada(v.getId(), v.getTitulo(), v.getEmpresaNome(), motivo));
                    log.info("Curadoria: vaga {} encerrada ({})", v.getId(), motivo);
                }
                pausa();
            }
            return new Conferencia(conferidas, semResposta, encerradas);
        } finally {
            conferindo.set(false);
        }
    }

    List<Vaga> curadasNoAr() {
        return em.createQuery("select v from Vaga v where v.status = :ativa and v.empresa is null "
                + "and v.linkExterno is not null and v.id not in "
                + "(select i.vagaId from VagaImportada i where i.vagaId is not null) order by v.id", Vaga.class)
                .setParameter("ativa", StatusVaga.ATIVA)
                .setMaxResults(300)
                .getResultList();
    }

    /** Motivo para encerrar, ou null se a vaga parece continuar aberta (ou se não dá para ter certeza). */
    String motivoEncerramento(String linkOriginal, LeitorDeLink.Pagina pagina) {
        int status = pagina.status();
        if (status == 404 || status == 410) {
            return "a página da vaga não existe mais (erro " + status + ")";
        }
        if (status >= 400) {
            return null; // bloqueio ou site fora do ar: não dá para saber
        }
        if (ExtratorVaga.validadeVencida(pagina.html(), json)) {
            return "a data de validade da vaga passou";
        }
        String texto = Classificador.normalizar(HtmlTexto.paraTexto(pagina.html()));
        Matcher frase = FRASES_ENCERRADA.matcher(texto);
        if (frase.find()) {
            return "a página diz \"" + frase.group() + "\"";
        }
        Matcher id = ID_NO_LINK.matcher(caminho(linkOriginal));
        if (id.find() && !pagina.urlFinal().contains(id.group())) {
            return "o link agora leva para outra página (a vaga saiu do ar)";
        }
        return null;
    }

    /** Link direto de Greenhouse ou Lever: a API deles diz com certeza se a vaga ainda existe. */
    private String motivoPelaApi(String link) {
        Matcher gh = GREENHOUSE.matcher(link);
        if (gh.find()) {
            int status = leitor.ler("https://boards-api.greenhouse.io/v1/boards/" + gh.group(1) + "/jobs/"
                    + gh.group(2)).status();
            return status == 404 ? "a vaga saiu do quadro do Greenhouse da empresa" : null;
        }
        Matcher lv = LEVER.matcher(link);
        if (lv.find() && !link.contains(".eu.")) {
            int status = leitor.ler("https://api.lever.co/v0/postings/" + lv.group(1) + "/" + lv.group(2)).status();
            return status == 404 ? "a vaga saiu do quadro do Lever da empresa" : null;
        }
        return null;
    }

    private static String caminho(String url) {
        try {
            String c = URI.create(url.trim()).getPath();
            return c == null ? "" : c;
        } catch (RuntimeException e) {
            return "";
        }
    }

    private static void pausa() {
        try {
            Thread.sleep(800);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
