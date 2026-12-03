package br.com.degrau.vaga;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VagaRepository extends JpaRepository<Vaga, Long>, JpaSpecificationExecutor<Vaga> {

    List<Vaga> findByEmpresaIdOrderByCriadaEmDesc(Long empresaId);

    List<Vaga> findBySlugIsNull();

    Page<Vaga> findAllByOrderByCriadaEmDesc(Pageable pageable);

    long countByStatusAndExpiraEmAfter(StatusVaga status, LocalDateTime agora);

    @Query("select v.area, count(v) from Vaga v where v.status = :status and v.expiraEm > :agora group by v.area")
    List<Object[]> contarPorArea(@Param("status") StatusVaga status, @Param("agora") LocalDateTime agora);

    @Query("select v from Vaga v where v.status = :status and v.expiraEm > :agora order by v.criadaEm desc")
    List<Vaga> publicas(@Param("status") StatusVaga status, @Param("agora") LocalDateTime agora, Pageable pageable);

    @Modifying
    @Query("update Vaga v set v.visualizacoes = v.visualizacoes + 1 where v.id = :id")
    int incrementarVisualizacoes(@Param("id") Long id);

    @Modifying
    @Query("update Vaga v set v.cliques = v.cliques + 1 where v.id = :id")
    int incrementarCliques(@Param("id") Long id);

    List<Vaga> findTop8ByStatusAndCliquesGreaterThanOrderByCliquesDesc(StatusVaga status, int minimo);

    @Modifying
    @Query("update Vaga v set v.empresaNome = :nome where v.empresa.id = :empresaId")
    int atualizarNomeEmpresa(@Param("empresaId") Long empresaId, @Param("nome") String nome);

    /** Remove destaques vencidos para que a ordenação "destaques primeiro" continue correta. */
    @Modifying
    @Query("update Vaga v set v.destaqueAte = null where v.destaqueAte is not null and v.destaqueAte <= :agora")
    int limparDestaquesVencidos(@Param("agora") LocalDateTime agora);
}
