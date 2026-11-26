package pe.edu.colegio.intranet.academico;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AnioLectivoRepository extends JpaRepository<AnioLectivo, Long> {

    boolean existsByAnio(Integer anio);

    List<AnioLectivo> findAllByOrderByAnioDesc();
}
