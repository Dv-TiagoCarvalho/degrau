package br.com.degrau.pagamento;

import br.com.degrau.common.ApiException;
import br.com.degrau.config.AppProperties;
import tools.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Integração com o Checkout Pro do Mercado Pago via API de Orders (Pix, cartão e boleto).
 * Docs: https://www.mercadopago.com.br/developers/pt/docs/checkout-pro-orders/overview
 */
@Component
public class MercadoPagoCliente {

    private static final Logger log = LoggerFactory.getLogger(MercadoPagoCliente.class);

    private final RestClient http;
    private final boolean configurado;

    public MercadoPagoCliente(AppProperties props) {
        String token = props.pagamento().mercadoPagoToken();
        this.configurado = token != null && !token.isBlank();
        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.mercadopago.com");
        if (configurado) {
            builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token.trim());
        }
        this.http = builder.build();
    }

    /** Sem token configurado a plataforma roda em modo simulação. */
    public boolean configurado() {
        return configurado;
    }

    public record Checkout(String orderId, String urlCheckout) {
    }

    /**
     * Situação de uma order no Mercado Pago.
     * status: created, processing, action_required, processed (pago), failed, canceled, refunded.
     */
    public record OrderGateway(String id, String status, String statusDetalhe, String referenciaExterna,
            BigDecimal valor, String pagamentoId) {
    }

    public Checkout criarOrder(Pagamento pagamento, String titulo, String urlBase) {
        String valor = pagamento.getValor().setScale(2, RoundingMode.HALF_UP).toPlainString();
        String descricao = titulo.length() > 250 ? titulo.substring(0, 250) : titulo;

        Map<String, Object> item = new LinkedHashMap<>();
        item.put("external_code", pagamento.getPlano());
        item.put("title", descricao);
        item.put("unit_price", valor);
        item.put("quantity", 1);

        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("type", "online");
        corpo.put("processing_mode", "manual");
        corpo.put("total_amount", valor);
        corpo.put("external_reference", String.valueOf(pagamento.getId()));
        corpo.put("description", descricao);
        corpo.put("items", List.of(item));

        String retorno = urlBase + "/pagamento.html?pagamento=" + pagamento.getId();
        Map<String, Object> online = new LinkedHashMap<>();
        online.put("success_url", retorno);
        online.put("pending_url", retorno);
        online.put("failure_url", retorno);
        boolean https = urlBase.startsWith("https://");
        if (https) {
            // Retorno automático só em endereço público com HTTPS
            online.put("auto_return", "approved");
        }
        corpo.put("config", Map.of("online", online));

        try {
            return enviar(corpo, chave(pagamento));
        } catch (HttpClientErrorException.BadRequest e) {
            if (https) {
                throw falha(e);
            }
            // Rodando em localhost: se o Mercado Pago recusar as URLs de retorno, cria sem elas.
            // O comprador volta pelo painel da empresa (Pagamentos) e a confirmação continua funcionando.
            log.warn("Mercado Pago recusou as URLs de retorno locais ({}). Criando a order sem elas.",
                    e.getResponseBodyAsString());
            corpo.remove("config");
            try {
                return enviar(corpo, chave(pagamento) + "-local");
            } catch (RestClientException e2) {
                throw falha(e2);
            }
        } catch (RestClientException e) {
            throw falha(e);
        }
    }

    /**
     * Chave única por pagamento. Inclui o momento da criação porque o número do pagamento recomeça do 1 em cada
     * banco (Mac, servidor), e o Mercado Pago recusa uma chave que a mesma conta já usou.
     */
    private static String chave(Pagamento pagamento) {
        String criado = pagamento.getCriadoEm() == null ? String.valueOf(System.currentTimeMillis())
                : pagamento.getCriadoEm().toString().replaceAll("[^0-9]", "");
        return "degrau-order-" + pagamento.getId() + "-" + criado;
    }

    private Checkout enviar(Map<String, Object> corpo, String chaveIdempotencia) {
        JsonNode resposta = http.post()
                .uri("/v1/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .header("X-Idempotency-Key", chaveIdempotencia)
                .body(corpo)
                .retrieve()
                .body(JsonNode.class);
        if (resposta == null || resposta.path("checkout_url").asString("").isEmpty()) {
            throw new RestClientException("Resposta sem checkout_url: " + resposta);
        }
        return new Checkout(resposta.path("id").asString(), resposta.path("checkout_url").asString());
    }

    private static ApiException falha(RestClientException e) {
        String detalhe = e instanceof RestClientResponseException r
                ? r.getStatusCode() + " " + r.getResponseBodyAsString()
                : e.getMessage();
        log.error("Falha ao criar order no Mercado Pago: {}", detalhe);
        return new ApiException(HttpStatus.BAD_GATEWAY,
                "Não foi possível iniciar o pagamento agora. Tente novamente em alguns minutos.");
    }

    public Optional<OrderGateway> buscarOrder(String orderId) {
        try {
            JsonNode r = http.get()
                    .uri("/v1/orders/{id}", orderId)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(JsonNode.class);
            return Optional.ofNullable(r).map(MercadoPagoCliente::converter);
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            log.error("Falha ao consultar a order {} no Mercado Pago: {}", orderId, e.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Não foi possível consultar o Mercado Pago.");
        }
    }

    private static OrderGateway converter(JsonNode o) {
        String pagamentoId = null;
        JsonNode pagamentos = o.path("transactions").path("payments");
        if (pagamentos.isArray() && !pagamentos.isEmpty()) {
            pagamentoId = pagamentos.get(0).path("id").asString(null);
        }
        return new OrderGateway(
                o.path("id").asString(),
                o.path("status").asString(""),
                o.path("status_detail").asString(""),
                o.path("external_reference").asString(null),
                valor(o.path("total_amount")),
                pagamentoId);
    }

    private static BigDecimal valor(JsonNode campo) {
        try {
            return new BigDecimal(campo.asString("0"));
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }
}
