package pe.edu.colegio.intranet.pago;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    List<Pago> findByMatricula_IdOrderByTipoAscPeriodoAsc(Long matriculaId);

    boolean existsByMatricula_Id(Long matriculaId);

    Optional<Pago> findByMatricula_IdAndTipoAndPeriodo(Long matriculaId, TipoPago tipo, Integer periodo);

    long countByMatricula_IdAndTipoAndEstado(Long matriculaId, TipoPago tipo, EstadoPago estado);
}
