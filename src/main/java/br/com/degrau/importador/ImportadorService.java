package br.com.degrau.importador;

import br.com.degrau.common.ApiException;
import br.com.degrau.common.Textos;
import br.com.degrau.config.AppProperties;
import br.com.degrau.vaga.Nivel;
import br.com.degrau.vaga.VagaDtos;
import br.com.degrau.vaga.VagaService;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Importador automático: todo dia consulta as páginas de carreira cadastradas, coloca as vagas de início de
 * carreira na fila de revisão, renova as que continuam abertas e encerra as que sumiram da origem.
 */
@Service
public class ImportadorService {

    private static final Logger log = LoggerFactory.getLogger(ImportadorService.class);
    private static final int LIMITE_DESCRICAO = 4000;

    private final FonteVagasRepository fontes;
    private final VagaImportadaRepository importadas;
    private final ClienteAts cliente;
    private final VagaService vagaService;
    private final AppProperties props;
    private final TransactionTemplate transacao;

    public ImportadorService(FonteVagasRepository fontes, VagaImportadaRepository importadas, ClienteAts cliente,
            VagaService vagaService, AppProperties props, PlatformTransactionManager transacoes) {
        this.fontes = fontes;
        this.importadas = importadas;
        this.cliente = cliente;
        this.vagaService = vagaService;
        this.props = props;
        this.transacao = new TransactionTemplate(transacoes);
    }

    // ------------------------------------------------------------------ fontes

    @Transactional(readOnly = true)
    public List<ImportadorDtos.Fonte> listarFontes() {
        return fontes.findAllByOrderByEmpresaNomeAsc().stream()
                .map(f -> ImportadorDtos.Fonte.de(f, importadas.countByFonteIdAndStatus(f.getId(), StatusImportacao.PENDENTE),
                        importadas.countByFonteIdAndStatus(f.getId(), StatusImportacao.PUBLICADA)))
                .toList();
    }

    /** Cadastra a fonte e já faz a primeira busca, para o admin ver na hora se o identificador está certo. */
    @Transactional
    public ImportadorDtos.Execucao criarFonte(ImportadorDtos.SalvarFonte req) {
        String id = identificador(req.identificador());
        if (fontes.findByTipoAndIdentificador(req.tipo(), id).isPresent()) {
            throw ApiException.invalido("Essa página de vagas já está cadastrada.");
        }
        List<VagaExterna> externas = cliente.buscar(req.tipo(), id);
        FonteVagas fonte = fontes.save(new FonteVagas(req.empresaNome().trim(), req.tipo(), id, req.somenteBrasil()));
        return sincronizar(fonte, externas);
    }

    @Transactional
    public ImportadorDtos.Fonte atualizarFonte(Long id, ImportadorDtos.AtualizarFonte req) {
        FonteVagas f = fonte(id);
        if (req.empresaNome() != null && !req.empresaNome().isBlank()) {
            f.setEmpresaNome(req.empresaNome().trim());
        }
        if (req.somenteBrasil() != null) {
            f.setSomenteBrasil(req.somenteBrasil());
        }
        if (req.ativa() != null) {
            f.setAtiva(req.ativa());
        }
        return ImportadorDtos.Fonte.de(f, importadas.countByFonteIdAndStatus(id, StatusImportacao.PENDENTE),
                importadas.countByFonteIdAndStatus(id, StatusImportacao.PUBLICADA));
    }

    /** Remove a fonte e a fila dela. As vagas já publicadas continuam no ar (podem ser encerradas na aba Vagas). */
    @Transactional
    public void removerFonte(Long id) {
        fontes.delete(fonte(id));
    }

    @Transactional
    public ImportadorDtos.Execucao executar(Long fonteId) {
        FonteVagas f = fonte(fonteId);
        return sincronizar(f, cliente.buscar(f.getTipo(), f.getIdentificador()));
    }

