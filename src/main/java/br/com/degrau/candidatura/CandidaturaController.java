package br.com.degrau.candidatura;

import br.com.degrau.candidato.Downloads;
import br.com.degrau.seguranca.UsuarioAutenticado;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CandidaturaController {

    private final CandidaturaService service;

    public CandidaturaController(CandidaturaService service) {
        this.service = service;
    }

    // Candidato

    @PostMapping("/api/candidato/candidaturas")
    @ResponseStatus(HttpStatus.CREATED)
    public CandidaturaDtos.DoCandidato candidatar(@AuthenticationPrincipal UsuarioAutenticado usuario,
            @Valid @RequestBody CandidaturaDtos.Nova req) {
        return service.candidatar(usuario.id(), req);
    }

    @GetMapping("/api/candidato/candidaturas")
    public List<CandidaturaDtos.DoCandidato> minhas(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.minhas(usuario.id());
    }

    @DeleteMapping("/api/candidato/candidaturas/{id}")
    public ResponseEntity<Void> desistir(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id) {
        service.desistir(usuario.id(), id);
        return ResponseEntity.noContent().build();
    }

    // Empresa

    @GetMapping("/api/empresa/vagas/{vagaId}/candidaturas")
    public List<CandidaturaDtos.ParaEmpresa> daVaga(@AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable Long vagaId) {
        return service.daVaga(usuario.id(), vagaId);
    }

    @PatchMapping("/api/empresa/candidaturas/{id}/status")
    public CandidaturaDtos.ParaEmpresa alterarStatus(@AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable Long id, @Valid @RequestBody CandidaturaDtos.AlterarStatus req) {
        return service.alterarStatus(usuario.id(), id, req.status());
    }

    @GetMapping("/api/empresa/candidaturas/{id}/curriculo")
    public ResponseEntity<byte[]> curriculo(@AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable Long id) {
        return Downloads.pdf(service.curriculo(usuario.id(), id));
    }
}
