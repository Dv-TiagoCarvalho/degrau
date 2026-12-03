package br.com.degrau.usuario;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    long countByPapel(Papel papel);

    long countByCriadoEmGreaterThanEqual(java.time.LocalDateTime desde);
}
