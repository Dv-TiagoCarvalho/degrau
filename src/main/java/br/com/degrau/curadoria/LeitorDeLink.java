package br.com.degrau.curadoria;

import br.com.degrau.common.ApiException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Baixa uma página pública de vaga. Só aceita http/https em endereços públicos da internet (nunca a rede interna do
 * servidor), segue no máximo 5 redirecionamentos e lê no máximo 3 MB.
 */
@Component
public class LeitorDeLink {

    public record Pagina(int status, String urlFinal, String html) {
    }

    private static final int LIMITE_BYTES = 3 * 1024 * 1024;
    private static final String AGENTE = "Mozilla/5.0 (compatible; DegrauBot/1.0; +https://degrau.dev.br)";

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    public Pagina ler(String endereco) {
        URI uri = validar(endereco);
        for (int saltos = 0; saltos <= 5; saltos++) {
            HttpRequest pedido = HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(20))
                    .header("User-Agent", AGENTE)
                    .header("Accept", "text/html,application/xhtml+xml")
                    .header("Accept-Language", "pt-BR,pt;q=0.9,en;q=0.6")
                    .GET().build();
            HttpResponse<InputStream> resposta;
            try {
                resposta = http.send(pedido, HttpResponse.BodyHandlers.ofInputStream());
            } catch (IOException e) {
                throw ApiException.invalido("Não foi possível abrir o link: " + e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw ApiException.invalido("Leitura do link interrompida.");
            }
            int status = resposta.statusCode();
            if (status >= 300 && status < 400 && resposta.headers().firstValue("Location").isPresent()) {
                fechar(resposta.body());
                uri = validar(uri.resolve(resposta.headers().firstValue("Location").get()).toString());
                continue;
            }
            return new Pagina(status, uri.toString(), lerCorpo(resposta.body()));
        }
        throw ApiException.invalido("O link redireciona vezes demais.");
    }

    static URI validar(String endereco) {
        URI uri;
        try {
            uri = URI.create(endereco == null ? "" : endereco.trim());
        } catch (IllegalArgumentException e) {
            throw ApiException.invalido("Link inválido.");
        }
        String esquema = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!esquema.equals("https") && !esquema.equals("http")) {
            throw ApiException.invalido("Use um link que comece com https://");
        }
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw ApiException.invalido("Link inválido.");
        }
        if (uri.getPort() != -1 && uri.getPort() != 80 && uri.getPort() != 443) {
            throw ApiException.invalido("Link com porta não permitida.");
        }
        try {
            for (InetAddress ip : InetAddress.getAllByName(host)) {
                if (!publico(ip)) {
                    throw ApiException.invalido("Esse endereço não é uma página pública da internet.");
                }
            }
        } catch (UnknownHostException e) {
            throw ApiException.invalido("Site não encontrado: " + host);
        }
        return uri;
    }

    static boolean publico(InetAddress ip) {
        if (ip.isLoopbackAddress() || ip.isAnyLocalAddress() || ip.isLinkLocalAddress() || ip.isSiteLocalAddress()
                || ip.isMulticastAddress()) {
            return false;
        }
        byte[] b = ip.getAddress();
        if (ip instanceof Inet6Address) {
            return (b[0] & 0xFE) != 0xFC; // fc00::/7 (rede privada IPv6)
        }
        int a = b[0] & 0xFF;
        int c = b[1] & 0xFF;
        return !(a == 100 && c >= 64 && c <= 127) // 100.64.0.0/10
                && !(a == 192 && c == 0 && (b[2] & 0xFF) == 0)
                && a != 0 && a < 224;
    }

    private static String lerCorpo(InputStream corpo) {
        try (InputStream in = corpo) {
            ByteArrayOutputStream saida = new ByteArrayOutputStream();
            byte[] buffer = new byte[16 * 1024];
            int lidos;
            while ((lidos = in.read(buffer)) != -1 && saida.size() < LIMITE_BYTES) {
                saida.write(buffer, 0, lidos);
            }
            return saida.toString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "";
        }
    }

    private static void fechar(InputStream corpo) {
        try {
            corpo.close();
        } catch (IOException ignorada) {
            // nada a fazer
        }
    }
}
