package br.com.degrau.conta;

import br.com.degrau.seguranca.UsuarioAutenticado;
import br.com.degrau.usuario.UsuarioResposta;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/conta")
public class ContaController {

    public record AlterarSenha(
            @NotBlank(message = "Informe a senha atual.") String senhaAtual,
            @NotBlank(message = "Crie a nova senha.")
            @Size(min = 8, max = 72, message = "A senha precisa ter entre 8 e 72 caracteres.") String novaSenha) {
    }

    public record Excluir(@NotBlank(message = "Confirme com sua senha.") String senha) {
    }

    private final ContaService service;

    public ContaController(ContaService service) {
        this.service = service;
    }

    @GetMapping
    public UsuarioResposta dados(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.dados(usuario.id());
    }

    @PutMapping("/senha")
    public ResponseEntity<Void> alterarSenha(@AuthenticationPrincipal UsuarioAutenticado usuario,
            @Valid @RequestBody AlterarSenha req) {
        service.alterarSenha(usuario.id(), req.senhaAtual(), req.novaSenha());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/exportar")
    public ResponseEntity<Map<String, Object>> exportar(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"meus-dados-degrau.json\"")
                .body(service.exportar(usuario.id()));
    }

    @PostMapping("/excluir")
    public ResponseEntity<Void> excluir(@AuthenticationPrincipal UsuarioAutenticado usuario,
            @Valid @RequestBody Excluir req) {
        service.excluir(usuario.id(), req.senha());
        return ResponseEntity.noContent().build();
    }
}
