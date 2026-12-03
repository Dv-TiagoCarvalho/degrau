package br.com.degrau.pagamento;

import br.com.degrau.common.ApiException;
import br.com.degrau.config.AppProperties;
import br.com.degrau.email.EmailService;
import br.com.degrau.empresa.Empresa;
import br.com.degrau.empresa.EmpresaService;
import br.com.degrau.vaga.Vaga;
import br.com.degrau.vaga.VagaService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Venda de destaques de vaga. O destaque só é liberado depois que o Mercado Pago confirma o pagamento. */
@Service
public class PagamentoService {

    private static final Logger log = LoggerFactory.getLogger(PagamentoService.class);

    private final PagamentoRepository pagamentos;
    private final VagaService vagaService;
    private final EmpresaService empresaService;
    private final MercadoPagoCliente mercadoPago;
    private final EmailService email;
    private final AppProperties props;

    public PagamentoService(PagamentoRepository pagamentos, VagaService vagaService, EmpresaService empresaService,
            MercadoPagoCliente mercadoPago, EmailService email, AppProperties props) {
        this.pagamentos = pagamentos;
        this.vagaService = vagaService;
        this.empresaService = empresaService;
        this.mercadoPago = mercadoPago;
        this.email = email;
        this.props = props;
    }

    public boolean simulacao() {
        return !mercadoPago.configurado();
    }

    @Transactional
    public PagamentoDtos.Checkout iniciarDestaque(Long usuarioId, Long vagaId, String codigoPlano) {
        Vaga vaga = vagaService.daEmpresa(usuarioId, vagaId);
        if (!vaga.isPublica(LocalDateTime.now())) {
            throw ApiException.invalido("Só é possível destacar vagas ativas e dentro da validade.");
        }
        AppProperties.Plano plano = props.pagamento().plano(codigoPlano)
                .orElseThrow(() -> ApiException.invalido("Plano inválido."));
        Pagamento pagamento = pagamentos.save(
                new Pagamento(vaga.getEmpresa(), vaga, plano.codigo(), plano.dias(), plano.valor()));
        if (simulacao()) {
            return new PagamentoDtos.Checkout(pagamento.getId(), "/pagamento.html?pagamento=" + pagamento.getId(), true);
        }
        MercadoPagoCliente.Checkout checkout = mercadoPago.criarOrder(pagamento,
                plano.nome() + " - " + vaga.getTitulo(), props.url());
        // Guarda o id da order: é por ele que a confirmação consulta o Mercado Pago
        pagamento.setGatewayPreferenciaId(checkout.orderId());
        return new PagamentoDtos.Checkout(pagamento.getId(), checkout.urlCheckout(), false);
    }

    /** Chamado pelo webhook: consulta a order direto na API do Mercado Pago (não confia no corpo recebido). */
    @Transactional
    public void processarNotificacao(String orderId) {
        if (simulacao()) {
            return;
        }
        mercadoPago.buscarOrder(orderId).ifPresent(this::aplicarResultado);
    }

    /** Chamado pela página de retorno para confirmar na hora, sem esperar o webhook. */
    @Transactional
    public PagamentoDtos.Resumo verificar(Long usuarioId, Long pagamentoId) {
        Pagamento pagamento = daEmpresa(usuarioId, pagamentoId);
        String orderId = pagamento.getGatewayPreferenciaId();
        if (!simulacao() && pagamento.getStatus() != StatusPagamento.APROVADO
                && orderId != null && !orderId.isBlank()) {
            mercadoPago.buscarOrder(orderId)
                    .filter(o -> String.valueOf(pagamentoId).equals(o.referenciaExterna()))
                    .ifPresent(this::aplicarResultado);
        }
        return PagamentoDtos.Resumo.de(pagamento);
    }

