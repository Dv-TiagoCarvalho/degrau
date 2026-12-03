package br.com.degrau.candidatura;

import br.com.degrau.candidato.Candidato;
import br.com.degrau.candidato.CandidatoService;
import br.com.degrau.candidato.CurriculoRepository;
import br.com.degrau.common.ApiException;
import br.com.degrau.common.Arquivo;
import br.com.degrau.common.Textos;
import br.com.degrau.email.EmailService;
import br.com.degrau.empresa.Empresa;
import br.com.degrau.empresa.EmpresaService;
import br.com.degrau.vaga.Vaga;
import br.com.degrau.vaga.VagaRepository;
import br.com.degrau.vaga.VagaService;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CandidaturaService {

    private final CandidaturaRepository candidaturas;
    private final CandidatoService candidatoService;
    private final EmpresaService empresaService;
    private final VagaService vagaService;
    private final VagaRepository vagas;
    private final CurriculoRepository curriculos;
    private final EmailService email;

    public CandidaturaService(CandidaturaRepository candidaturas, CandidatoService candidatoService,
            EmpresaService empresaService, VagaService vagaService, VagaRepository vagas,
            CurriculoRepository curriculos, EmailService email) {
        this.candidaturas = candidaturas;
        this.candidatoService = candidatoService;
        this.empresaService = empresaService;
        this.vagaService = vagaService;
        this.vagas = vagas;
        this.curriculos = curriculos;
        this.email = email;
    }

    // ------------------------------------------------------------------ candidato

    @Transactional
    public CandidaturaDtos.DoCandidato candidatar(Long usuarioId, CandidaturaDtos.Nova req) {
        Candidato candidato = candidatoService.doUsuario(usuarioId);
        LocalDateTime agora = LocalDateTime.now();
        Vaga vaga = vagas.findById(req.vagaId())
                .filter(v -> v.isPublica(agora))
                .orElseThrow(() -> ApiException.naoEncontrado("Esta vaga não está mais disponível."));
        if (vaga.isExterna()) {
            throw ApiException.invalido("A candidatura desta vaga é feita no site da empresa.");
        }
        if (candidaturas.existsByVagaIdAndCandidatoId(vaga.getId(), candidato.getId())) {
            throw ApiException.conflito("Você já se candidatou a esta vaga.");
        }
        Candidatura nova = candidaturas.save(new Candidatura(vaga, candidato, Textos.limpar(req.mensagem())));
        if (vaga.getEmpresa() != null) {
            email.novaCandidatura(vaga.getEmpresa().getUsuario().getEmail(), candidato.getUsuario().getNome(),
                    vaga.getTitulo(), vaga.getId());
        }
        return CandidaturaDtos.DoCandidato.de(nova, agora);
    }

    @Transactional(readOnly = true)
    public List<CandidaturaDtos.DoCandidato> minhas(Long usuarioId) {
        Candidato candidato = candidatoService.doUsuario(usuarioId);
        LocalDateTime agora = LocalDateTime.now();
        return candidaturas.findByCandidatoIdOrderByCriadaEmDesc(candidato.getId()).stream()
                .map(c -> CandidaturaDtos.DoCandidato.de(c, agora))
                .toList();
    }

    @Transactional
    public void desistir(Long usuarioId, Long candidaturaId) {
        Candidato candidato = candidatoService.doUsuario(usuarioId);
        Candidatura candidatura = candidaturas.findById(candidaturaId)
                .filter(c -> c.getCandidato().getId().equals(candidato.getId()))
                .orElseThrow(() -> ApiException.naoEncontrado("Candidatura não encontrada."));
        candidaturas.delete(candidatura);
    }

    // ------------------------------------------------------------------ empresa

    @Transactional(readOnly = true)
    public List<CandidaturaDtos.ParaEmpresa> daVaga(Long usuarioId, Long vagaId) {
        Vaga vaga = vagaService.daEmpresa(usuarioId, vagaId);
        return candidaturas.findByVagaIdOrderByCriadaEmDesc(vaga.getId()).stream()
                .map(this::paraEmpresa)
                .toList();
    }

    @Transactional
    public CandidaturaDtos.ParaEmpresa alterarStatus(Long usuarioId, Long candidaturaId, StatusCandidatura status) {
        Candidatura c = daEmpresa(usuarioId, candidaturaId);
        if (c.getStatus() != status) {
            c.setStatus(status);
            c.setAtualizadaEm(LocalDateTime.now());
            email.statusCandidatura(c.getCandidato().getUsuario().getEmail(), c.getCandidato().getUsuario().getNome(),
                    c.getVaga().getTitulo(), c.getVaga().getEmpresaNome(), status.getRotulo());
        }
        return paraEmpresa(c);
    }

    @Transactional(readOnly = true)
    public Arquivo curriculo(Long usuarioId, Long candidaturaId) {
        Candidatura c = daEmpresa(usuarioId, candidaturaId);
        return candidatoService.arquivoDoCandidato(c.getCandidato().getId())
                .orElseThrow(() -> ApiException.naoEncontrado("Este candidato não enviou currículo."));
    }

    private Candidatura daEmpresa(Long usuarioId, Long candidaturaId) {
        Empresa empresa = empresaService.doUsuario(usuarioId);
        return candidaturas.findById(candidaturaId)
                .filter(c -> c.getVaga().pertenceA(empresa.getId()))
                .orElseThrow(() -> ApiException.naoEncontrado("Candidatura não encontrada."));
    }

    private CandidaturaDtos.ParaEmpresa paraEmpresa(Candidatura c) {
        boolean temCurriculo = curriculos.existsByCandidatoId(c.getCandidato().getId());
        return new CandidaturaDtos.ParaEmpresa(c.getId(), c.getVaga().getId(), c.getStatus(), c.getMensagem(),
                c.getCriadaEm(), CandidaturaDtos.CandidatoResumo.de(c.getCandidato(), temCurriculo));
    }
}
