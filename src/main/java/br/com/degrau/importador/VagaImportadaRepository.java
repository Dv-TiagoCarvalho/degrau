package br.com.degrau.importador;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VagaImportadaRepository extends JpaRepository<VagaImportada, Long> {

    Optional<VagaImportada> findByFonteIdAndExternoId(Long fonteId, String externoId);

    List<VagaImportada> findByFonteId(Long fonteId);

    @Query("select v from VagaImportada v join fetch v.fonte where v.status = :status order by v.criadaEm desc")
    List<VagaImportada> comStatus(@Param("status") StatusImportacao status);

    long countByStatus(StatusImportacao status);

    long countByFonteIdAndStatus(Long fonteId, StatusImportacao status);
}
