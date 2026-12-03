package br.com.degrau.candidato;

import br.com.degrau.vaga.Area;
import br.com.degrau.vaga.Nivel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class CandidatoDtos {

    private CandidatoDtos() {
    }

    public record Perfil(
            String nome,
            String email,
            String telefone,
            String cidade,
            String estado,
            String titulo,
            String sobre,
            Area area,
            Nivel nivel,
            String formacao,
            String linkedin,
            String github,
            String portfolio,
            String habilidades,
            CurriculoInfo curriculo,
            int completude) {
    }

    public record AtualizarPerfil(
            @NotBlank(message = "Informe seu nome.") @Size(max = 120, message = "Nome muito longo.") String nome,
            @Size(max = 30, message = "Telefone muito longo.") String telefone,
            @Size(max = 80, message = "Cidade muito longa.") String cidade,
            @Size(max = 2, message = "Use a sigla do estado.") String estado,
            @Size(max = 120, message = "Título muito longo.") String titulo,
            @Size(max = 3000, message = "O texto \"Sobre você\" deve ter até 3000 caracteres.") String sobre,
            Area area,
            Nivel nivel,
            @Size(max = 160, message = "Formação muito longa.") String formacao,
            @Size(max = 200, message = "Link muito longo.") String linkedin,
            @Size(max = 200, message = "Link muito longo.") String github,
            @Size(max = 200, message = "Link muito longo.") String portfolio,
            @Size(max = 600, message = "Lista de habilidades muito longa.") String habilidades) {
    }
}
