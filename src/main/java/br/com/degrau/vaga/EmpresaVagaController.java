package br.com.degrau.vaga;

import br.com.degrau.seguranca.UsuarioAutenticado;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Gestão das vagas da empresa logada. */
@RestController
@RequestMapping("/api/empresa/vagas")
public class EmpresaVagaController {

    private final VagaService service;

    public EmpresaVagaController(VagaService service) {
        this.service = service;
    }

    @GetMapping
    public List<VagaDtos.Gestao> listar(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.daEmpresa(usuario.id());
    }

    @GetMapping("/{id}")
    public VagaDtos.Edicao buscar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id) {
        return service.paraEdicao(usuario.id(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VagaDtos.Gestao criar(@AuthenticationPrincipal UsuarioAutenticado usuario,
            @Valid @RequestBody VagaDtos.Salvar req) {
        return service.criar(usuario.id(), req);
    }

    @PutMapping("/{id}")
    public VagaDtos.Gestao atualizar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id,
            @Valid @RequestBody VagaDtos.Salvar req) {
        return service.atualizar(usuario.id(), id, req);
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<Void> status(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id,
            @Valid @RequestBody VagaDtos.AlterarStatus req) {
        service.alterarStatus(usuario.id(), id, req.status());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/renovar")
    public ResponseEntity<Void> renovar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id) {
        service.renovar(usuario.id(), id);
        return ResponseEntity.noContent().build();
    }
}
