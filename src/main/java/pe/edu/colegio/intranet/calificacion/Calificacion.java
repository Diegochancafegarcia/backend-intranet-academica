package pe.edu.colegio.intranet.calificacion;

import java.math.BigDecimal;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import pe.edu.colegio.intranet.academico.Curso;
import pe.edu.colegio.intranet.docente.Docente;
import pe.edu.colegio.intranet.matricula.Matricula;

/** Nota (escala vigesimal 0-20) de una matrícula en un curso y un periodo (bimestre 1 a 4). */
@Entity
@Table(name = "calificaciones")
@Getter
@Setter
@NoArgsConstructor
public class Calificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "matricula_id", nullable = false)
    private Matricula matricula;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "curso_id", nullable = false)
    private Curso curso;

    /** Docente que registró la nota. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "docente_id", nullable = false)
    private Docente docente;

    @Column(nullable = false)
    private Integer periodo;

    @Column(nullable = false, precision = 4, scale = 2)
    private BigDecimal nota;

    @Column(length = 200)
    private String observacion;
}
