package pe.edu.colegio.intranet.docente;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import pe.edu.colegio.intranet.usuario.Usuario;

@Entity
@Table(name = "docentes")
@Getter
@Setter
@NoArgsConstructor
public class Docente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Cada docente tiene exactamente una cuenta de usuario (uno a uno). */
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, unique = true)
    private Usuario usuario;

    @Column(name = "codigo_docente", nullable = false, unique = true, length = 20)
    private String codigoDocente;

    @Column(length = 100)
    private String especialidad;

    @Column(length = 25)
    private String telefono;
}
