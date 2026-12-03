package br.com.degrau.vaga;

import br.com.degrau.common.PaginaResposta;
import br.com.degrau.estatistica.EstatisticaService;
import br.com.degrau.seguranca.UsuarioAutenticado;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Busca e página de vagas — aberto a todos, sem login. */
@RestController
@RequestMapping("/api/vagas")
public class VagaPublicaController {

    private final VagaService service;

    private final EstatisticaService estatisticas;

    public VagaPublicaController(VagaService service, EstatisticaService estatisticas) {
        this.service = service;
        this.estatisticas = estatisticas;
    }

    @GetMapping
    public PaginaResposta<VagaDtos.Resumo> buscar(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Area area,
            @RequestParam(required = false) Nivel nivel,
            @RequestParam(required = false) Modelo modelo,
            @RequestParam(required = false) Contrato contrato,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) String cidade,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "12") int tamanho) {
        VagaFiltro filtro = new VagaFiltro(q, area, nivel, modelo, contrato, estado, cidade, false);
        return service.buscar(filtro, pagina, tamanho);
    }

    @GetMapping("/destaques")
    public List<VagaDtos.Resumo> destaques() {
        return service.destaques(6);
    }

    @GetMapping("/estatisticas")
    public VagaDtos.Estatisticas estatisticas() {
        return service.estatisticas();
    }

    @GetMapping("/{id}")
    public VagaDtos.Detalhe detalhe(@PathVariable Long id, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.detalhe(id, usuario);
    }

    @PostMapping("/{id}/clique")
    public Map<String, String> clique(@PathVariable Long id) {
        String link = service.registrarClique(id);
        try {
            estatisticas.registrarClique();
        } catch (RuntimeException ignorada) {
            // contador do dia nunca pode impedir a pessoa de ir para a vaga
        }
        return Map.of("link", link);
    }
}
