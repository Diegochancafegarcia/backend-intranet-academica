package pe.edu.colegio.intranet.docente;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DocenteRepository extends JpaRepository<Docente, Long> {

    boolean existsByCodigoDocente(String codigoDocente);

    boolean existsByUsuario_Id(Long usuarioId);

    Optional<Docente> findByUsuario_Correo(String correo);
}
