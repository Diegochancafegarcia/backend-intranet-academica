package pe.edu.colegio.intranet.academico;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface GradoRepository extends JpaRepository<Grado, Long> {

    List<Grado> findAllByOrderByNivelAsc();
}
