package br.com.degrau.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/cadastro/candidato")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthDtos.Sessao cadastrarCandidato(@Valid @RequestBody AuthDtos.CadastroCandidato req,
            HttpServletRequest http) {
        return service.cadastrarCandidato(req, http.getRemoteAddr());
    }

    @PostMapping("/cadastro/empresa")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthDtos.Sessao cadastrarEmpresa(@Valid @RequestBody AuthDtos.CadastroEmpresa req,
            HttpServletRequest http) {
        return service.cadastrarEmpresa(req, http.getRemoteAddr());
    }

    @PostMapping("/login")
    public AuthDtos.Sessao login(@Valid @RequestBody AuthDtos.Login req, HttpServletRequest http) {
        return service.login(req, http.getRemoteAddr());
    }

    @PostMapping("/esqueci-senha")
    public Map<String, String> esqueciSenha(@Valid @RequestBody AuthDtos.EsqueciSenha req, HttpServletRequest http) {
        service.esqueciSenha(req, http.getRemoteAddr());
        return Map.of("mensagem", "Se o e-mail estiver cadastrado, você receberá um link para criar uma nova senha.");
    }

    @PostMapping("/redefinir-senha")
    public Map<String, String> redefinirSenha(@Valid @RequestBody AuthDtos.RedefinirSenha req) {
        service.redefinirSenha(req);
        return Map.of("mensagem", "Senha alterada. Você já pode entrar com a nova senha.");
    }
}
