package pe.edu.colegio.intranet.academico;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface BloqueHorarioRepository extends JpaRepository<BloqueHorario, Long> {
    List<BloqueHorario> findByAsignacion_Aula_IdOrderByDiaAscInicioAsc(Long aulaId);

    Optional<BloqueHorario> findByIdAndAsignacion_Aula_Id(Long id, Long aulaId);

    @Query("""
            select count(b) from BloqueHorario b
            where (:id is null or b.id <> :id)
              and b.dia = :dia and b.inicio < :fin and b.fin > :inicio
              and (b.asignacion.aula.id = :aulaId
                   or (b.asignacion.docente.id = :docenteId
                       and b.asignacion.aula.anioLectivo.id = :anioId))
            """)
    long contarCruces(Long id, int dia, LocalTime inicio, LocalTime fin,
                      Long aulaId, Long docenteId, Long anioId);
}
