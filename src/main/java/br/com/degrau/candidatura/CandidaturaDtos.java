package br.com.degrau.candidatura;

import br.com.degrau.candidato.Candidato;
import br.com.degrau.common.Textos;
import br.com.degrau.vaga.Vaga;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

public final class CandidaturaDtos {

    private CandidaturaDtos() {
    }

    public record Nova(
            @NotNull(message = "Informe a vaga.") Long vagaId,
            @Size(max = 2000, message = "A mensagem deve ter até 2000 caracteres.") String mensagem) {
    }

    public record AlterarStatus(@NotNull(message = "Informe a etapa.") StatusCandidatura status) {
    }

    /** Como o candidato vê a própria candidatura. */
    public record DoCandidato(
            Long id,
            Long vagaId,
            String vagaUrl,
            String vagaTitulo,
            String empresaNome,
            StatusCandidatura status,
            boolean vagaDisponivel,
            LocalDateTime criadaEm,
            LocalDateTime atualizadaEm) {

        public static DoCandidato de(Candidatura c, LocalDateTime agora) {
            Vaga v = c.getVaga();
            return new DoCandidato(c.getId(), v.getId(), v.getCaminho(), v.getTitulo(), v.getEmpresaNome(), c.getStatus(),
                    v.isPublica(agora), c.getCriadaEm(), c.getAtualizadaEm());
        }
    }

    /** Dados do candidato que a empresa vê ao analisar a candidatura. */
    public record CandidatoResumo(
            String nome,
            String email,
            String telefone,
            String cidade,
            String estado,
            String titulo,
            String sobre,
            String formacao,
            String linkedin,
            String github,
            String portfolio,
            List<String> habilidades,
            boolean temCurriculo) {

        public static CandidatoResumo de(Candidato c, boolean temCurriculo) {
            return new CandidatoResumo(c.getUsuario().getNome(), c.getUsuario().getEmail(), c.getTelefone(),
                    c.getCidade(), c.getEstado(), c.getTitulo(), c.getSobre(), c.getFormacao(), c.getLinkedin(),
                    c.getGithub(), c.getPortfolio(), Textos.listaTags(c.getHabilidades()), temCurriculo);
        }
    }

    public record ParaEmpresa(
            Long id,
            Long vagaId,
            StatusCandidatura status,
            String mensagem,
            LocalDateTime criadaEm,
            CandidatoResumo candidato) {
    }
}
