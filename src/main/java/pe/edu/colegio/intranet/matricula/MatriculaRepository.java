package pe.edu.colegio.intranet.matricula;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MatriculaRepository extends JpaRepository<Matricula, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Matricula m where m.id = :id")
    Optional<Matricula> bloquearPorId(@Param("id") Long id);

    boolean existsByAlumno_IdAndAula_AnioLectivo_IdAndEstado(Long alumnoId, Long anioLectivoId, EstadoMatricula estado);

    Optional<Matricula> findFirstByAlumno_IdAndEstadoOrderByAula_AnioLectivo_ActivoDescAula_AnioLectivo_AnioDescIdDesc(
            Long alumnoId, EstadoMatricula estado);

    long countByAula_IdAndEstado(Long aulaId, EstadoMatricula estado);

    @Query("""
            select m from Matricula m
            where (:anio is null or m.aula.anioLectivo.anio = :anio)
              and (:grado is null or m.aula.grado.nivel = :grado)
            order by m.aula.grado.nivel, m.aula.seccion, m.alumno.apellidos, m.alumno.nombres
            """)
    List<Matricula> filtrar(@Param("anio") Integer anio, @Param("grado") Integer grado);

    @Query("""
            select m from Matricula m
            join m.alumno.apoderados v
            join v.apoderado ap
            join ap.usuario u
            where u.correo = :correo
            order by m.aula.anioLectivo.anio desc, m.alumno.apellidos, m.alumno.nombres
            """)
    List<Matricula> findByApoderadoCorreo(@Param("correo") String correo);
}
