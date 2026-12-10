package pe.edu.colegio.intranet.security;

/** Expresiones de autorización reutilizadas en los controladores con @PreAuthorize. */
public final class Acceso {

    private Acceso() {
    }

    public static final String ADMIN = "hasRole('ADMIN')";
    public static final String ADMIN_DIRECTOR = "hasAnyRole('ADMIN','DIRECTOR')";
    public static final String ADMIN_DOCENTE = "hasAnyRole('ADMIN','DOCENTE')";
    public static final String DOCENTE = "hasRole('DOCENTE')";
    public static final String PERSONAL = "hasAnyRole('ADMIN','DIRECTOR','DOCENTE')";
    public static final String TODOS = "hasAnyRole('ADMIN','DIRECTOR','DOCENTE','APODERADO')";
    public static final String APODERADO = "hasRole('APODERADO')";
    public static final String ADMIN_APODERADO = "hasAnyRole('ADMIN','APODERADO')";
}
