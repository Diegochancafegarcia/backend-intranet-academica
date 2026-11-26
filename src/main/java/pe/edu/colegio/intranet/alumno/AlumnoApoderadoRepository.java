package pe.edu.colegio.intranet.alumno;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AlumnoApoderadoRepository extends JpaRepository<AlumnoApoderado, AlumnoApoderadoId> {

    boolean existsByAlumno_IdAndApoderado_Usuario_Correo(Long alumnoId, String correo);

    List<AlumnoApoderado> findByApoderado_Usuario_Correo(String correo);
}
