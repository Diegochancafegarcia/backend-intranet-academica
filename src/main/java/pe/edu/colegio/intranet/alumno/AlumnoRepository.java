package pe.edu.colegio.intranet.alumno;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AlumnoRepository extends JpaRepository<Alumno, Long> {

    boolean existsByCodigoAlumno(String codigoAlumno);
}
