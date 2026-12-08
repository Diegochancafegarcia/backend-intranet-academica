package pe.edu.colegio.intranet.asistencia;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AsistenciaRepository extends JpaRepository<Asistencia, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Asistencia> findByMatricula_IdAndFechaAndBloqueHorarioId(Long matriculaId, LocalDate fecha, long bloqueHorarioId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Asistencia a where a.id = :id")
    Optional<Asistencia> buscarParaActualizar(@Param("id") Long id);

    List<Asistencia> findByMatricula_IdOrderByFechaDescInicioClaseAsc(Long matriculaId);

    @Query("""
            select a from Asistencia a
            where a.matricula.alumno.id = :alumnoId
            order by a.fecha desc, a.inicioClase asc
            """)
    List<Asistencia> buscarPorAlumno(@Param("alumnoId") Long alumnoId);

    @Query("""
            select a from Asistencia a
            where a.fecha = :fecha and a.matricula.aula.id = :aulaId and a.bloqueHorarioId = :bloqueHorarioId
            order by a.matricula.alumno.apellidos, a.matricula.alumno.nombres
            """)
    List<Asistencia> buscarPorFechaYAula(@Param("fecha") LocalDate fecha, @Param("aulaId") Long aulaId,
                                          @Param("bloqueHorarioId") long bloqueHorarioId);
}