    /** Busca em todas as fontes ativas, cada uma na sua transação: uma fonte com erro não impede as outras. */
    public List<ImportadorDtos.Execucao> executarTodas() {
        List<Long> ids = transacao.execute(s -> fontes.findByAtivaTrue().stream().map(FonteVagas::getId).toList());
        return ids.stream().map(id -> {
            try {
                return transacao.execute(s -> executar(id));
            } catch (RuntimeException e) {
                log.warn("Importador: falha na fonte {}: {}", id, e.getMessage());
                return transacao.execute(s -> {
                    FonteVagas f = fonte(id);
                    f.registrarExecucao("Erro: " + e.getMessage());
                    return new ImportadorDtos.Execucao(f.getId(), f.getEmpresaNome(), 0, 0, 0, 0, "Erro: " + e.getMessage());
                });
            }
        }).toList();
    }

    // ------------------------------------------------------------------ fila

    @Transactional(readOnly = true)
    public List<ImportadorDtos.ItemFila> fila() {
        return importadas.comStatus(StatusImportacao.PENDENTE).stream().map(ImportadorDtos.ItemFila::de).toList();
    }

    @Transactional
    public ImportadorDtos.Publicada publicar(Long id) {
        VagaImportada v = importada(id);
        if (v.getStatus() != StatusImportacao.PENDENTE) {
            throw ApiException.invalido("Essa vaga não está mais na fila.");
        }
        if (!v.isCompleta()) {
            throw ApiException.invalido("Não consegui identificar a cidade dessa vaga. Publique pela aba "
                    + "\"Adicionar vaga\" informando cidade e estado, ou ignore.");
        }
        Long vagaId = publicarNoSite(v);
        return new ImportadorDtos.Publicada(v.getId(), vagaId);
    }

    @Transactional
    public void ignorar(Long id) {
        VagaImportada v = importada(id);
        if (v.getStatus() == StatusImportacao.PENDENTE) {
            v.setStatus(StatusImportacao.IGNORADA);
        }
    }

    @Transactional(readOnly = true)
    public long pendentes() {
        return importadas.countByStatus(StatusImportacao.PENDENTE);
    }

    // ------------------------------------------------------------------ sincronização

    private ImportadorDtos.Execucao sincronizar(FonteVagas fonte, List<VagaExterna> externas) {
        LocalDateTime agora = LocalDateTime.now();
        boolean automatico = props.importador() != null && props.importador().publicarAutomatico();
        Set<String> vistas = new HashSet<>();
        int relevantes = 0;
        int novas = 0;
        int publicadas = 0;
        for (VagaExterna e : externas) {
            Optional<Nivel> nivel = Classificador.nivel(e.titulo());
            if (nivel.isEmpty() || (fonte.isSomenteBrasil() && !Classificador.noBrasil(e.local()))) {
                continue;
            }
            relevantes++;
            vistas.add(e.externoId());
            Optional<VagaImportada> existente = importadas.findByFonteIdAndExternoId(fonte.getId(), e.externoId());
            if (existente.isEmpty()) {
                VagaImportada nova = new VagaImportada(fonte, e.externoId());
                preencher(nova, e, nivel.get());
                importadas.save(nova);
                novas++;
                if (automatico && nova.isCompleta()) {
                    publicarNoSite(nova);
                    publicadas++;
                }
                continue;
            }
            VagaImportada v = existente.get();
            v.setVistaEm(agora);
            switch (v.getStatus()) {
                case PENDENTE -> preencher(v, e, nivel.get());
                case PUBLICADA -> {
                    if (v.getVagaId() != null) {
                        vagaService.manterImportada(v.getVagaId());
                    }
                }
                case ENCERRADA -> {
                    // Reabriu na origem: volta para a fila
                    preencher(v, e, nivel.get());
                    v.setStatus(StatusImportacao.PENDENTE);
                    v.setVagaId(null);
                    novas++;
                }
                case IGNORADA -> {
                    // continua ignorada
                }
            }
        }
        int encerradas = 0;
        for (VagaImportada v : importadas.findByFonteId(fonte.getId())) {
            boolean ativa = v.getStatus() == StatusImportacao.PENDENTE || v.getStatus() == StatusImportacao.PUBLICADA;
            if (ativa && !vistas.contains(v.getExternoId())) {
                if (v.getStatus() == StatusImportacao.PUBLICADA && v.getVagaId() != null) {
                    vagaService.encerrarImportada(v.getVagaId());
                }
                v.setStatus(StatusImportacao.ENCERRADA);
                encerradas++;
            }
        }
        String resumo = externas.size() + " vagas na página, " + relevantes + " de início de carreira"
                + (fonte.isSomenteBrasil() ? " no Brasil" : "") + ", " + novas + " novas"
                + (publicadas > 0 ? " (" + publicadas + " publicadas)" : "") + ", " + encerradas + " encerradas";
        fonte.registrarExecucao(resumo);
        log.info("Importador {}: {}", fonte.getEmpresaNome(), resumo);
        return new ImportadorDtos.Execucao(fonte.getId(), fonte.getEmpresaNome(), externas.size(), relevantes, novas,
                encerradas, resumo);
    }

