package pe.edu.colegio.intranet.asistencia;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AsistenciaRepository extends JpaRepository<Asistencia, Long> {

    boolean existsByMatricula_IdAndFecha(Long matriculaId, LocalDate fecha);

    java.util.Optional<Asistencia> findByMatricula_IdAndFecha(Long matriculaId, LocalDate fecha);

    List<Asistencia> findByMatricula_IdOrderByFechaDesc(Long matriculaId);

    @Query("""
            select a from Asistencia a
            where a.matricula.alumno.id = :alumnoId
            order by a.fecha desc
            """)
    List<Asistencia> buscarPorAlumno(@Param("alumnoId") Long alumnoId);

    @Query("""
            select a from Asistencia a
            where a.fecha = :fecha and a.matricula.aula.id = :aulaId
            order by a.matricula.alumno.apellidos, a.matricula.alumno.nombres
            """)
    List<Asistencia> buscarPorFechaYAula(@Param("fecha") LocalDate fecha, @Param("aulaId") Long aulaId);
}
