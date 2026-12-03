package br.com.degrau.site;

import br.com.degrau.seo.Formatos;
import br.com.degrau.seo.Html;
import br.com.degrau.seo.ItemTrilha;
import br.com.degrau.seo.PaginaVaga;
import br.com.degrau.seo.Slugs;
import br.com.degrau.vaga.Area;
import br.com.degrau.vaga.Nivel;
import br.com.degrau.vaga.Vaga;
import br.com.degrau.vaga.VagaService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

/**
 * Páginas de busca para o Google: uma por combinação de nível, área e local que tenha vagas abertas, como
 * /vagas/estagio, /vagas/estagio/ti e /vagas/estagio/ti/belo-horizonte-mg. Só entram no índice e no sitemap as que
 * têm pelo menos {@value #MINIMO_INDEXAR} vagas: página quase vazia faz o Google confiar menos no site inteiro.
 */
@Service
public class BuscasSeo {

    public static final int MINIMO_INDEXAR = 3;
    private static final long CACHE_MS = 10 * 60 * 1000L;
    private static final int MAX_VAGAS_NA_PAGINA = 60;

    /** Uma página de busca: os filtros e as vagas que ela mostra. */
    public record Pagina(String caminho, Nivel nivel, Area area, String localSlug, String localNome, String uf,
            boolean remoto, List<Vaga> vagas, boolean repetida) {

        /**
         * Entra no índice com pelo menos {@value #MINIMO_INDEXAR} vagas e sem repetir exatamente a lista de uma página
         * mais geral (com poucas vagas, /vagas/ti e /vagas/estagio/ti costumam ser iguais, e o Google trata como
         * conteúdo duplicado). Quando as listas ficarem diferentes, a página entra sozinha.
         */
        public boolean indexavel() {
            return vagas.size() >= MINIMO_INDEXAR && !repetida;
        }

        public LocalDateTime ultimaAlteracao() {
            return vagas.stream().map(Vaga::getAtualizadaEm).max(Comparator.naturalOrder()).orElse(LocalDateTime.now());
        }
    }

    private record Local(String slug, String nome, String uf, boolean remoto) {
    }

    private static final Map<Nivel, String> SLUG_NIVEL = new EnumMap<>(Map.of(
            Nivel.ESTAGIO, "estagio",
            Nivel.APRENDIZ, "jovem-aprendiz",
            Nivel.TRAINEE, "trainee",
            Nivel.JUNIOR, "junior"));

    private static final Map<Nivel, String> FRASE_NIVEL = new EnumMap<>(Map.of(
            Nivel.ESTAGIO, "de estágio",
            Nivel.APRENDIZ, "de jovem aprendiz",
            Nivel.TRAINEE, "de trainee",
            Nivel.JUNIOR, "júnior"));

    private static final Map<Area, String[]> AREAS = new EnumMap<>(Area.class);

    static {
        AREAS.put(Area.TECNOLOGIA, new String[] {"ti", "TI"});
        AREAS.put(Area.DADOS, new String[] {"dados", "dados e IA"});
        AREAS.put(Area.DESIGN, new String[] {"design", "design e UX"});
        AREAS.put(Area.PRODUTO, new String[] {"produto", "produto e projetos"});
        AREAS.put(Area.MARKETING, new String[] {"marketing", "marketing"});
        AREAS.put(Area.VENDAS, new String[] {"vendas", "vendas"});
        AREAS.put(Area.ATENDIMENTO, new String[] {"atendimento", "atendimento e suporte"});
        AREAS.put(Area.ADMINISTRATIVO, new String[] {"administrativo", "administração"});
        AREAS.put(Area.FINANCEIRO, new String[] {"financeiro", "finanças"});
        AREAS.put(Area.RH, new String[] {"rh", "RH"});
        AREAS.put(Area.ENGENHARIA, new String[] {"engenharia", "engenharia"});
        AREAS.put(Area.SAUDE, new String[] {"saude", "saúde"});
        AREAS.put(Area.EDUCACAO, new String[] {"educacao", "educação"});
        AREAS.put(Area.JURIDICO, new String[] {"juridico", "direito"});
        AREAS.put(Area.LOGISTICA, new String[] {"logistica", "logística"});
        // OUTRAS fica de fora: "outras áreas" não é algo que alguém pesquise
    }

    private final VagaService vagaService;
    private volatile Map<String, Pagina> cache = Map.of();
    private volatile long cacheEm = 0;

    public BuscasSeo(VagaService vagaService) {
        this.vagaService = vagaService;
    }

