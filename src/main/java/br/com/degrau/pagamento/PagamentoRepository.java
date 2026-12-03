package br.com.degrau.pagamento;

import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PagamentoRepository extends JpaRepository<Pagamento, Long> {

    List<Pagamento> findByEmpresaIdOrderByCriadoEmDesc(Long empresaId);

    List<Pagamento> findTop100ByOrderByCriadoEmDesc();

    long countByStatusAndCriadoEmGreaterThanEqual(StatusPagamento status, java.time.LocalDateTime desde);

    /** Trava a linha para que duas notificações simultâneas não dupliquem o destaque. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pagamento p where p.id = :id")
    Optional<Pagamento> travar(@Param("id") Long id);

    /** Soma dos valores; retorna null se não houver pagamentos. */
    @Query("select sum(p.valor) from Pagamento p where p.status = :status")
    BigDecimal somarPorStatus(@Param("status") StatusPagamento status);
}
