package br.com.degrau.candidato;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CurriculoRepository extends JpaRepository<Curriculo, Long> {

    Optional<Curriculo> findByCandidatoId(Long candidatoId);

    /** Dados do arquivo sem carregar o PDF inteiro na memória. */
    @Query("select new br.com.degrau.candidato.CurriculoInfo(c.nomeArquivo, c.tamanho, c.enviadoEm) "
            + "from Curriculo c where c.candidato.id = :candidatoId")
    Optional<CurriculoInfo> buscarInfo(@Param("candidatoId") Long candidatoId);

    boolean existsByCandidatoId(Long candidatoId);
}
