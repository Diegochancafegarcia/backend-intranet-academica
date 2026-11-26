package pe.edu.colegio.intranet.alumno;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import pe.edu.colegio.intranet.apoderado.Apoderado;

/** Entidad de unión Alumno-Apoderado con parentesco y contacto principal. */
@Entity
@Table(name = "alumno_apoderado")
@Getter
@Setter
@NoArgsConstructor
public class AlumnoApoderado {

    @EmbeddedId
    private AlumnoApoderadoId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("alumnoId")
    @JoinColumn(name = "alumno_id")
    private Alumno alumno;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("apoderadoId")
    @JoinColumn(name = "apoderado_id")
    private Apoderado apoderado;

    @Column(nullable = false, length = 40)
    private String parentesco;

    @Column(name = "contacto_principal", nullable = false)
    private boolean contactoPrincipal;
}
