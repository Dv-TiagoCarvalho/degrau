package br.com.degrau.pagamento;

import br.com.degrau.seguranca.UsuarioAutenticado;
import tools.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PagamentoController {

    private static final Logger log = LoggerFactory.getLogger(PagamentoController.class);

    private final PagamentoService service;

    public PagamentoController(PagamentoService service) {
        this.service = service;
    }

    @PostMapping("/api/empresa/vagas/{vagaId}/destaque")
    public PagamentoDtos.Checkout destacar(@AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable Long vagaId, @Valid @RequestBody PagamentoDtos.IniciarDestaque req) {
        return service.iniciarDestaque(usuario.id(), vagaId, req.plano());
    }

    @GetMapping("/api/empresa/pagamentos")
    public List<PagamentoDtos.Resumo> listar(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.daEmpresaLogada(usuario.id());
    }

    @GetMapping("/api/empresa/pagamentos/{id}")
    public PagamentoDtos.Resumo buscar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id) {
        return service.buscar(usuario.id(), id);
    }

    @PostMapping("/api/empresa/pagamentos/{id}/verificar")
    public PagamentoDtos.Resumo verificar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id) {
        return service.verificar(usuario.id(), id);
    }

    @PostMapping("/api/empresa/pagamentos/{id}/simular")
    public PagamentoDtos.Resumo simular(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id) {
        return service.simular(usuario.id(), id);
    }

    /**
     * Webhook do Mercado Pago (evento "Order"): ?type=order&data.id=ORD... e o mesmo no corpo JSON.
     * Configure em Integrações > sua aplicação > Webhooks, apontando para APP_URL/api/pagamentos/webhook.
     * O corpo não é confiável: o serviço consulta a order direto na API antes de liberar o destaque.
     * Responde 500 quando a consulta ao Mercado Pago falha, para que ele tente de novo depois.
     */
    @PostMapping("/api/pagamentos/webhook")
    public ResponseEntity<Void> webhook(@RequestParam Map<String, String> params,
            @RequestBody(required = false) JsonNode corpo) {
        String tipo = params.containsKey("type") ? params.get("type") : params.get("topic");
        String id = params.containsKey("data.id") ? params.get("data.id") : params.get("id");
        if (corpo != null) {
            if (tipo == null) {
                tipo = corpo.path("type").asString(null);
            }
            if (id == null) {
                id = corpo.path("data").path("id").asString(null);
            }
        }
        if (tipo == null || !tipo.startsWith("order") || id == null || id.isBlank()) {
            return ResponseEntity.ok().build();
        }
        try {
            service.processarNotificacao(id.trim());
            return ResponseEntity.ok().build();
        } catch (RuntimeException e) {
            log.error("Erro ao processar notificação da order {}: {}", id, e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }
}
