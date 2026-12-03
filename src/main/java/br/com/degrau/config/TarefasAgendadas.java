package br.com.degrau.config;

import br.com.degrau.importador.ImportadorService;
import br.com.degrau.vaga.VagaRepository;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class TarefasAgendadas {

    private static final Logger log = LoggerFactory.getLogger(TarefasAgendadas.class);

    private final VagaRepository vagas;
    private final ImportadorService importador;
    private final AppProperties props;

    public TarefasAgendadas(VagaRepository vagas, ImportadorService importador, AppProperties props) {
        this.vagas = vagas;
        this.importador = importador;
        this.props = props;
    }

    /** Todo dia (6h por padrão) busca vagas novas nas páginas de carreira cadastradas no painel Admin. */
    @Scheduled(cron = "${app.importador.cron:0 0 6 * * *}", zone = "America/Sao_Paulo")
    public void importarVagas() {
        if (props.importador() == null || !props.importador().ativo()) {
            return;
        }
        try {
            importador.executarTodas();
        } catch (RuntimeException e) {
            log.error("Importador: falha na busca diária: {}", e.getMessage());
        }
    }

    /** A cada 10 minutos tira o selo das vagas cujo destaque venceu. */
    @Scheduled(fixedDelay = 600_000, initialDelay = 30_000)
    @Transactional
    public void limparDestaquesVencidos() {
        int total = vagas.limparDestaquesVencidos(LocalDateTime.now());
        if (total > 0) {
            log.info("{} destaque(s) vencido(s) removido(s)", total);
        }
    }
}
