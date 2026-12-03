package br.com.degrau.candidato;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CandidatoRepository extends JpaRepository<Candidato, Long> {

    Optional<Candidato> findByUsuarioId(Long usuarioId);
}
