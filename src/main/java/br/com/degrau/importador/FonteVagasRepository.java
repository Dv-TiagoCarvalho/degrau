package br.com.degrau.importador;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FonteVagasRepository extends JpaRepository<FonteVagas, Long> {

    List<FonteVagas> findAllByOrderByEmpresaNomeAsc();

    List<FonteVagas> findByAtivaTrue();

    Optional<FonteVagas> findByTipoAndIdentificador(TipoFonte tipo, String identificador);
}
