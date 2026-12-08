package pe.edu.colegio.intranet.docente;

import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DocenteRepository extends JpaRepository<Docente, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Docente e where e.id = :id")
    Optional<Docente> bloquearPorId(@Param("id") Long id);

    boolean existsByCodigoDocente(String codigoDocente);

    boolean existsByUsuario_Id(Long usuarioId);

    Optional<Docente> findByUsuario_Correo(String correo);
}