    private void preencher(VagaImportada v, VagaExterna e, Nivel nivel) {
        String textoCompleto = HtmlTexto.paraTexto(e.descricaoHtml());
        String descricao = HtmlTexto.cortar(textoCompleto, LIMITE_DESCRICAO);
        if (descricao == null || descricao.isBlank()) {
            descricao = "Veja a descrição completa e candidate-se no site da empresa.";
        }
        String titulo = Classificador.limparTitulo(e.titulo(), v.getFonte().getEmpresaNome());
        v.setTitulo(titulo.length() > 140 ? titulo.substring(0, 140) : titulo);
        v.setLocalTexto(e.local() == null ? null : (e.local().length() > 200 ? e.local().substring(0, 200) : e.local()));
        v.setDescricao(descricao);
        v.setLink(e.link().length() > 500 ? e.link().substring(0, 500) : e.link());
        v.setNivel(nivel);
        v.setArea(Classificador.area(e.titulo(), e.departamento(), textoCompleto));
        v.setModelo(Classificador.modelo(e.dicaModelo(), e.local(), e.titulo(), textoCompleto));
        v.setContrato(Classificador.contrato(nivel, e.compromisso()));
        Optional<String[]> cidade = Classificador.cidadeUf(e.local());
        v.setCidade(cidade.map(c -> c[0]).orElse(null));
        v.setEstado(cidade.map(c -> c[1]).orElse(null));
        v.setTecnologias(Classificador.tecnologias(e.titulo(), descricao));
    }

    private Long publicarNoSite(VagaImportada v) {
        VagaDtos.Salvar req = new VagaDtos.Salvar(v.getTitulo(), v.getDescricao(), null, null, v.getArea(), v.getNivel(),
                v.getModelo(), v.getContrato(), v.getCidade(), v.getEstado(), null, null, v.getTecnologias(), v.getLink(),
                v.getFonte().getEmpresaNome());
        Long vagaId = vagaService.criarCurada(req).id();
        v.setVagaId(vagaId);
        v.setStatus(StatusImportacao.PUBLICADA);
        return vagaId;
    }

    // ------------------------------------------------------------------ apoio

    /** Aceita o identificador puro ("nubank") ou o endereço inteiro da página de carreiras. */
    static String identificador(String valor) {
        String t = Textos.limpar(valor);
        if (t == null) {
            throw ApiException.invalido("Informe o identificador da página de vagas.");
        }
        t = t.replaceFirst("^https?://", "")
                .replaceFirst("^(job-boards|boards|jobs)(\\.eu)?\\.(greenhouse\\.io|lever\\.co)/", "")
                .replaceFirst("^boards-api\\.greenhouse\\.io/v1/boards/", "")
                .replaceFirst("^api(\\.eu)?\\.lever\\.co/v0/postings/", "");
        int fim = t.indexOf('/');
        if (fim > 0) {
            t = t.substring(0, fim);
        }
        int consulta = t.indexOf('?');
        if (consulta > 0) {
            t = t.substring(0, consulta);
        }
        t = t.toLowerCase(Locale.ROOT);
        if (!t.matches("[a-z0-9][a-z0-9_-]{0,119}")) {
            throw ApiException.invalido("Identificador inválido. Use só o nome que aparece no endereço da página, "
                    + "por exemplo: jobs.lever.co/empresa → empresa.");
        }
        return t;
    }

    private FonteVagas fonte(Long id) {
        return fontes.findById(id).orElseThrow(() -> ApiException.naoEncontrado("Fonte não encontrada."));
    }

    private VagaImportada importada(Long id) {
        return importadas.findById(id).orElseThrow(() -> ApiException.naoEncontrado("Vaga da fila não encontrada."));
    }
}
