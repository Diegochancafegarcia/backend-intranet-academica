package pe.edu.colegio.intranet.shared.exception;

import org.springframework.http.HttpStatus;

/** Error de regla de negocio (duplicados, capacidad del aula, datos inconsistentes, etc.). */
public class BusinessException extends RuntimeException {

    private final HttpStatus status;

    public BusinessException(String message) {
        this(message, HttpStatus.BAD_REQUEST);
    }

    public BusinessException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
