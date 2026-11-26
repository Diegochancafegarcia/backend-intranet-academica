package pe.edu.colegio.intranet.calificacion;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CalificacionRepository extends JpaRepository<Calificacion, Long> {

    boolean existsByMatricula_IdAndCurso_IdAndPeriodo(Long matriculaId, Long cursoId, Integer periodo);

    @Query("""
            select c from Calificacion c
            where c.matricula.alumno.id = :alumnoId
            order by c.periodo, c.curso.nombre
            """)
    List<Calificacion> buscarPorAlumno(@Param("alumnoId") Long alumnoId);
}
