package pe.edu.colegio.intranet.academico;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface BloqueHorarioRepository extends JpaRepository<BloqueHorario, Long> {
    List<BloqueHorario> findByAsignacion_Aula_IdOrderByDiaAscInicioAsc(Long aulaId);

    List<BloqueHorario> findByAsignacion_Docente_IdOrderByDiaAscInicioAsc(Long docenteId);

    Optional<BloqueHorario> findByIdAndAsignacion_Aula_Id(Long id, Long aulaId);

    @Query("""
            select b from BloqueHorario b
            where (:id is null or b.id <> :id or b.asignacion.aula.id <> :aulaId)
              and b.dia = :dia
              and (b.asignacion.aula.id = :aulaId
                   or (b.asignacion.docente.id = :docenteId
                       and b.asignacion.aula.anioLectivo.id = :anioId))
            order by b.inicio
            """)
    List<BloqueHorario> buscarOcupados(Long id, int dia, Long aulaId, Long docenteId, Long anioId);
}
