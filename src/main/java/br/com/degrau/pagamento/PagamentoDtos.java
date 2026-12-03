package br.com.degrau.pagamento;

import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class PagamentoDtos {

    private PagamentoDtos() {
    }

    public record IniciarDestaque(@NotBlank(message = "Escolha um plano.") String plano) {
    }

    /** url: endereço para onde o navegador deve ir (Mercado Pago ou página de simulação). */
    public record Checkout(Long pagamentoId, String url, boolean simulacao) {
    }

    public record Resumo(
            Long id,
            Long vagaId,
            String vagaUrl,
            String vagaTitulo,
            String empresaNome,
            String plano,
            int dias,
            BigDecimal valor,
            StatusPagamento status,
            LocalDateTime criadoEm,
            LocalDateTime pagoEm,
            LocalDateTime destaqueAte) {

        public static Resumo de(Pagamento p) {
            return new Resumo(p.getId(), p.getVaga().getId(), p.getVaga().getCaminho(), p.getVaga().getTitulo(),
                    p.getEmpresa().getNome(),
                    p.getPlano(), p.getDias(), p.getValor(), p.getStatus(), p.getCriadoEm(), p.getPagoEm(),
                    p.getVaga().getDestaqueAte());
        }
    }
}