    /** Modo simulação (sem token do Mercado Pago): aprova na hora para testar o fluxo. */
    @Transactional
    public PagamentoDtos.Resumo simular(Long usuarioId, Long pagamentoId) {
        if (!simulacao()) {
            throw ApiException.proibido("A simulação fica desativada quando o Mercado Pago está configurado.");
        }
        Pagamento pagamento = daEmpresa(usuarioId, pagamentoId);
        pagamentos.travar(pagamento.getId());
        if (pagamento.getStatus() != StatusPagamento.APROVADO) {
            aprovar(pagamento, "SIMULADO-" + pagamento.getId());
        }
        return PagamentoDtos.Resumo.de(pagamento);
    }

    @Transactional(readOnly = true)
    public PagamentoDtos.Resumo buscar(Long usuarioId, Long pagamentoId) {
        return PagamentoDtos.Resumo.de(daEmpresa(usuarioId, pagamentoId));
    }

    @Transactional(readOnly = true)
    public List<PagamentoDtos.Resumo> daEmpresaLogada(Long usuarioId) {
        Empresa empresa = empresaService.doUsuario(usuarioId);
        return pagamentos.findByEmpresaIdOrderByCriadoEmDesc(empresa.getId()).stream()
                .map(PagamentoDtos.Resumo::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PagamentoDtos.Resumo> recentes() {
        return pagamentos.findTop100ByOrderByCriadoEmDesc().stream().map(PagamentoDtos.Resumo::de).toList();
    }

    @Transactional(readOnly = true)
    public BigDecimal receitaAprovada() {
        BigDecimal total = pagamentos.somarPorStatus(StatusPagamento.APROVADO);
        return total == null ? BigDecimal.ZERO : total;
    }

    private Pagamento daEmpresa(Long usuarioId, Long pagamentoId) {
        Empresa empresa = empresaService.doUsuario(usuarioId);
        return pagamentos.findById(pagamentoId)
                .filter(p -> p.getEmpresa().getId().equals(empresa.getId()))
                .orElseThrow(() -> ApiException.naoEncontrado("Pagamento não encontrado."));
    }

    private void aplicarResultado(MercadoPagoCliente.OrderGateway order) {
        Long id;
        try {
            id = Long.valueOf(order.referenciaExterna());
        } catch (NumberFormatException | NullPointerException e) {
            log.warn("Order do Mercado Pago sem referência válida: {}", order.id());
            return;
        }
        Optional<Pagamento> encontrado = pagamentos.travar(id);
        if (encontrado.isEmpty()) {
            log.warn("Order {} do Mercado Pago aponta para referência inexistente {}", order.id(), id);
            return;
        }
        Pagamento pagamento = encontrado.get();
        if (pagamento.getStatus() == StatusPagamento.APROVADO) {
            return;
        }
        String idGateway = order.pagamentoId() != null ? order.pagamentoId() : order.id();
        switch (order.status()) {
            case "processed" -> {
                if (order.valor().compareTo(pagamento.getValor()) < 0) {
                    log.warn("Valor da order ({}) menor que o cobrado ({}) no pagamento {}", order.valor(),
                            pagamento.getValor(), id);
                    return;
                }
                aprovar(pagamento, idGateway);
            }
            case "failed", "canceled", "cancelled", "refunded" -> {
                pagamento.setStatus(StatusPagamento.RECUSADO);
                pagamento.setGatewayPagamentoId(idGateway);
            }
            default -> {
                // created / processing / action_required: aguarda a próxima notificação
            }
        }
    }

    private void aprovar(Pagamento pagamento, String gatewayPagamentoId) {
        LocalDateTime agora = LocalDateTime.now();
        pagamento.setStatus(StatusPagamento.APROVADO);
        pagamento.setPagoEm(agora);
        pagamento.setGatewayPagamentoId(gatewayPagamentoId);
        pagamento.getVaga().estenderDestaque(pagamento.getDias(), agora);
        log.info("Destaque aprovado: pagamento {}, vaga {}, {} dias", pagamento.getId(),
                pagamento.getVaga().getId(), pagamento.getDias());
        email.destaqueAprovado(pagamento.getEmpresa().getUsuario().getEmail(), pagamento.getVaga().getTitulo(),
                pagamento.getDias());
    }
}
