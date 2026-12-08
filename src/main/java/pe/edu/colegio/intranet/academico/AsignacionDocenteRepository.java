package pe.edu.colegio.intranet.academico;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AsignacionDocenteRepository extends JpaRepository<AsignacionDocente, Long> {

    boolean existsByCurso_IdAndAula_Id(Long cursoId, Long aulaId);

    boolean existsByDocente_IdAndCurso_IdAndAula_Id(Long docenteId, Long cursoId, Long aulaId);

    boolean existsByDocente_IdAndAula_Id(Long docenteId, Long aulaId);

    List<AsignacionDocente> findByAula_Id(Long aulaId);
}