    public Optional<Pagina> pagina(String caminho) {
        return Optional.ofNullable(paginas().get(caminho.toLowerCase(Locale.ROOT).replaceAll("/+$", "")));
    }

    /** As páginas que entram no índice, das com mais vagas para as com menos. */
    public List<Pagina> indexaveis() {
        return paginas().values().stream().filter(Pagina::indexavel)
                .sorted(Comparator.comparingInt((Pagina p) -> p.vagas().size()).reversed()
                        .thenComparing(Pagina::caminho))
                .toList();
    }

    public void limparCache() {
        cacheEm = 0;
    }

    private Map<String, Pagina> paginas() {
        long agora = System.currentTimeMillis();
        if (agora - cacheEm > CACHE_MS) {
            synchronized (this) {
                if (agora - cacheEm > CACHE_MS) {
                    cache = montar(vagaService.publicasParaSitemap(PageRequest.of(0, 45000)));
                    cacheEm = System.currentTimeMillis();
                }
            }
        }
        return cache;
    }

    static Map<String, Pagina> montar(List<Vaga> publicas) {
        LocalDateTime agora = LocalDateTime.now();
        Map<String, List<Vaga>> porCaminho = new HashMap<>();
        Map<String, Object[]> filtros = new HashMap<>();
        for (Vaga v : publicas) {
            Nivel n = v.getNivel();
            Area a = AREAS.containsKey(v.getArea()) ? v.getArea() : null;
            List<Local> locais = new ArrayList<>();
            locais.add(null);
            if (v.getCidade() != null && !v.getCidade().isBlank() && v.getEstado() != null && v.getEstado().length() == 2) {
                String uf = v.getEstado().toUpperCase(Locale.ROOT);
                locais.add(new Local(Slugs.slug(v.getCidade()) + "-" + uf.toLowerCase(Locale.ROOT), v.getCidade().trim(),
                        uf, false));
            }
            if (v.getModelo() == br.com.degrau.vaga.Modelo.REMOTO) {
                locais.add(new Local("remoto", "Remoto", null, true));
            }
            for (Nivel nn : new Nivel[] {null, n}) {
                for (Area aa : a == null ? new Area[] {null} : new Area[] {null, a}) {
                    for (Local ll : locais) {
                        if (nn == null && aa == null && ll == null) {
                            continue;
                        }
                        String caminho = caminho(nn, aa, ll == null ? null : ll.slug());
                        porCaminho.computeIfAbsent(caminho, k -> new ArrayList<>()).add(v);
                        filtros.putIfAbsent(caminho, new Object[] {nn, aa, ll});
                    }
                }
            }
        }
        Map<String, Pagina> resultado = new LinkedHashMap<>();
        Comparator<Vaga> ordem = Comparator.comparing((Vaga v) -> !v.isDestaqueAtivo(agora))
                .thenComparing(Vaga::getCriadaEm, Comparator.reverseOrder());
        porCaminho.forEach((caminho, lista) -> {
            Object[] f = filtros.get(caminho);
            Nivel nn = (Nivel) f[0];
            Area aa = (Area) f[1];
            Local l = (Local) f[2];
            String ls = l == null ? null : l.slug();
            // repetida: alguma página com um filtro a menos tem exatamente as mesmas vagas
            boolean repetida = false;
            for (String pai : new String[] {
                    nn == null ? null : caminho(null, aa, ls),
                    aa == null ? null : caminho(nn, null, ls),
                    ls == null ? null : caminho(nn, aa, null)}) {
                if (pai != null && !pai.equals("/vagas") && porCaminho.containsKey(pai)
                        && porCaminho.get(pai).size() == lista.size()) {
                    repetida = true;
                    break;
                }
            }
            List<Vaga> ordenadas = lista.stream().sorted(ordem).toList();
            resultado.put(caminho, new Pagina(caminho, nn, aa, ls, l == null ? null : l.nome(),
                    l == null ? null : l.uf(), l != null && l.remoto(), ordenadas, repetida));
        });
        return resultado;
    }

