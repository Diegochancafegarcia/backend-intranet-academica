package pe.edu.colegio.intranet.shared.response;

import java.time.LocalDateTime;
import java.util.List;

/** Formato único de error que devuelve toda la API. */
public record ApiError(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        List<String> details) {

    public static ApiError of(int status, String error, String message, String path, List<String> details) {
        return new ApiError(LocalDateTime.now(), status, error, message, path, details);
    }
}
