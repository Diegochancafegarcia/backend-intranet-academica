package pe.edu.colegio.intranet.academico;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CursoRepository extends JpaRepository<Curso, Long> {

    boolean existsByCodigo(String codigo);

    List<Curso> findAllByOrderByNombreAsc();
}
