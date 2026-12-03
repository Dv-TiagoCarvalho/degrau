package br.com.degrau.candidatura;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CandidaturaRepository extends JpaRepository<Candidatura, Long> {

    boolean existsByVagaIdAndCandidatoId(Long vagaId, Long candidatoId);

    long countByCriadaEmGreaterThanEqual(java.time.LocalDateTime desde);

    List<Candidatura> findByCandidatoIdOrderByCriadaEmDesc(Long candidatoId);

    List<Candidatura> findByVagaIdOrderByCriadaEmDesc(Long vagaId);

    /** Linhas [vagaId, status, quantidade] das vagas de uma empresa. */
    @Query("select c.vaga.id, c.status, count(c) from Candidatura c where c.vaga.empresa.id = :empresaId "
            + "group by c.vaga.id, c.status")
    List<Object[]> contarPorVagaEStatus(@Param("empresaId") Long empresaId);
}
