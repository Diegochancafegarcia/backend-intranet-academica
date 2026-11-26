package pe.edu.colegio.intranet.apoderado;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ApoderadoRepository extends JpaRepository<Apoderado, Long> {

    boolean existsByDocumento(String documento);

    boolean existsByUsuario_Id(Long usuarioId);
}
