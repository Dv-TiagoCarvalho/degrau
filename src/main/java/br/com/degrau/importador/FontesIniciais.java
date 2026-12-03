package br.com.degrau.importador;

import br.com.degrau.config.AppProperties;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Na primeira subida (importador sem nenhuma empresa), cadastra as páginas de carreira de
 * app.importador.fontes-iniciais e faz a primeira busca em segundo plano, para o site já nascer com vagas reais
 * na fila de revisão. Se o admin apagar todas as fontes, elas voltam na próxima reinicialização.
 */
@Component
public class FontesIniciais {

    private static final Logger log = LoggerFactory.getLogger(FontesIniciais.class);

    private final AppProperties props;
    private final FonteVagasRepository fontes;
    private final ImportadorService importador;
    private final TransactionTemplate transacao;

    public FontesIniciais(AppProperties props, FonteVagasRepository fontes, ImportadorService importador,
            PlatformTransactionManager transacoes) {
        this.props = props;
        this.fontes = fontes;
        this.importador = importador;
        this.transacao = new TransactionTemplate(transacoes);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void cadastrar() {
        AppProperties.Importador config = props.importador();
        if (config == null || config.fontesIniciais().isEmpty()) {
            return;
        }
        Integer criadas = transacao.execute(s -> {
            if (fontes.count() > 0) {
                return 0;
            }
            int total = 0;
            for (AppProperties.FonteInicial f : config.fontesIniciais()) {
                try {
                    TipoFonte tipo = TipoFonte.valueOf(f.tipo().trim().toUpperCase(Locale.ROOT));
                    String id = ImportadorService.identificador(f.identificador());
                    fontes.save(new FonteVagas(f.empresa().trim(), tipo, id, true));
                    total++;
                } catch (RuntimeException e) {
                    log.warn("Fonte inicial ignorada ({}): {}", f, e.getMessage());
                }
            }
            return total;
        });
        if (criadas == null || criadas == 0) {
            return;
        }
        log.info("Importador: {} empresa(s) cadastrada(s) na primeira subida", criadas);
        if (config.ativo()) {
            Thread busca = new Thread(() -> {
                try {
                    importador.executarTodas();
                } catch (RuntimeException e) {
                    log.warn("Importador: falha na primeira busca: {}", e.getMessage());
                }
            }, "importador-primeira-busca");
            busca.setDaemon(true);
            busca.start();
        }
    }
}
