package pe.edu.colegio.intranet.academico;

import java.util.List;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AulaRepository extends JpaRepository<Aula, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Aula e where e.id = :id")
    java.util.Optional<Aula> bloquearPorId(@Param("id") Long id);

    boolean existsByGrado_IdAndAnioLectivo_IdAndSeccion(Long gradoId, Long anioLectivoId, String seccion);

    @Query("""
            select a from Aula a
            where (:anio is null or a.anioLectivo.anio = :anio)
              and (:grado is null or a.grado.nivel = :grado)
            order by a.anioLectivo.anio desc, a.grado.nivel, a.seccion
            """)
    List<Aula> filtrar(@Param("anio") Integer anio, @Param("grado") Integer grado);
}
