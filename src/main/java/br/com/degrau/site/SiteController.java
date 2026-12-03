package br.com.degrau.site;

import br.com.degrau.common.Textos;
import br.com.degrau.config.AppProperties;
import br.com.degrau.empresa.Empresa;
import br.com.degrau.seo.Cabecalho;
import br.com.degrau.seo.DadosEstruturados;
import br.com.degrau.seo.Formatos;
import br.com.degrau.seo.Html;
import br.com.degrau.seo.ItemTrilha;
import br.com.degrau.seo.Json;
import br.com.degrau.seo.Modelo;
import br.com.degrau.seo.PaginaVaga;
import br.com.degrau.seo.Slugs;
import br.com.degrau.seo.VagaSeo;
import br.com.degrau.vaga.StatusVaga;
import br.com.degrau.vaga.Vaga;
import br.com.degrau.vaga.VagaRepository;
import br.com.degrau.vaga.VagaService;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * Páginas públicas montadas no servidor para o Google (SEO):
 * <ul>
 *   <li>/vaga/{slug}-{id}: vaga completa em HTML + JobPosting + breadcrumb. Endereços antigos levam 301.</li>
 *   <li>Vaga encerrada: sem JobPosting, com noindex; depois de 45 dias (ou removida pela moderação) responde 410.</li>
 *   <li>/, /vagas, /para-empresas, /termos, /privacidade: título, descrição, canonical e Open Graph.</li>
 *   <li>/sitemap.xml e /robots.txt.</li>
 * </ul>
 */
@Controller
public class SiteController {

    /** Depois desse tempo encerrada, a vaga responde 410 (removida de vez). */
    private static final int DIAS_ATE_410 = 45;

    private final VagaService vagaService;
    private final VagaRepository vagas;
    private final AppProperties props;
    private final BuscasSeo buscas;
    private final Map<String, String> modelos = new ConcurrentHashMap<>();

    public SiteController(VagaService vagaService, VagaRepository vagas, AppProperties props, BuscasSeo buscas) {
        this.vagaService = vagaService;
        this.vagas = vagas;
        this.props = props;
        this.buscas = buscas;
    }

    // ------------------------------------------------------------------ páginas de busca (SEO)

    /** /vagas/estagio, /vagas/estagio/ti, /vagas/estagio/ti/belo-horizonte-mg, /vagas/remoto... */
    @GetMapping(value = {"/vagas/{a}", "/vagas/{a}/{b}", "/vagas/{a}/{b}/{c}"}, produces = MediaType.TEXT_HTML_VALUE)
    @ResponseBody
    public ResponseEntity<String> paginaDeBusca(HttpServletRequest request) {
        String caminho = request.getRequestURI();
        Optional<BuscasSeo.Pagina> achada = buscas.pagina(caminho);
        if (achada.isEmpty()) {
            String conteudo = "<div class=\"vazio\" style=\"margin:24px 0 72px\"><strong>Nenhuma vaga aberta aqui agora.</strong>"
                    + "<span>As vagas mudam todo dia. Veja todas as vagas abertas.</span>"
                    + "<a class=\"botao botao-primario\" href=\"/vagas\">Ver vagas abertas</a></div>";
            String pagina = Modelo.de(modelo("static/busca.html"))
                    .titulo("Nenhuma vaga aberta | " + props.nome())
                    .regiao("SEO", "<meta name=\"robots\" content=\"noindex, follow\">")
                    .regiao("CONTEUDO", conteudo)
                    .html();
            return html(HttpStatus.NOT_FOUND, pagina);
        }
        BuscasSeo.Pagina p = achada.get();
        if (!caminho.equals(p.caminho())) {
            return redirecionar(p.caminho(), request.getQueryString());
        }
        String titulo = BuscasSeo.titulo(p);
        List<ItemTrilha> trilha = BuscasSeo.trilha(p);
        String tags = Cabecalho.tags(props.nome(), props.url(), p.caminho(), titulo, BuscasSeo.descricao(p),
                p.indexavel(), List.of(Json.escrever(DadosEstruturados.trilha(trilha, props.url(), p.caminho()))),
                null);
        String pagina = Modelo.de(modelo("static/busca.html"))
                .titulo(titulo + " (" + p.vagas().size() + ") | " + props.nome())
                .regiao("SEO", tags)
                .regiao("TRILHA", PaginaVaga.trilha(trilha))
                .regiao("CONTEUDO", buscas.conteudo(p, LocalDateTime.now()))
                .html();
        return html(HttpStatus.OK, pagina);
    }