    static String caminho(Nivel n, Area a, String localSlug) {
        StringBuilder sb = new StringBuilder("/vagas");
        if (n != null) {
            sb.append('/').append(SLUG_NIVEL.get(n));
        }
        if (a != null) {
            sb.append('/').append(AREAS.get(a)[0]);
        }
        if (localSlug != null) {
            sb.append('/').append(localSlug);
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ textos

    /** "Vagas de estágio em TI em Belo Horizonte", "Vagas júnior remotas", "Vagas em São Paulo". */
    public static String titulo(Pagina p) {
        StringBuilder t = new StringBuilder("Vagas");
        if (p.nivel() != null) {
            t.append(' ').append(FRASE_NIVEL.get(p.nivel()));
        }
        if (p.area() != null) {
            t.append(" em ").append(AREAS.get(p.area())[1]);
        }
        if (p.remoto()) {
            t.append(p.nivel() == null && p.area() == null ? " remotas" : " remoto");
        } else if (p.localNome() != null) {
            t.append(" em ").append(p.localNome());
        }
        return t.toString();
    }

    public static String descricao(Pagina p) {
        int n = p.vagas().size();
        String empresas = empresas(p, 3);
        String base = n + (n == 1 ? " vaga aberta" : " vagas abertas") + ": " + minuscula(titulo(p))
                + (empresas.isEmpty() ? "" : ", em empresas como " + empresas) + ". Atualizado todo dia.";
        return base.length() > 155 ? base.substring(0, 152).replaceAll("\\s+\\S*$", "") + "..." : base;
    }

    private static String minuscula(String s) {
        return s.isEmpty() ? s : Character.toLowerCase(s.charAt(0)) + s.substring(1);
    }

    private static String empresas(Pagina p, int maximo) {
        Set<String> nomes = new LinkedHashSet<>();
        for (Vaga v : p.vagas()) {
            if (v.getEmpresaNome() != null && !v.getEmpresaNome().isBlank()) {
                nomes.add(v.getEmpresaNome().trim());
            }
            if (nomes.size() >= maximo) {
                break;
            }
        }
        List<String> lista = new ArrayList<>(nomes);
        if (lista.size() <= 1) {
            return String.join("", lista);
        }
        return String.join(", ", lista.subList(0, lista.size() - 1)) + " e " + lista.get(lista.size() - 1);
    }

    public static List<ItemTrilha> trilha(Pagina p) {
        List<ItemTrilha> itens = new ArrayList<>();
        itens.add(new ItemTrilha("Início", "/"));
        itens.add(new ItemTrilha("Vagas", "/vagas"));
        if (p.nivel() != null && (p.area() != null || p.localSlug() != null)) {
            itens.add(new ItemTrilha(p.nivel().getRotulo(), caminho(p.nivel(), null, null)));
        }
        if (p.area() != null && p.localSlug() != null) {
            itens.add(new ItemTrilha(p.nivel() != null ? capitalizar(AREAS.get(p.area())[1]) : p.area().getRotulo(),
                    caminho(p.nivel(), p.area(), null)));
        }
        itens.add(new ItemTrilha(titulo(p), null));
        return itens;
    }

    private static String capitalizar(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** Link para a busca com filtros, para quem quiser refinar (palavra-chave, contrato...). */
    public static String linkFiltros(Pagina p) {
        List<String> q = new ArrayList<>();
        if (p.nivel() != null) {
            q.add("nivel=" + p.nivel().name());
        }
        if (p.area() != null) {
            q.add("area=" + p.area().name());
        }
        if (p.remoto()) {
            q.add("modelo=REMOTO");
        } else if (p.localNome() != null) {
            q.add("estado=" + p.uf());
            q.add("cidade=" + java.net.URLEncoder.encode(p.localNome(), java.nio.charset.StandardCharsets.UTF_8));
        }
        return "/vagas" + (q.isEmpty() ? "" : "?" + String.join("&", q));
    }

    // ------------------------------------------------------------------ HTML

    public String conteudo(Pagina p, LocalDateTime agora) {
        int n = p.vagas().size();
        String empresas = empresas(p, 5);
        StringBuilder h = new StringBuilder();
        h.append("<div class=\"painel-topo\" style=\"padding-bottom:0\"><div>")
                .append("<h1>").append(Html.esc(titulo(p))).append("</h1>")
                .append("<p>").append(n).append(n == 1 ? " vaga aberta" : " vagas abertas")
                .append(" para quem está começando").append(empresas.isEmpty() ? "" : ", em empresas como " + Html.esc(empresas))
                .append(". A lista é atualizada todo dia e mostra só vagas ainda abertas: quando a empresa encerra, a vaga sai do Degrau.</p>")
                .append("</div></div>");

        h.append("<section class=\"resultados\" style=\"margin:24px 0\" aria-label=\"Vagas\"><div class=\"lista-vagas\">");
        for (Vaga v : p.vagas().subList(0, Math.min(n, MAX_VAGAS_NA_PAGINA))) {
            h.append(cartao(v, agora));
        }
        h.append("</div>");
        if (n > MAX_VAGAS_NA_PAGINA) {
            h.append("<p class=\"nota\" style=\"margin-top:12px\">Mostrando as ").append(MAX_VAGAS_NA_PAGINA)
                    .append(" mais recentes.</p>");
        }
        h.append("<p style=\"margin-top:16px\"><a class=\"botao botao-secundario\" href=\"")
                .append(Html.esc(linkFiltros(p))).append("\">Refinar com filtros</a></p></section>");

        List<Pagina> relacionadas = relacionadas(p, 12);
        if (!relacionadas.isEmpty()) {
            h.append("<section style=\"margin:8px 0 72px\" aria-labelledby=\"buscas-relacionadas\">")
                    .append("<h2 id=\"buscas-relacionadas\" style=\"font-size:20px;margin-bottom:12px\">Buscas relacionadas</h2>")
                    .append(chips(relacionadas)).append("</section>");
        } else {
            h.append("<div style=\"margin-bottom:72px\"></div>");
        }
        return h.toString();
    }

    /** Bloco "Buscas populares" para a página inicial e a de vagas: ajuda o Google a achar as páginas de busca. */
    public String populares(int maximo) {
        List<Pagina> lista = indexaveis();
        if (lista.isEmpty()) {
            return "";
        }
        return "<section class=\"container\" style=\"margin:32px auto 56px\" aria-labelledby=\"buscas-populares\">"
                + "<h2 id=\"buscas-populares\" style=\"font-size:20px;margin-bottom:12px\">Buscas populares</h2>"
                + chips(lista.subList(0, Math.min(maximo, lista.size()))) + "</section>";
    }

    private static String chips(List<Pagina> paginas) {
        StringBuilder h = new StringBuilder("<div style=\"display:flex;flex-wrap:wrap;gap:8px\">");
        for (Pagina r : paginas) {
            h.append("<a class=\"chip\" href=\"").append(Html.esc(r.caminho())).append("\">")
                    .append(Html.esc(titulo(r))).append(" (").append(r.vagas().size()).append(")</a>");
        }
        return h.append("</div>").toString();
    }

    /** Páginas vizinhas: tirar um filtro, ou trocar um deles por outro valor. Só as indexáveis. */
    List<Pagina> relacionadas(Pagina p, int maximo) {
        Map<String, Pagina> todas = paginas();
        Set<String> candidatos = new LinkedHashSet<>();
        candidatos.add(caminho(null, p.area(), p.localSlug()));
        candidatos.add(caminho(p.nivel(), null, p.localSlug()));
        candidatos.add(caminho(p.nivel(), p.area(), null));
        for (Pagina outra : todas.values()) {
            int iguais = (eq(outra.nivel(), p.nivel()) ? 1 : 0) + (eq(outra.area(), p.area()) ? 1 : 0)
                    + (eq(outra.localSlug(), p.localSlug()) ? 1 : 0);
            if (iguais == 2) {
                candidatos.add(outra.caminho());
            }
        }
        candidatos.remove(p.caminho());
        candidatos.remove("/vagas");
        return candidatos.stream().map(todas::get).filter(x -> x != null && x.indexavel())
                .sorted(Comparator.comparingInt((Pagina x) -> x.vagas().size()).reversed())
                .limit(maximo).toList();
    }

    private static boolean eq(Object a, Object b) {
        return a == null ? b == null : a.equals(b);
    }

    private static String cartao(Vaga v, LocalDateTime agora) {
        String local = v.getModelo() == br.com.degrau.vaga.Modelo.REMOTO ? ""
                : v.getCidade() != null ? v.getCidade() + (v.getEstado() != null ? ", " + v.getEstado() : "") : "";
        boolean destaque = v.isDestaqueAtivo(agora);
        return "<article class=\"cartao cartao-vaga linha-vaga" + (destaque ? " em-destaque" : "") + "\">"
                + PaginaVaga.logo(v.getEmpresaNome(), null, 44)
                + "<div class=\"corpo\"><div><h3><a href=\"" + Html.esc(v.getCaminho()) + "\">" + Html.esc(v.getTitulo())
                + "</a></h3><span class=\"empresa\">" + Html.esc(v.getEmpresaNome()) + "</span></div>"
                + "<div class=\"meta\"><span>" + Html.esc(v.getNivel().getRotulo()) + "</span><span>"
                + Html.esc(v.getModelo().getRotulo()) + "</span>" + (local.isEmpty() ? "" : "<span>" + Html.esc(local) + "</span>")
                + "</div></div><div class=\"lado\">"
                + (destaque ? "<span class=\"selo selo-destaque\">Destaque</span>"
                        : "<span class=\"meta\">" + Html.esc(Formatos.tempoAtras(v.getCriadaEm(), agora)) + "</span>")
                + "</div></article>";
    }
}
