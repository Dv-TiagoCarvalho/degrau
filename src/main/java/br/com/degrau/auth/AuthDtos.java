package br.com.degrau.auth;

import br.com.degrau.usuario.UsuarioResposta;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record CadastroCandidato(
            @NotBlank(message = "Informe seu nome.") @Size(max = 120, message = "Nome muito longo.") String nome,
            @NotBlank(message = "Informe seu e-mail.") @Email(message = "E-mail inválido.")
            @Size(max = 160, message = "E-mail muito longo.") String email,
            @NotBlank(message = "Crie uma senha.")
            @Size(min = 8, max = 72, message = "A senha precisa ter entre 8 e 72 caracteres.") String senha,
            boolean aceitouTermos) {
    }

    public record CadastroEmpresa(
            @NotBlank(message = "Informe o nome da empresa.") @Size(max = 120, message = "Nome muito longo.")
            String empresa,
            @NotBlank(message = "Informe o nome do responsável.") @Size(max = 120, message = "Nome muito longo.")
            String nome,
            @NotBlank(message = "Informe o e-mail.") @Email(message = "E-mail inválido.")
            @Size(max = 160, message = "E-mail muito longo.") String email,
            @NotBlank(message = "Crie uma senha.")
            @Size(min = 8, max = 72, message = "A senha precisa ter entre 8 e 72 caracteres.") String senha,
            boolean aceitouTermos) {
    }

    public record Login(
            @NotBlank(message = "Informe seu e-mail.") String email,
            @NotBlank(message = "Informe sua senha.") String senha) {
    }

    public record EsqueciSenha(@NotBlank(message = "Informe seu e-mail.") String email) {
    }

    public record RedefinirSenha(
            @NotBlank(message = "Link inválido.") String token,
            @NotBlank(message = "Crie uma senha.")
            @Size(min = 8, max = 72, message = "A senha precisa ter entre 8 e 72 caracteres.") String senha) {
    }

    public record Sessao(String token, UsuarioResposta usuario) {
    }
}
