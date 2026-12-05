package pe.edu.colegio.intranet.asistencia;

import java.time.LocalDate;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import pe.edu.colegio.intranet.matricula.Matricula;

/** Estado del alumno (matrícula) en una fecha determinada. */
@Entity
@Table(name = "asistencias")
@Getter
@Setter
@NoArgsConstructor
public class Asistencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "matricula_id", nullable = false)
    private Matricula matricula;

    @Column(nullable = false)
    private LocalDate fecha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private EstadoAsistencia estado;

    @Column(length = 200)
    private String observacion;

    @Column(name = "motivo_justificacion", length = 500)
    private String motivoJustificacion;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_justificacion", length = 15)
    private EstadoJustificacion estadoJustificacion;
}
