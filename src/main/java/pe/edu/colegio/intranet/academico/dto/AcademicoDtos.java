package pe.edu.colegio.intranet.academico.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class AcademicoDtos {

    private AcademicoDtos() {
    }

    // ---- Año lectivo ----
    public record AnioLectivoRequest(
            @NotNull @Min(2000) Integer anio,
            @NotNull LocalDate fechaInicio,
            @NotNull LocalDate fechaFin,
            boolean activo) {
    }

    public record AnioLectivoResponse(Long id, Integer anio, LocalDate fechaInicio, LocalDate fechaFin, boolean activo) {
    }

    // ---- Grado ----
    public record GradoResponse(Long id, String nombre, Integer nivel) {
    }

    // ---- Aula ----
    public record AulaRequest(
            @NotNull Long gradoId,
            @NotNull Long anioLectivoId,
            @NotBlank @Size(max = 5) String seccion,
            @NotNull @Min(1) Integer capacidad) {
    }

    public record AulaResponse(
            Long id,
            Long gradoId,
            String grado,
            Integer nivel,
            Long anioLectivoId,
            Integer anio,
            String seccion,
            Integer capacidad) {
    }

    // ---- Curso ----
    public record CursoRequest(
            @NotBlank @Size(max = 20) String codigo,
            @NotBlank @Size(max = 100) String nombre) {
    }

    public record CursoResponse(Long id, String codigo, String nombre) {
    }

    // ---- Asignación docente ----
    public record AsignacionRequest(
            @NotNull Long docenteId,
            @NotNull Long cursoId,
            @NotNull Long aulaId) {
    }

    public record AsignacionResponse(
            Long id,
            Long docenteId,
            String docente,
            Long cursoId,
            String curso,
            Long aulaId,
            String aula) {
    }
}
