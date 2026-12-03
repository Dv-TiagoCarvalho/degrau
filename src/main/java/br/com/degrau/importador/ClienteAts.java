package br.com.degrau.importador;

import br.com.degrau.common.ApiException;
import tools.jackson.databind.JsonNode;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Lê as APIs públicas de vagas do Greenhouse e do Lever — as mesmas que alimentam as páginas de carreira das
 * empresas e que esses sistemas documentam para uso por sites de vagas. Nada de raspar HTML.
 *
 * Greenhouse: https://developers.greenhouse.io/job-board.html
 * Lever:      https://github.com/lever/postings-api
 */
@Component
public class ClienteAts {

    private final RestClient http;

    public ClienteAts() {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofSeconds(10));
        fabrica.setReadTimeout(Duration.ofSeconds(30));
        this.http = RestClient.builder()
                .requestFactory(fabrica)
                .defaultHeader("User-Agent", "DegrauBot/1.0 (importador de vagas)")
                .build();
    }

    public List<VagaExterna> buscar(TipoFonte tipo, String identificador) {
        return switch (tipo) {
            case GREENHOUSE -> greenhouse(identificador);
            case LEVER -> lever(identificador);
        };
    }

    private List<VagaExterna> greenhouse(String token) {
        JsonNode r = get("https://boards-api.greenhouse.io/v1/boards/" + token + "/jobs?content=true");
        if (r == null) {
            throw naoEncontrada(TipoFonte.GREENHOUSE, token);
        }
        return lerGreenhouse(r);
    }

    private List<VagaExterna> lever(String site) {
        JsonNode r = get("https://api.lever.co/v0/postings/" + site + "?mode=json");
        if (r == null) {
            // Contas hospedadas na Europa respondem em outro endereço
            r = get("https://api.eu.lever.co/v0/postings/" + site + "?mode=json");
        }
        if (r == null) {
            throw naoEncontrada(TipoFonte.LEVER, site);
        }
        return lerLever(r);
    }

    /** null quando a página não existe (404). */
    private JsonNode get(String url) {
        try {
            return http.get().uri(url).accept(MediaType.APPLICATION_JSON).retrieve().body(JsonNode.class);
        } catch (HttpClientErrorException.NotFound e) {
            return null;
        } catch (RestClientException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Não foi possível consultar a página de vagas: " + e.getMessage());
        }
    }

    private static ApiException naoEncontrada(TipoFonte tipo, String id) {
        return ApiException.invalido("Não encontrei a página de vagas \"" + id + "\" no " + tipo.getRotulo()
                + ". Confira o identificador no endereço " + tipo.pagina("...") + ".");
    }

    // ------------------------------------------------------------------ leitura do JSON (estática para testar)

    static List<VagaExterna> lerGreenhouse(JsonNode r) {
        List<VagaExterna> lista = new ArrayList<>();
        for (JsonNode j : r.path("jobs")) {
            String id = j.path("id").asString("");
            String titulo = j.path("title").asString("").trim();
            String link = j.path("absolute_url").asString("");
            if (id.isEmpty() || titulo.isEmpty() || link.isEmpty()) {
                continue;
            }
            List<String> locais = new ArrayList<>();
            texto(j.path("location").path("name"), locais);
            for (JsonNode o : j.path("offices")) {
                texto(o.path("location"), locais);
                texto(o.path("name"), locais);
            }
            List<String> departamentos = new ArrayList<>();
            for (JsonNode d : j.path("departments")) {
                texto(d.path("name"), departamentos);
            }
            lista.add(new VagaExterna(id, titulo, String.join(" | ", locais), j.path("content").asString(""), link,
                    null, String.join(", ", departamentos), null));
        }
        return lista;
    }

    static List<VagaExterna> lerLever(JsonNode r) {
        List<VagaExterna> lista = new ArrayList<>();
        for (JsonNode j : r) {
            String id = j.path("id").asString("");
            String titulo = j.path("text").asString("").trim();
            String link = j.path("hostedUrl").asString("");
            if (id.isEmpty() || titulo.isEmpty() || link.isEmpty()) {
                continue;
            }
            JsonNode cat = j.path("categories");
            List<String> locais = new ArrayList<>();
            texto(cat.path("location"), locais);
            for (JsonNode l : cat.path("allLocations")) {
                texto(l, locais);
            }
            texto(j.path("country"), locais);
            StringBuilder html = new StringBuilder(j.path("description").asString(""));
            for (JsonNode bloco : j.path("lists")) {
                html.append("<h3>").append(bloco.path("text").asString("")).append("</h3><ul>")
                        .append(bloco.path("content").asString("")).append("</ul>");
            }
            html.append(j.path("additional").asString(""));
            String departamento = String.join(", ", textos(cat.path("department"), cat.path("team")));
            lista.add(new VagaExterna(id, titulo, String.join(" | ", locais), html.toString(), link,
                    j.path("workplaceType").asString(null), departamento, cat.path("commitment").asString(null)));
        }
        return lista;
    }

    private static void texto(JsonNode no, List<String> destino) {
        String t = no.isString() ? no.asString().trim() : "";
        if (!t.isEmpty() && !destino.contains(t)) {
            destino.add(t);
        }
    }

    private static List<String> textos(JsonNode... nos) {
        List<String> lista = new ArrayList<>();
        for (JsonNode n : nos) {
            texto(n, lista);
        }
        return lista;
    }
}
