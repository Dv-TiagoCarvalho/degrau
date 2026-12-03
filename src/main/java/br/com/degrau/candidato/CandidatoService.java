package br.com.degrau.candidato;

import br.com.degrau.common.ApiException;
import br.com.degrau.common.Arquivo;
import br.com.degrau.common.Textos;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CandidatoService {

    private static final long TAMANHO_MAXIMO = 5L * 1024 * 1024;

    private final CandidatoRepository candidatos;
    private final CurriculoRepository curriculos;

    public CandidatoService(CandidatoRepository candidatos, CurriculoRepository curriculos) {
        this.candidatos = candidatos;
        this.curriculos = curriculos;
    }

    public Candidato doUsuario(Long usuarioId) {
        return candidatos.findByUsuarioId(usuarioId)
                .orElseThrow(() -> ApiException.naoEncontrado("Perfil de candidato não encontrado."));
    }

    @Transactional(readOnly = true)
    public CandidatoDtos.Perfil perfil(Long usuarioId) {
        return montar(doUsuario(usuarioId));
    }

    @Transactional
    public CandidatoDtos.Perfil atualizar(Long usuarioId, CandidatoDtos.AtualizarPerfil req) {
        Candidato c = doUsuario(usuarioId);
        c.getUsuario().setNome(req.nome().trim());
        c.setTelefone(Textos.limpar(req.telefone()));
        c.setCidade(Textos.limpar(req.cidade()));
        c.setEstado(Textos.uf(req.estado()));
        c.setTitulo(Textos.limpar(req.titulo()));
        c.setSobre(Textos.limpar(req.sobre()));
        c.setArea(req.area());
        c.setNivel(req.nivel());
        c.setFormacao(Textos.limpar(req.formacao()));
        c.setLinkedin(Textos.url(req.linkedin(), "LinkedIn"));
        c.setGithub(Textos.url(req.github(), "GitHub"));
        c.setPortfolio(Textos.url(req.portfolio(), "Portfólio"));
        c.setHabilidades(Textos.tags(req.habilidades()));
        c.setAtualizadoEm(LocalDateTime.now());
        return montar(c);
    }

    @Transactional
    public CurriculoInfo enviarCurriculo(Long usuarioId, MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw ApiException.invalido("Escolha um arquivo PDF.");
        }
        if (arquivo.getSize() > TAMANHO_MAXIMO) {
            throw ApiException.invalido("O currículo deve ter no máximo 5 MB.");
        }
        byte[] bytes;
        try {
            bytes = arquivo.getBytes();
        } catch (IOException e) {
            throw ApiException.invalido("Não foi possível ler o arquivo. Tente novamente.");
        }
        if (!ehPdf(bytes)) {
            throw ApiException.invalido("O currículo precisa estar em PDF.");
        }
        Candidato candidato = doUsuario(usuarioId);
        Curriculo curriculo = curriculos.findByCandidatoId(candidato.getId()).orElseGet(() -> new Curriculo(candidato));
        curriculo.setNomeArquivo(nomeSeguro(arquivo.getOriginalFilename()));
        curriculo.setTipoConteudo("application/pdf");
        curriculo.setTamanho(bytes.length);
        curriculo.setConteudo(bytes);
        curriculo.setEnviadoEm(LocalDateTime.now());
        curriculos.save(curriculo);
        candidato.setAtualizadoEm(LocalDateTime.now());
        return new CurriculoInfo(curriculo.getNomeArquivo(), curriculo.getTamanho(), curriculo.getEnviadoEm());
    }

    @Transactional(readOnly = true)
    public Arquivo baixarCurriculo(Long usuarioId) {
        Candidato candidato = doUsuario(usuarioId);
        return arquivoDoCandidato(candidato.getId())
                .orElseThrow(() -> ApiException.naoEncontrado("Você ainda não enviou um currículo."));
    }

    @Transactional
    public void removerCurriculo(Long usuarioId) {
        Candidato candidato = doUsuario(usuarioId);
        curriculos.findByCandidatoId(candidato.getId()).ifPresent(curriculos::delete);
    }

    /** Usado pelas empresas para baixar o currículo de quem se candidatou. */
    @Transactional(readOnly = true)
    public Optional<Arquivo> arquivoDoCandidato(Long candidatoId) {
        return curriculos.findByCandidatoId(candidatoId)
                .map(c -> new Arquivo(c.getNomeArquivo(), c.getTipoConteudo(), c.getConteudo()));
    }

    private CandidatoDtos.Perfil montar(Candidato c) {
        CurriculoInfo curriculo = curriculos.buscarInfo(c.getId()).orElse(null);
        return new CandidatoDtos.Perfil(
                c.getUsuario().getNome(), c.getUsuario().getEmail(), c.getTelefone(), c.getCidade(), c.getEstado(),
                c.getTitulo(), c.getSobre(), c.getArea(), c.getNivel(), c.getFormacao(), c.getLinkedin(),
                c.getGithub(), c.getPortfolio(), c.getHabilidades(), curriculo, completude(c, curriculo != null));
    }

    /** Percentual de preenchimento do perfil (incentiva o candidato a completar os dados). */
    static int completude(Candidato c, boolean temCurriculo) {
        int itens = 0;
        if (c.getTitulo() != null) itens++;
        if (c.getSobre() != null) itens++;
        if (c.getCidade() != null && c.getEstado() != null) itens++;
        if (c.getTelefone() != null) itens++;
        if (c.getArea() != null) itens++;
        if (c.getNivel() != null) itens++;
        if (c.getFormacao() != null) itens++;
        if (c.getHabilidades() != null) itens++;
        if (c.getLinkedin() != null || c.getGithub() != null || c.getPortfolio() != null) itens++;
        if (temCurriculo) itens++;
        return itens * 10;
    }

    private static boolean ehPdf(byte[] bytes) {
        return bytes.length > 4 && bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F';
    }

    private static String nomeSeguro(String original) {
        String nome = original == null ? "curriculo.pdf" : original.replaceAll("[^\\p{L}\\p{N} ._-]", "").trim();
        if (nome.isEmpty()) {
            nome = "curriculo.pdf";
        }
        if (!nome.toLowerCase().endsWith(".pdf")) {
            nome = nome + ".pdf";
        }
        return nome.length() > 120 ? nome.substring(nome.length() - 120) : nome;
    }
}