    // ------------------------------------------------------------------ página da vaga

    @GetMapping(value = "/vaga/{trecho}", produces = MediaType.TEXT_HTML_VALUE)
    @ResponseBody
    public ResponseEntity<String> vaga(@PathVariable String trecho, HttpServletRequest request) {
        Long id = Slugs.idNoFinal(trecho);
        Optional<Vaga> encontrada = id == null ? Optional.empty() : vagaService.qualquer(id);
        if (encontrada.isEmpty()) {
            return html(HttpStatus.NOT_FOUND, paginaVagaSemConteudo(
                    "<div class=\"vazio\" style=\"margin:24px 0 72px\"><strong>Esta vaga não existe.</strong>"
                            + "<span>O endereço pode estar errado ou a vaga foi removida.</span>"
                            + "<a class=\"botao botao-primario\" href=\"/vagas\">Ver vagas abertas</a></div>",
                    "Vaga não encontrada"));
        }
        Vaga v = encontrada.get();
        if (!request.getRequestURI().equals(v.getCaminho())) {
            return redirecionar(v.getCaminho(), request.getQueryString());
        }

        LocalDateTime agora = LocalDateTime.now();
        VagaSeo seo = paraSeo(v);
        String maisVagas = "/vagas?area=" + v.getArea().name();
        List<ItemTrilha> trilha = List.of(
                new ItemTrilha("Início", "/"),
                new ItemTrilha("Vagas", "/vagas"),
                new ItemTrilha(v.getArea().getRotulo(), maisVagas),
                new ItemTrilha(v.getTitulo(), null));

        if (v.isPublica(agora)) {
            String titulo = tituloDaVaga(v);
            String descricao = Cabecalho.resumo(v.getNivel().getRotulo() + " na " + v.getEmpresaNome() + " ("
                    + seo.local() + "). " + seo.salarioTexto() + ". " + v.getDescricao(), 155);
            String tags = Cabecalho.tags(props.nome(), props.url(), v.getCaminho(), titulo, descricao, true,
                    List.of(Json.escrever(DadosEstruturados.jobPosting(seo, props.url())),
                            Json.escrever(DadosEstruturados.trilha(trilha, props.url(), v.getCaminho()))),
                    null);
            String pagina = Modelo.de(modelo("static/vaga.html"))
                    .titulo(titulo + " | " + props.nome())
                    .regiao("SEO", tags)
                    .regiao("TRILHA", PaginaVaga.trilha(trilha))
                    .regiao("VAGA", PaginaVaga.conteudo(seo, agora))
                    .html();
            return html(HttpStatus.OK, pagina);
        }

        // Vaga fora do ar: nada de JobPosting (regra do Google) e fora do índice
        LocalDateTime fim = v.getStatus() != StatusVaga.ATIVA ? v.getAtualizadaEm() : v.getExpiraEm();
        boolean removidaDeVez = v.getStatus() == StatusVaga.REMOVIDA || fim.isBefore(agora.minusDays(DIAS_ATE_410));
        String titulo = "Vaga encerrada: " + v.getTitulo();
        String tags = Cabecalho.tags(props.nome(), props.url(), v.getCaminho(), titulo,
                "Esta vaga não está mais aberta. Veja outras vagas de " + v.getArea().getRotulo() + ".", false,
                List.of(), null);
        String pagina = Modelo.de(modelo("static/vaga.html"))
                .titulo(titulo + " | " + props.nome())
                .regiao("SEO", tags)
                .regiao("TRILHA", PaginaVaga.trilha(trilha))
                .regiao("VAGA", PaginaVaga.encerrada(seo, maisVagas, "Ver vagas de " + v.getArea().getRotulo()))
                .html();
        return html(removidaDeVez ? HttpStatus.GONE : HttpStatus.OK, pagina);
    }

    /** Endereço antigo /vaga.html?id=12 leva para o novo. */
    @GetMapping("/vaga.html")
    public ResponseEntity<String> vagaAntiga(@RequestParam(required = false) String id) {
        Long numero = Slugs.idNoFinal(id);
        Optional<Vaga> v = numero == null ? Optional.empty() : vagaService.qualquer(numero);
        return v.map(vaga -> redirecionar(vaga.getCaminho(), null)).orElseGet(() -> redirecionar("/vagas", null));
    }

