package br.com.degrau.site;

import br.com.degrau.candidatura.StatusCandidatura;
import br.com.degrau.common.Opcao;
import br.com.degrau.common.Rotulado;
import br.com.degrau.config.AppProperties;
import br.com.degrau.pagamento.PagamentoService;
import br.com.degrau.vaga.Area;
import br.com.degrau.vaga.Contrato;
import br.com.degrau.vaga.Modelo;
import br.com.degrau.vaga.Nivel;
import br.com.degrau.vaga.StatusVaga;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Listas e configurações que o site usa (fonte única: os enums do back-end). */
@RestController
public class ConfigController {

    public record Config(
            String nome,
            boolean pagamentoSimulado,
            int diasValidade,
            List<AppProperties.Plano> planos,
            List<Opcao> areas,
            List<Opcao> niveis,
            List<Opcao> modelos,
            List<Opcao> contratos,
            List<Opcao> statusVaga,
            List<Opcao> statusCandidatura) {
    }

    private final Config config;

    public ConfigController(AppProperties props, PagamentoService pagamentos) {
        this.config = new Config(
                props.nome(),
                pagamentos.simulacao(),
                props.vagas().diasValidade(),
                props.pagamento().planos(),
                Rotulado.opcoes(Area.class),
                Rotulado.opcoes(Nivel.class),
                Rotulado.opcoes(Modelo.class),
                Rotulado.opcoes(Contrato.class),
                Rotulado.opcoes(StatusVaga.class),
                Rotulado.opcoes(StatusCandidatura.class));
    }

    @GetMapping("/api/config")
    public Config config() {
        return config;
    }
}
