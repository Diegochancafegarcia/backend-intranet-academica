package pe.edu.colegio.intranet.alumno;

import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Clave compuesta (alumno_id, apoderado_id) de la tabla alumno_apoderado. */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class AlumnoApoderadoId implements Serializable {

    @Column(name = "alumno_id")
    private Long alumnoId;

    @Column(name = "apoderado_id")
    private Long apoderadoId;
}