    // ------------------------------------------------------------------ páginas fixas com SEO

    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    @ResponseBody
    public ResponseEntity<String> inicio() {
        String titulo = props.nome() + ": vagas de estágio, trainee e júnior para começar a carreira";
        String descricao = "Vagas de estágio, trainee, júnior e jovem aprendiz em um só lugar. Filtre por área, nível "
                + "e cidade e candidate-se em um clique. Grátis para candidatos.";
        String pagina = paginaFixa("static/index.html", "/", titulo, titulo, descricao, true,
                List.of(Json.escrever(DadosEstruturados.organizacao(props.nome(), props.url())),
                        Json.escrever(DadosEstruturados.site(props.nome(), props.url()))));
        return html(HttpStatus.OK, Modelo.de(pagina).regiao("BUSCAS", buscas.populares(16)).html());
    }

    @GetMapping(value = "/vagas", produces = MediaType.TEXT_HTML_VALUE)
    @ResponseBody
    public ResponseEntity<String> buscaDeVagas(HttpServletRequest request) {
        // Combinações de filtros (?area=...&nivel=...) não entram no índice: o canonical aponta para /vagas
        boolean comFiltros = request.getQueryString() != null && !request.getQueryString().isBlank();
        String titulo = "Vagas de estágio, trainee e júnior";
        String pagina = paginaFixa("static/vagas.html", "/vagas", titulo + " | " + props.nome(), titulo,
                "Busque vagas de estágio, trainee, júnior e jovem aprendiz por área, nível, modelo de trabalho e cidade.",
                !comFiltros, List.of());
        return html(HttpStatus.OK, Modelo.de(pagina).regiao("BUSCAS", buscas.populares(24)).html());
    }

    @GetMapping(value = "/para-empresas", produces = MediaType.TEXT_HTML_VALUE)
    @ResponseBody
    public ResponseEntity<String> paraEmpresas() {
        String titulo = "Publique vagas de estágio e júnior grátis";
        return html(HttpStatus.OK, paginaFixa("static/para-empresas.html", "/para-empresas",
                titulo + " | " + props.nome(), titulo,
                "Publique vagas de estágio, trainee, júnior e jovem aprendiz de graça e receba candidatos no seu painel.",
                true, List.of()));
    }

    @GetMapping(value = "/termos", produces = MediaType.TEXT_HTML_VALUE)
    @ResponseBody
    public ResponseEntity<String> termos() {
        return html(HttpStatus.OK, paginaFixa("static/termos.html", "/termos", "Termos de Uso | " + props.nome(),
                "Termos de Uso", "Termos de uso da plataforma " + props.nome() + ".", true, List.of()));
    }

    @GetMapping(value = "/privacidade", produces = MediaType.TEXT_HTML_VALUE)
    @ResponseBody
    public ResponseEntity<String> privacidade() {
        return html(HttpStatus.OK, paginaFixa("static/privacidade.html", "/privacidade",
                "Política de Privacidade | " + props.nome(), "Política de Privacidade",
                "Como o " + props.nome() + " trata seus dados pessoais, conforme a LGPD.", true, List.of()));
    }

    /** Um único endereço por página: os antigos .html levam 301 para o endereço limpo. */
    @GetMapping({"/index.html", "/vagas.html", "/para-empresas.html", "/termos.html", "/privacidade.html"})
    public ResponseEntity<String> enderecosAntigos(HttpServletRequest request) {
        String caminho = request.getRequestURI().replace(".html", "");
        return redirecionar(caminho.equals("/index") ? "/" : caminho, request.getQueryString());
    }

    // ------------------------------------------------------------------ sitemap e robots

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    @ResponseBody
    public String sitemap() {
        StringBuilder xml = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
                .append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");
        for (String pagina : List.of("/", "/vagas", "/para-empresas")) {
            xml.append("  <url><loc>").append(props.url()).append(pagina).append("</loc></url>\n");
        }
        for (BuscasSeo.Pagina p : buscas.indexaveis()) {
            xml.append("  <url><loc>").append(props.url()).append(Html.esc(p.caminho())).append("</loc>")
                    .append("<lastmod>").append(Formatos.iso(p.ultimaAlteracao())).append("</lastmod></url>\n");
        }
        // lastmod = última alteração real da vaga (o Google pede para não mudar sem motivo)
        List<Vaga> publicas = vagaService.publicasParaSitemap(PageRequest.of(0, 45000));
        for (Vaga v : publicas) {
            xml.append("  <url><loc>").append(props.url()).append(Html.esc(v.getCaminho())).append("</loc>")
                    .append("<lastmod>").append(Formatos.iso(v.getAtualizadaEm())).append("</lastmod></url>\n");
        }
        return xml.append("</urlset>\n").toString();
    }

