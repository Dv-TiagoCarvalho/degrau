package br.com.degrau.importador;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Service;

/**
 * Acha a página de vagas de uma empresa pelo nome: testa os identificadores mais prováveis no Greenhouse e no Lever
 * (ex.: "C6 Bank" → c6bank, c6-bank, c6bankcarreiras...) e mostra quantas vagas de início de carreira cada uma tem.
 */
@Service
public class BuscaEmpresas {

    public record Achado(String empresaNome, TipoFonte tipo, String identificador, String pagina, int vagas,
            int vagasDeEntrada, boolean jaCadastrada) {
    }

    public record Sugestao(String empresaNome, TipoFonte tipo, String identificador, boolean jaCadastrada) {
    }

    /** Empresas brasileiras conferidas que publicam vagas de início de carreira pelo Greenhouse ou Lever. */
    private static final List<Sugestao> CATALOGO = List.of(
            new Sugestao("iFood", TipoFonte.GREENHOUSE, "ifoodcarreiras", false),
            new Sugestao("BTG Pactual", TipoFonte.GREENHOUSE, "btgpactual", false),
            new Sugestao("C6 Bank", TipoFonte.GREENHOUSE, "c6bank", false),
            new Sugestao("Banco Inter", TipoFonte.GREENHOUSE, "inter", false),
            new Sugestao("XP Inc.", TipoFonte.GREENHOUSE, "xpinc", false),
            new Sugestao("Stone", TipoFonte.GREENHOUSE, "stone", false),
            new Sugestao("Wildlife Studios", TipoFonte.GREENHOUSE, "wildlifestudios", false),
            new Sugestao("Agibank", TipoFonte.GREENHOUSE, "agibank", false),
            new Sugestao("QuintoAndar", TipoFonte.GREENHOUSE, "quintoandar", false),
            new Sugestao("VTEX", TipoFonte.GREENHOUSE, "vtex", false),
            new Sugestao("BEES", TipoFonte.GREENHOUSE, "bees", false),
            new Sugestao("Blip", TipoFonte.GREENHOUSE, "blip-global", false),
            new Sugestao("Arco Educação", TipoFonte.GREENHOUSE, "arcoeducacao", false),
            new Sugestao("Wellhub (Gympass)", TipoFonte.GREENHOUSE, "gympass", false),
            new Sugestao("EBANX", TipoFonte.GREENHOUSE, "ebanx", false),
            new Sugestao("Neon", TipoFonte.LEVER, "neon", false),
            new Sugestao("Insider One", TipoFonte.LEVER, "insiderone", false),
            new Sugestao("CI&T", TipoFonte.LEVER, "ciandt", false));

    private static final List<String> SUFIXOS = List.of("", "carreiras", "careers", "br", "brasil", "jobs", "global",
            "-br", "-brasil", "-careers", "-carreiras");

    private final ClienteAts cliente;
    private final FonteVagasRepository fontes;

    public BuscaEmpresas(ClienteAts cliente, FonteVagasRepository fontes) {
        this.cliente = cliente;
        this.fontes = fontes;
    }

    public List<Sugestao> sugestoes() {
        return CATALOGO.stream()
                .map(s -> new Sugestao(s.empresaNome(), s.tipo(), s.identificador(),
                        fontes.findByTipoAndIdentificador(s.tipo(), s.identificador()).isPresent()))
                .toList();
    }

    public List<Achado> procurar(String nome) {
        String limpo = nome == null ? "" : nome.trim();
        if (limpo.length() < 2) {
            return List.of();
        }
        Map<String, TipoFonte> tentativas = new LinkedHashMap<>();
        for (Sugestao s : CATALOGO) {
            if (Classificador.normalizar(s.empresaNome()).contains(Classificador.normalizar(limpo))) {
                tentativas.put(s.tipo() + ":" + s.identificador(), s.tipo());
            }
        }
        boolean principal = true;
        for (String base : bases(limpo)) {
            // sufixos só no formato principal ("c6bank"); nos outros formatos testa só o nome puro
            for (String sufixo : principal ? SUFIXOS : List.of("")) {
                String id = base + sufixo;
                if (id.length() <= 60) {
                    tentativas.putIfAbsent(TipoFonte.GREENHOUSE + ":" + id, TipoFonte.GREENHOUSE);
                    tentativas.putIfAbsent(TipoFonte.LEVER + ":" + id, TipoFonte.LEVER);
                }
            }
            principal = false;
        }
        List<Achado> achados = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(12)) {
            List<Future<Achado>> futuros = new ArrayList<>();
            tentativas.forEach((chave, tipo) -> {
                String id = chave.substring(chave.indexOf(':') + 1);
                futuros.add(pool.submit(() -> testar(limpo, tipo, id)));
            });
            for (Future<Achado> f : futuros) {
                try {
                    Achado a = f.get(40, TimeUnit.SECONDS);
                    if (a != null) {
                        achados.add(a);
                    }
                } catch (Exception semResultado) {
                    // identificador inexistente ou site lento: ignora
                }
            }
        }
        achados.sort(Comparator.comparingInt(Achado::vagasDeEntrada).reversed()
                .thenComparing(Comparator.comparingInt(Achado::vagas).reversed()));
        return achados.size() > 8 ? achados.subList(0, 8) : achados;
    }

    private Achado testar(String nome, TipoFonte tipo, String id) {
        try {
            List<VagaExterna> vagas = cliente.buscar(tipo, id);
            if (vagas.isEmpty()) {
                return null;
            }
            int entrada = (int) vagas.stream()
                    .filter(v -> Classificador.nivel(v.titulo()).isPresent() && Classificador.noBrasil(v.local()))
                    .count();
            String empresa = CATALOGO.stream()
                    .filter(s -> s.tipo() == tipo && s.identificador().equals(id))
                    .map(Sugestao::empresaNome).findFirst().orElse(nome);
            return new Achado(empresa, tipo, id, tipo.pagina(id), vagas.size(), entrada,
                    fontes.findByTipoAndIdentificador(tipo, id).isPresent());
        } catch (RuntimeException naoExiste) {
            return null;
        }
    }

    /** "C6 Bank" → [c6bank, c6-bank, c6_bank, c6]; "Arco Educação" → [arcoeducacao, arco-educacao, ...]. */
    static Set<String> bases(String nome) {
        String n = Classificador.normalizar(nome)
                .replaceAll("\\b(s\\.?a\\.?|ltda|inc|group|grupo|brasil|brazil)\\b", " ")
                .replaceAll("[^a-z0-9 ]", " ").trim().replaceAll("\\s+", " ");
        Set<String> bases = new LinkedHashSet<>();
        if (n.isEmpty()) {
            return bases;
        }
        String[] palavras = n.split(" ");
        bases.add(String.join("", palavras));
        if (palavras.length > 1) {
            bases.add(String.join("-", palavras));
            bases.add(String.join("_", palavras));
            bases.add(palavras[0]);
        }
        return bases;
    }
}
