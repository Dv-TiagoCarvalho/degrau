package br.com.degrau.candidato;

import br.com.degrau.seguranca.UsuarioAutenticado;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/candidato")
public class CandidatoController {

    private final CandidatoService service;

    public CandidatoController(CandidatoService service) {
        this.service = service;
    }

    @GetMapping("/perfil")
    public CandidatoDtos.Perfil perfil(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.perfil(usuario.id());
    }

    @PutMapping("/perfil")
    public CandidatoDtos.Perfil atualizar(@AuthenticationPrincipal UsuarioAutenticado usuario,
            @Valid @RequestBody CandidatoDtos.AtualizarPerfil req) {
        return service.atualizar(usuario.id(), req);
    }

    @PostMapping("/curriculo")
    public CurriculoInfo enviarCurriculo(@AuthenticationPrincipal UsuarioAutenticado usuario,
            @RequestParam("arquivo") MultipartFile arquivo) {
        return service.enviarCurriculo(usuario.id(), arquivo);
    }

    @GetMapping("/curriculo")
    public ResponseEntity<byte[]> baixarCurriculo(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return Downloads.pdf(service.baixarCurriculo(usuario.id()));
    }

    @DeleteMapping("/curriculo")
    public ResponseEntity<Void> removerCurriculo(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        service.removerCurriculo(usuario.id());
        return ResponseEntity.noContent().build();
    }
}
