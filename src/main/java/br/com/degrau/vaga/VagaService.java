package br.com.degrau.vaga;

import br.com.degrau.candidato.CandidatoRepository;
import br.com.degrau.candidatura.CandidaturaRepository;
import br.com.degrau.candidatura.StatusCandidatura;
import br.com.degrau.common.ApiException;
import br.com.degrau.common.PaginaResposta;
import br.com.degrau.common.Textos;
import br.com.degrau.config.AppProperties;
import br.com.degrau.empresa.Empresa;
import br.com.degrau.empresa.EmpresaService;
import br.com.degrau.seguranca.UsuarioAutenticado;
import br.com.degrau.seo.Slugs;
import br.com.degrau.usuario.Papel;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VagaService {

    /** Destaques primeiro, depois as mais recentes. */
    private static final Sort ORDEM_PUBLICA = Sort.by(Sort.Order.desc("destaqueAte"), Sort.Order.desc("criadaEm"));

    private static final Set<StatusVaga> STATUS_PERMITIDOS_EMPRESA =
            EnumSet.of(StatusVaga.ATIVA, StatusVaga.PAUSADA, StatusVaga.ENCERRADA);

    private final VagaRepository vagas;
    private final EmpresaService empresas;
    private final CandidaturaRepository candidaturas;
    private final CandidatoRepository candidatos;
    private final AppProperties props;

    public VagaService(VagaRepository vagas, EmpresaService empresas, CandidaturaRepository candidaturas,
            CandidatoRepository candidatos, AppProperties props) {
        this.vagas = vagas;
        this.empresas = empresas;
        this.candidaturas = candidaturas;
        this.candidatos = candidatos;
        this.props = props;
    }

    // ------------------------------------------------------------------ público

    @Transactional(readOnly = true)
    public PaginaResposta<VagaDtos.Resumo> buscar(VagaFiltro filtro, int pagina, int tamanho) {
        LocalDateTime agora = LocalDateTime.now();
        PageRequest pageable = PageRequest.of(Math.max(pagina, 0), Math.min(Math.max(tamanho, 1), 50), ORDEM_PUBLICA);
        Page<VagaDtos.Resumo> resultado = vagas.findAll(filtro.especificacao(agora), pageable)
                .map(v -> VagaDtos.Resumo.de(v, agora));
        return PaginaResposta.de(resultado);
    }

    @Transactional(readOnly = true)
    public List<VagaDtos.Resumo> destaques(int limite) {
        LocalDateTime agora = LocalDateTime.now();
        return vagas.findAll(VagaFiltro.destaques().especificacao(agora), PageRequest.of(0, limite, ORDEM_PUBLICA))
                .map(v -> VagaDtos.Resumo.de(v, agora))
                .getContent();
    }

    @Transactional(readOnly = true)
    public VagaDtos.Estatisticas estatisticas() {
        LocalDateTime agora = LocalDateTime.now();
        Map<Area, Long> porArea = new EnumMap<>(Area.class);
        for (Object[] linha : vagas.contarPorArea(StatusVaga.ATIVA, agora)) {
            porArea.put((Area) linha[0], ((Number) linha[1]).longValue());
        }
        List<VagaDtos.AreaTotal> areas = Arrays.stream(Area.values())
                .map(a -> new VagaDtos.AreaTotal(a, a.getRotulo(), porArea.getOrDefault(a, 0L)))
                .toList();
        long total = porArea.values().stream().mapToLong(Long::longValue).sum();
        return new VagaDtos.Estatisticas(total, areas);
    }

    /** Página da vaga. Empresa dona e admin conseguem ver a vaga mesmo pausada (pré-visualização). */
    @Transactional
    public VagaDtos.Detalhe detalhe(Long id, UsuarioAutenticado usuario) {
        LocalDateTime agora = LocalDateTime.now();
        Vaga vaga = vagas.findById(id)
                .filter(v -> v.isPublica(agora) || podeGerenciar(v, usuario))
                .orElseThrow(() -> ApiException.naoEncontrado("Esta vaga não está mais disponível."));
        if (vaga.isPublica(agora)) {
            vagas.incrementarVisualizacoes(id);
        }
        boolean jaCandidatou = false;
        if (usuario != null && usuario.papel() == Papel.CANDIDATO) {
            jaCandidatou = candidatos.findByUsuarioId(usuario.id())
                    .map(c -> candidaturas.existsByVagaIdAndCandidatoId(id, c.getId()))
                    .orElse(false);
        }
        return VagaDtos.Detalhe.de(vaga, agora, jaCandidatou);
    }

    /** Qualquer vaga pelo id, aberta ou não (a página decide entre conteúdo, "encerrada" ou 410). */
    @Transactional(readOnly = true)
    public Optional<Vaga> qualquer(Long id) {
        return vagas.findById(id);
    }

    @Transactional(readOnly = true)
    public List<Vaga> publicasParaSitemap(Pageable pageable) {
        return vagas.publicas(StatusVaga.ATIVA, LocalDateTime.now(), pageable);
    }

    /** Usado pela página com SEO (Google Vagas): só vagas públicas. */
    @Transactional(readOnly = true)
    public Optional<Vaga> publica(Long id) {
        LocalDateTime agora = LocalDateTime.now();
        return vagas.findById(id).filter(v -> v.isPublica(agora));
    }

    /** Conta o clique em "Candidatar no site da empresa" e devolve o link. */
    @Transactional
    public String registrarClique(Long id) {
        Vaga vaga = publica(id)
                .filter(Vaga::isExterna)
                .orElseThrow(() -> ApiException.naoEncontrado("Esta vaga não está mais disponível."));
        vagas.incrementarCliques(id);
        return vaga.getLinkExterno();
    }

    // ------------------------------------------------------------------ empresa

    @Transactional(readOnly = true)
    public List<VagaDtos.Gestao> daEmpresa(Long usuarioId) {
        Empresa empresa = empresas.doUsuario(usuarioId);
        LocalDateTime agora = LocalDateTime.now();
        Map<Long, long[]> contagem = new HashMap<>();
        for (Object[] linha : candidaturas.contarPorVagaEStatus(empresa.getId())) {
            long[] c = contagem.computeIfAbsent((Long) linha[0], k -> new long[2]);
            long quantidade = ((Number) linha[2]).longValue();
            c[0] += quantidade;
            if (linha[1] == StatusCandidatura.ENVIADA) {
                c[1] += quantidade;
            }
        }
        return vagas.findByEmpresaIdOrderByCriadaEmDesc(empresa.getId()).stream()
                .map(v -> {
                    long[] c = contagem.getOrDefault(v.getId(), new long[2]);
                    return VagaDtos.Gestao.de(v, agora, c[0], c[1]);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public VagaDtos.Edicao paraEdicao(Long usuarioId, Long vagaId) {
        return VagaDtos.Edicao.de(daEmpresa(usuarioId, vagaId));
    }

    @Transactional
    public VagaDtos.Gestao criar(Long usuarioId, VagaDtos.Salvar req) {
        Empresa empresa = empresas.doUsuario(usuarioId);
        Vaga vaga = new Vaga(empresa, empresa.getNome(), props.vagas().diasValidade());
        aplicar(vaga, req);
        vaga.setSlug(Slugs.vaga(vaga.getTitulo(), vaga.getCidade()));
        vagas.save(vaga);
        return VagaDtos.Gestao.de(vaga, LocalDateTime.now(), 0, 0);
    }

    @Transactional
    public VagaDtos.Gestao atualizar(Long usuarioId, Long vagaId, VagaDtos.Salvar req) {
        Vaga vaga = daEmpresa(usuarioId, vagaId);
        if (vaga.getStatus() == StatusVaga.REMOVIDA) {
            throw ApiException.proibido("Esta vaga foi removida pela moderação e não pode ser editada.");
        }
        aplicar(vaga, req);
        vaga.setAtualizadaEm(LocalDateTime.now());
        return VagaDtos.Gestao.de(vaga, LocalDateTime.now(), 0, 0);
    }

    @Transactional
    public void alterarStatus(Long usuarioId, Long vagaId, StatusVaga status) {
        Vaga vaga = daEmpresa(usuarioId, vagaId);
        if (vaga.getStatus() == StatusVaga.REMOVIDA) {
            throw ApiException.proibido("Esta vaga foi removida pela moderação.");
        }
        if (!STATUS_PERMITIDOS_EMPRESA.contains(status)) {
            throw ApiException.invalido("Situação inválida.");
        }
        vaga.setStatus(status);
        vaga.setAtualizadaEm(LocalDateTime.now());
    }

    /** Estende a validade da vaga por mais um período e reativa se estiver encerrada. */
    @Transactional
    public void renovar(Long usuarioId, Long vagaId) {
        Vaga vaga = daEmpresa(usuarioId, vagaId);
        if (vaga.getStatus() == StatusVaga.REMOVIDA) {
            throw ApiException.proibido("Esta vaga foi removida pela moderação.");
        }
        LocalDateTime agora = LocalDateTime.now();
        vaga.setExpiraEm(agora.plusDays(props.vagas().diasValidade()));
        vaga.setStatus(StatusVaga.ATIVA);
        vaga.setAtualizadaEm(agora);
    }

    /** Busca uma vaga garantindo que pertence à empresa do usuário logado. */
    public Vaga daEmpresa(Long usuarioId, Long vagaId) {
        Empresa empresa = empresas.doUsuario(usuarioId);
        return vagas.findById(vagaId)
                .filter(v -> v.pertenceA(empresa.getId()))
                .orElseThrow(() -> ApiException.naoEncontrado("Vaga não encontrada."));
    }

    // ------------------------------------------------------------------ admin

    @Transactional(readOnly = true)
    public PaginaResposta<VagaDtos.Gestao> todas(int pagina) {
        LocalDateTime agora = LocalDateTime.now();
        Page<VagaDtos.Gestao> resultado = vagas.findAllByOrderByCriadaEmDesc(PageRequest.of(Math.max(pagina, 0), 30))
                .map(v -> VagaDtos.Gestao.de(v, agora, 0, 0));
        return PaginaResposta.de(resultado);
    }

    @Transactional(readOnly = true)
    public VagaDtos.Edicao edicaoAdmin(Long id) {
        return VagaDtos.Edicao.de(buscar(id));
    }

    /** Vaga curada: encontrada em outro site e publicada pelo admin com link para a candidatura original. */
    @Transactional
    public VagaDtos.Gestao criarCurada(VagaDtos.Salvar req) {
        String empresaNome = Textos.limpar(req.empresaNome());
        if (empresaNome == null) {
            throw ApiException.invalido("Informe o nome da empresa.");
        }
        if (Textos.limpar(req.linkExterno()) == null) {
            throw ApiException.invalido("Vagas de outros sites precisam do link de candidatura no site da empresa.");
        }
        Vaga vaga = new Vaga(null, empresaNome, props.vagas().diasValidade());
        aplicar(vaga, req);
        vaga.setSlug(Slugs.vaga(vaga.getTitulo(), vaga.getCidade()));
        vagas.save(vaga);
        return VagaDtos.Gestao.de(vaga, LocalDateTime.now(), 0, 0);
    }

    // ------------------------------------------------------------------ importador automático

    /** A vaga sumiu da página de carreiras da empresa: sai do ar aqui também. */
    @Transactional
    public void encerrarImportada(Long vagaId) {
        vagas.findById(vagaId).filter(v -> v.getStatus() == StatusVaga.ATIVA).ifPresent(v -> {
            v.setStatus(StatusVaga.ENCERRADA);
            v.setAtualizadaEm(LocalDateTime.now());
        });
    }

    /** A vaga continua aberta na origem: renova a validade antes de vencer, para não sair do ar à toa. */
    @Transactional
    public void manterImportada(Long vagaId) {
        LocalDateTime agora = LocalDateTime.now();
        vagas.findById(vagaId)
                .filter(v -> v.getStatus() == StatusVaga.ATIVA && v.getExpiraEm().isBefore(agora.plusDays(7)))
                .ifPresent(v -> v.setExpiraEm(agora.plusDays(props.vagas().diasValidade())));
    }

    @Transactional
    public VagaDtos.Gestao atualizarAdmin(Long id, VagaDtos.Salvar req) {
        Vaga vaga = buscar(id);
        aplicar(vaga, req);
        String empresaNome = Textos.limpar(req.empresaNome());
        if (vaga.getEmpresa() == null && empresaNome != null) {
            vaga.setEmpresaNome(empresaNome);
        }
        vaga.setAtualizadaEm(LocalDateTime.now());
        return VagaDtos.Gestao.de(vaga, LocalDateTime.now(), 0, 0);
    }

    @Transactional
    public void moderar(Long id, StatusVaga status) {
        Vaga vaga = buscar(id);
        vaga.setStatus(status);
        vaga.setAtualizadaEm(LocalDateTime.now());
    }

    @Transactional
    public void destacar(Long id, int dias) {
        if (dias < 1 || dias > 365) {
            throw ApiException.invalido("Informe entre 1 e 365 dias.");
        }
        buscar(id).estenderDestaque(dias, LocalDateTime.now());
    }

    @Transactional
    public void removerDestaque(Long id) {
        buscar(id).setDestaqueAte(null);
    }

    // ------------------------------------------------------------------ apoio

    private Vaga buscar(Long id) {
        return vagas.findById(id).orElseThrow(() -> ApiException.naoEncontrado("Vaga não encontrada."));
    }

    private boolean podeGerenciar(Vaga vaga, UsuarioAutenticado usuario) {
        if (usuario == null) {
            return false;
        }
        if (usuario.papel() == Papel.ADMIN) {
            return true;
        }
        if (usuario.papel() == Papel.EMPRESA && vaga.getEmpresa() != null) {
            return vaga.getEmpresa().getUsuario().getId().equals(usuario.id());
        }
        return false;
    }

    private void aplicar(Vaga v, VagaDtos.Salvar req) {
        v.setTitulo(req.titulo().trim());
        v.setDescricao(req.descricao().trim());
        v.setRequisitos(Textos.limpar(req.requisitos()));
        v.setBeneficios(Textos.limpar(req.beneficios()));
        v.setArea(req.area());
        v.setNivel(req.nivel());
        v.setModelo(req.modelo());
        v.setContrato(req.contrato());
        v.setCidade(Textos.limpar(req.cidade()));
        v.setEstado(Textos.uf(req.estado()));
        if (req.modelo() != Modelo.REMOTO && (v.getCidade() == null || v.getEstado() == null)) {
            throw ApiException.invalido("Informe a cidade e o estado para vagas presenciais ou híbridas.");
        }
        if (req.salarioMin() != null && req.salarioMax() != null && req.salarioMax().compareTo(req.salarioMin()) < 0) {
            throw ApiException.invalido("O salário máximo não pode ser menor que o mínimo.");
        }
        v.setSalarioMin(req.salarioMin());
        v.setSalarioMax(req.salarioMax());
        v.setTecnologias(Textos.tags(req.tecnologias()));
        v.setLinkExterno(Textos.url(req.linkExterno(), "Link para candidatura"));
    }
}
