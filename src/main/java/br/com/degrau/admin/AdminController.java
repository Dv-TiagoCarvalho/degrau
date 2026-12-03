package br.com.degrau.admin;

import br.com.degrau.candidatura.CandidaturaRepository;
import br.com.degrau.common.ApiException;
import br.com.degrau.common.PaginaResposta;
import br.com.degrau.empresa.Empresa;
import br.com.degrau.empresa.EmpresaRepository;
import br.com.degrau.pagamento.PagamentoDtos;
import br.com.degrau.pagamento.PagamentoService;
import br.com.degrau.usuario.Papel;
import br.com.degrau.usuario.UsuarioRepository;
import br.com.degrau.vaga.StatusVaga;
import br.com.degrau.vaga.VagaDtos;
import br.com.degrau.vaga.VagaRepository;
import br.com.degrau.vaga.VagaService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Painel do dono da plataforma: números, moderação, vagas curadas e verificação de empresas. */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    public record Resumo(long candidatos, long empresas, long vagasAtivas, long vagasTotal, long candidaturas,
            BigDecimal receita) {
    }

    public record EmpresaAdmin(Long id, String nome, String responsavel, String email, String cnpj, String site,
            String cidade, String estado, boolean verificada, LocalDateTime criadoEm) {

        static EmpresaAdmin de(Empresa e) {
            return new EmpresaAdmin(e.getId(), e.getNome(), e.getUsuario().getNome(), e.getUsuario().getEmail(),
                    e.getCnpj(), e.getSite(), e.getCidade(), e.getEstado(), e.isVerificada(), e.getCriadoEm());
        }
    }

    public record Verificacao(boolean verificada) {
    }

    public record Destaque(@Min(value = 1, message = "Mínimo de 1 dia.") @Max(value = 365, message = "Máximo de 365 dias.")
            int dias) {
    }

    private final VagaService vagaService;
    private final PagamentoService pagamentoService;
    private final UsuarioRepository usuarios;
    private final EmpresaRepository empresas;
    private final VagaRepository vagas;
    private final CandidaturaRepository candidaturas;

    public AdminController(VagaService vagaService, PagamentoService pagamentoService, UsuarioRepository usuarios,
            EmpresaRepository empresas, VagaRepository vagas, CandidaturaRepository candidaturas) {
        this.vagaService = vagaService;
        this.pagamentoService = pagamentoService;
        this.usuarios = usuarios;
        this.empresas = empresas;
        this.vagas = vagas;
        this.candidaturas = candidaturas;
    }

    @GetMapping("/resumo")
    public Resumo resumo() {
        return new Resumo(
                usuarios.countByPapel(Papel.CANDIDATO),
                usuarios.countByPapel(Papel.EMPRESA),
                vagas.countByStatusAndExpiraEmAfter(StatusVaga.ATIVA, LocalDateTime.now()),
                vagas.count(),
                candidaturas.count(),
                pagamentoService.receitaAprovada());
    }

    @GetMapping("/vagas")
    public PaginaResposta<VagaDtos.Gestao> vagas(@RequestParam(defaultValue = "0") int pagina) {
        return vagaService.todas(pagina);
    }

    @GetMapping("/vagas/{id}")
    public VagaDtos.Edicao vaga(@PathVariable Long id) {
        return vagaService.edicaoAdmin(id);
    }

    @PostMapping("/vagas")
    @ResponseStatus(HttpStatus.CREATED)
    public VagaDtos.Gestao criarCurada(@Valid @RequestBody VagaDtos.Salvar req) {
        return vagaService.criarCurada(req);
    }

    @PutMapping("/vagas/{id}")
    public VagaDtos.Gestao atualizar(@PathVariable Long id, @Valid @RequestBody VagaDtos.Salvar req) {
        return vagaService.atualizarAdmin(id, req);
    }

    @PatchMapping("/vagas/{id}/status")
    public ResponseEntity<Void> moderar(@PathVariable Long id, @Valid @RequestBody VagaDtos.AlterarStatus req) {
        vagaService.moderar(id, req.status());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/vagas/{id}/destaque")
    public ResponseEntity<Void> destacar(@PathVariable Long id, @Valid @RequestBody Destaque req) {
        vagaService.destacar(id, req.dias());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/vagas/{id}/destaque")
    public ResponseEntity<Void> removerDestaque(@PathVariable Long id) {
        vagaService.removerDestaque(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/empresas")
    @Transactional(readOnly = true)
    public List<EmpresaAdmin> empresas() {
        return empresas.findAllByOrderByCriadoEmDesc().stream().map(EmpresaAdmin::de).toList();
    }

    @PatchMapping("/empresas/{id}/verificacao")
    @Transactional
    public EmpresaAdmin verificar(@PathVariable Long id, @RequestBody Verificacao req) {
        Empresa e = empresas.findById(id).orElseThrow(() -> ApiException.naoEncontrado("Empresa não encontrada."));
        e.setVerificada(req.verificada());
        return EmpresaAdmin.de(e);
    }

    @GetMapping("/pagamentos")
    public List<PagamentoDtos.Resumo> pagamentos() {
        return pagamentoService.recentes();
    }
}
