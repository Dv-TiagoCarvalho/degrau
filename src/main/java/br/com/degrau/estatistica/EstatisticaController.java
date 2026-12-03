package br.com.degrau.estatistica;

import br.com.degrau.candidatura.CandidaturaRepository;
import br.com.degrau.pagamento.PagamentoRepository;
import br.com.degrau.pagamento.StatusPagamento;
import br.com.degrau.usuario.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class EstatisticaController {

    public record Visita(@Size(max = 400) String caminho, @Size(max = 200) String origem, boolean novoNoDia,
            boolean entrada) {
    }

    public record Painel(List<EstatisticaService.Dia> porDia, List<EstatisticaService.Item> paginas,
            List<EstatisticaService.Item> origens, long cadastros7Dias, long candidaturas7Dias,
            long destaquesPagos30Dias, List<VagaClicada> maisClicadas) {
    }

    /** Vaga e quantas vezes clicaram em "Candidatar no site da empresa" desde que foi publicada. */
    public record VagaClicada(String titulo, String empresa, String url, int cliques) {
    }

    private final EstatisticaService estatisticas;
    private final UsuarioRepository usuarios;
    private final CandidaturaRepository candidaturas;
    private final PagamentoRepository pagamentos;
    private final br.com.degrau.vaga.VagaRepository vagas;

    public EstatisticaController(EstatisticaService estatisticas, UsuarioRepository usuarios,
            CandidaturaRepository candidaturas, PagamentoRepository pagamentos,
            br.com.degrau.vaga.VagaRepository vagas) {
        this.estatisticas = estatisticas;
        this.usuarios = usuarios;
        this.candidaturas = candidaturas;
        this.pagamentos = pagamentos;
        this.vagas = vagas;
    }

    /** Chamado pelas páginas públicas a cada visualização. Sempre responde 204, sem dados. */
    @PostMapping("/api/visitas")
    public ResponseEntity<Void> visita(@RequestBody(required = false) Visita v, HttpServletRequest pedido) {
        if (v != null && (v.caminho() == null || v.caminho().length() <= 400)
                && (v.origem() == null || v.origem().length() <= 200)) {
            try {
                estatisticas.registrar(v.caminho(), v.origem(), v.novoNoDia(), v.entrada(),
                        pedido.getHeader("User-Agent"));
            } catch (RuntimeException ignorada) {
                // duas visitas no mesmo instante: perde-se no máximo uma contagem, nunca a página
            }
        }
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/admin/estatisticas")
    public Painel painel() {
        LocalDateTime seteDias = LocalDate.now(EstatisticaService.FUSO).minusDays(6).atStartOfDay();
        LocalDateTime trintaDias = LocalDate.now(EstatisticaService.FUSO).minusDays(29).atStartOfDay();
        return new Painel(
                estatisticas.porDia(30),
                estatisticas.ranking(EstatisticaService.PAGINA, 30, 8),
                estatisticas.ranking(EstatisticaService.ORIGEM, 30, 8),
                usuarios.countByCriadoEmGreaterThanEqual(seteDias),
                candidaturas.countByCriadaEmGreaterThanEqual(seteDias),
                pagamentos.countByStatusAndCriadoEmGreaterThanEqual(StatusPagamento.APROVADO, trintaDias),
                vagas.findTop8ByStatusAndCliquesGreaterThanOrderByCliquesDesc(br.com.degrau.vaga.StatusVaga.ATIVA, 0)
                        .stream().map(v -> new VagaClicada(v.getTitulo(), v.getEmpresaNome(), v.getCaminho(),
                                v.getCliques())).toList());
    }
}