    @GetMapping(value = "/robots.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    @ResponseBody
    public String robots() {
        return String.join("\n",
                "User-agent: *",
                "Allow: /",
                // as páginas usam esses dados; o Google precisa conseguir buscá-los ao renderizar
                "Allow: /api/vagas",
                "Allow: /api/config",
                "Disallow: /api/",
                // combinações infinitas de filtros da busca interna
                "Disallow: /vagas?",
                "Disallow: /painel-candidato.html",
                "Disallow: /painel-empresa.html",
                "Disallow: /admin.html",
                "Disallow: /pagamento.html",
                "",
                "Sitemap: " + props.url() + "/sitemap.xml",
                "");
    }

    // ------------------------------------------------------------------ apoio

    private String paginaFixa(String arquivo, String caminho, String titulo, String tituloOg, String descricao,
            boolean indexar, List<String> jsonLd) {
        String tags = Cabecalho.tags(props.nome(), props.url(), caminho, tituloOg, descricao, indexar, jsonLd,
                props.verificacaoGoogle());
        return Modelo.de(modelo(arquivo)).titulo(titulo).regiao("SEO", tags).html();
    }

    private String paginaVagaSemConteudo(String conteudo, String titulo) {
        String tags = "<meta name=\"robots\" content=\"noindex, follow\">";
        return Modelo.de(modelo("static/vaga.html"))
                .titulo(titulo + " | " + props.nome())
                .regiao("SEO", tags)
                .regiao("VAGA", conteudo)
                .html();
    }

    /** "Estágio em Desenvolvimento Back-end – Orbi Sistemas – Belo Horizonte" (padrão do guia de SEO). */
    private static String tituloDaVaga(Vaga v) {
        String local = v.getCidade() != null ? v.getCidade() : "Remoto";
        return v.getTitulo() + " – " + v.getEmpresaNome() + " – " + local;
    }

    private static VagaSeo paraSeo(Vaga v) {
        Empresa e = v.getEmpresa();
        return new VagaSeo(
                v.getId(), v.getCaminho(), v.getTitulo(),
                v.getEmpresaNome(),
                e != null ? e.getSite() : null,
                e != null ? e.getLogoUrl() : null,
                e != null && e.isVerificada(),
                e != null ? e.getDescricao() : null,
                null,
                v.getArea().name(), v.getArea().getRotulo(),
                v.getNivel().name(), v.getNivel().getRotulo(),
                v.getModelo().name(), v.getModelo().getRotulo(),
                v.getContrato().name(), v.getContrato().getRotulo(), v.getContrato().getSchemaOrg(),
                v.getCidade(), v.getEstado(), v.getSalarioMin(), v.getSalarioMax(),
                Textos.listaTags(v.getTecnologias()),
                v.getDescricao(), v.getRequisitos(), v.getBeneficios(), v.getLinkExterno(),
                v.isDestaqueAtivo(LocalDateTime.now()),
                v.getCriadaEm(), v.getAtualizadaEm(), v.getExpiraEm());
    }

    private ResponseEntity<String> html(HttpStatus status, String corpo) {
        return ResponseEntity.status(status)
                .contentType(new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8))
                .body(corpo);
    }

    /** 301 preservando a query (ex.: ?utm_source=google_jobs_apply, que o Google acrescenta). */
    private ResponseEntity<String> redirecionar(String caminho, String query) {
        URI destino;
        try {
            destino = URI.create(caminho + (query == null || query.isBlank() ? "" : "?" + query));
        } catch (IllegalArgumentException e) {
            destino = URI.create(caminho);
        }
        return ResponseEntity.status(HttpStatus.MOVED_PERMANENTLY).location(destino).build();
    }

    private String modelo(String caminho) {
        return modelos.computeIfAbsent(caminho, SiteController::ler);
    }

    private static String ler(String caminho) {
        try (InputStream in = new ClassPathResource(caminho).getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Arquivo não encontrado: " + caminho, e);
        }
    }
}
