package br.com.degrau.usuario;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TokenSenhaRepository extends JpaRepository<TokenSenha, Long> {

    Optional<TokenSenha> findByTokenHash(String tokenHash);
}
