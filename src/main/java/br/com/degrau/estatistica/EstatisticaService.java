package br.com.degrau.estatistica;

import java.sql.Date;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Contador de visitas do próprio Degrau. Guarda apenas totais por dia (visualizações, visitantes, páginas e de onde
 * as pessoas vieram). Não guarda IP, não usa cookie e não identifica ninguém.
 */
@Service
public class EstatisticaService {

    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    static final String VISUALIZACAO = "VISUALIZACAO";
    static final String VISITANTE = "VISITANTE";
    static final String PAGINA = "PAGINA";
    static final String ORIGEM = "ORIGEM";
    static final String CLIQUE = "CLIQUE";

    private static final Pattern HOST = Pattern.compile("[a-z0-9][a-z0-9.-]{0,78}[a-z0-9]");
    private static final Pattern ROBO = Pattern.compile("(?i)bot|crawl|spider|slurp|preview|headless|lighthouse|monitor|curl|wget|python|java/");
    private static final List<String> PRIVADAS = List.of("/admin", "/painel", "/api", "/pagamento", "/redefinir-senha");

    public record Dia(LocalDate dia, int visualizacoes, int visitantes, int cliques) {
    }

    public record Item(String chave, int total) {
    }

    @PersistenceContext
    private EntityManager em;

    /** Registra uma página vista. Ignora robôs e áreas logadas. */
    @Transactional
    public synchronized void registrar(String caminho, String origem, boolean novoNoDia, boolean entrada, String userAgent) {
        if (userAgent == null || userAgent.isBlank() || ROBO.matcher(userAgent).find()) {
            return;
        }
        String pagina = normalizarCaminho(caminho);
        if (pagina == null) {
            return;
        }
        LocalDate hoje = LocalDate.now(FUSO);
        somar(hoje, VISUALIZACAO, "");
        somar(hoje, PAGINA, pagina);
        if (novoNoDia) {
            somar(hoje, VISITANTE, "");
        }
        if (entrada) {
            somar(hoje, ORIGEM, normalizarOrigem(origem));
        }
    }

    /** Um clique em "Candidatar no site da empresa" (o total por vaga fica na própria vaga). */
    @Transactional
    public synchronized void registrarClique() {
        somar(LocalDate.now(FUSO), CLIQUE, "");
    }

    static String normalizarCaminho(String caminho) {
        if (caminho == null || !caminho.startsWith("/")) {
            return null;
        }
        String c = caminho.split("[?#]", 2)[0].toLowerCase(Locale.ROOT);
        if (c.endsWith(".html")) {
            c = c.substring(0, c.length() - 5);
        }
        if (c.equals("/index")) {
            c = "/";
        }
        if (c.length() > 1 && c.endsWith("/")) {
            c = c.substring(0, c.length() - 1);
        }
        for (String privada : PRIVADAS) {
            if (c.equals(privada) || c.startsWith(privada + "/") || c.startsWith(privada + "-")) {
                return null;
            }
        }
        return c.length() > 150 ? c.substring(0, 150) : c;
    }

    static String normalizarOrigem(String origem) {
        if (origem == null || origem.isBlank()) {
            return "direto";
        }
        String o = origem.trim().toLowerCase(Locale.ROOT);
        if (o.startsWith("www.")) {
            o = o.substring(4);
        }
        if (o.startsWith("m.") || o.startsWith("l.") || o.startsWith("lm.")) {
            o = o.substring(o.indexOf('.') + 1);
        }
        if (o.equals("t.co")) {
            o = "x.com";
        }
        if (o.equals("lnkd.in")) {
            o = "linkedin.com";
        }
        if (o.startsWith("google.")) {
            o = "google";
        }
        return HOST.matcher(o).matches() ? o : "outros";
    }

    private void somar(LocalDate dia, String tipo, String chave) {
        Date d = Date.valueOf(dia);
        int alteradas = em.createNativeQuery(
                "UPDATE estatisticas SET total = total + 1 WHERE dia = ?1 AND tipo = ?2 AND chave = ?3")
                .setParameter(1, d).setParameter(2, tipo).setParameter(3, chave).executeUpdate();
        if (alteradas == 0) {
            em.createNativeQuery("INSERT INTO estatisticas (dia, tipo, chave, total) VALUES (?1, ?2, ?3, 1)")
                    .setParameter(1, d).setParameter(2, tipo).setParameter(3, chave).executeUpdate();
        }
    }

    private static LocalDate data(Object valor) {
        if (valor instanceof LocalDate ld) {
            return ld;
        }
        if (valor instanceof java.sql.Date sd) {
            return sd.toLocalDate();
        }
        if (valor instanceof java.util.Date ud) {
            return new java.sql.Date(ud.getTime()).toLocalDate();
        }
        return LocalDate.parse(String.valueOf(valor).substring(0, 10));
    }

    /** Visualizações e visitantes de cada um dos últimos dias, incluindo dias sem visita. */
    public List<Dia> porDia(int dias) {
        LocalDate hoje = LocalDate.now(FUSO);
        LocalDate inicio = hoje.minusDays(dias - 1L);
        Map<LocalDate, int[]> mapa = new LinkedHashMap<>();
        for (LocalDate d = inicio; !d.isAfter(hoje); d = d.plusDays(1)) {
            mapa.put(d, new int[3]);
        }
        @SuppressWarnings("unchecked")
        List<Object[]> linhas = em.createNativeQuery(
                "SELECT dia, tipo, total FROM estatisticas WHERE dia >= ?1 AND tipo IN (?2, ?3, ?4)")
                .setParameter(1, Date.valueOf(inicio)).setParameter(2, VISUALIZACAO).setParameter(3, VISITANTE)
                .setParameter(4, CLIQUE)
                .getResultList();
        for (Object[] linha : linhas) {
            int[] valores = mapa.get(data(linha[0]));
            if (valores != null) {
                int i = VISUALIZACAO.equals(linha[1]) ? 0 : VISITANTE.equals(linha[1]) ? 1 : 2;
                valores[i] += ((Number) linha[2]).intValue();
            }
        }
        List<Dia> lista = new ArrayList<>();
        mapa.forEach((dia, v) -> lista.add(new Dia(dia, v[0], v[1], v[2])));
        return lista;
    }

    /** As chaves mais vistas de um tipo (páginas ou origens) nos últimos dias. */
    public List<Item> ranking(String tipo, int dias, int limite) {
        LocalDate inicio = LocalDate.now(FUSO).minusDays(dias - 1L);
        @SuppressWarnings("unchecked")
        List<Object[]> linhas = em.createNativeQuery("SELECT chave, SUM(total) AS soma FROM estatisticas "
                + "WHERE tipo = ?1 AND dia >= ?2 GROUP BY chave ORDER BY soma DESC, chave")
                .setParameter(1, tipo).setParameter(2, Date.valueOf(inicio)).setMaxResults(limite)
                .getResultList();
        return linhas.stream().map(l -> new Item(String.valueOf(l[0]), ((Number) l[1]).intValue())).toList();
    }
}
