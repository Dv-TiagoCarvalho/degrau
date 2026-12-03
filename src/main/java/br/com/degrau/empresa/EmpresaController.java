package br.com.degrau.empresa;

import br.com.degrau.seguranca.UsuarioAutenticado;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/empresa/perfil")
public class EmpresaController {

    private final EmpresaService service;

    public EmpresaController(EmpresaService service) {
        this.service = service;
    }

    @GetMapping
    public EmpresaDtos.Perfil perfil(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.perfil(usuario.id());
    }

    @PutMapping
    public EmpresaDtos.Perfil atualizar(@AuthenticationPrincipal UsuarioAutenticado usuario,
            @Valid @RequestBody EmpresaDtos.AtualizarPerfil req) {
        return service.atualizar(usuario.id(), req);
    }
}
