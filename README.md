# Backend – Intranet de Gestión Académica (nivel primario)

Proyecto del curso **Desarrollo Web Integrado**. API REST con **Java 17, Spring Boot 3, Spring Data JPA, Spring Security + JWT y MySQL 8**.
Aún no tiene frontend: la API se prueba con **Swagger UI** o Postman.

## Requisitos
- JDK 17 o superior
- Maven 3.9+ (o usar el Maven integrado del IDE)
- MySQL 8.0.16+ y MySQL Workbench
- IDE con soporte de **Lombok** (IntelliJ lo trae; en Eclipse/VS Code instalar el plugin de Lombok)

## Cómo ejecutarlo
1. En MySQL Workbench ejecutar `sql/intranet_academica.sql` 
2. Revisar `src/main/resources/application.properties` o definir las variables de entorno `DB_USERNAME` y `DB_PASSWORD` 
3. Desde la carpeta del proyecto:
   ```bash
   mvn spring-boot:run
   ```
4. Abrir Swagger UI: <http://localhost:8080/swagger-ui.html>

## Cuentas de demostración (contraseña de todas: `Colegio2026*`)
| Rol | Correo |
|---|---|
| ADMIN | admin@santarosa.edu.pe |
| DIRECTOR | director@santarosa.edu.pe |
| DOCENTE (Matemática y Ciencia y Tecnología) | lucia.torres@santarosa.edu.pe |
| DOCENTE (Comunicación y Personal Social) | carlos.rojas@santarosa.edu.pe |
| DOCENTE (Arte y Educación Física) | marta.vega@santarosa.edu.pe |
| APODERADO (alumnos 1 y 4) | rosa.quispe@correo.com |
| APODERADO (alumnos 2 y 5) | juan.salazar@correo.com |
| APODERADO (alumnos 3 y 6) | ana.huaman@correo.com |

## Probar el JWT
1. `POST /api/v1/auth/login` con `{"correo":"admin@santarosa.edu.pe","password":"Colegio2026*"}` → devuelve el `token`.
2. En Swagger pulsar **Authorize** y pegar el token (sin escribir `Bearer`). En Postman: cabecera `Authorization: Bearer <token>`.
3. `GET /api/v1/alumnos` → 200. Sin token → 401. Con un token de DOCENTE en `POST /api/v1/alumnos` → 403.

## Estructura
```
src/main/java/pe/edu/colegio/intranet/
├── config/        CorsConfig, OpenApiConfig
├── security/      SecurityConfig, JwtService, JwtAuthenticationFilter, CustomUserDetailsService, AuthEntryPointJwt, Acceso
├── auth/          AuthController, AuthService, dto
├── usuario/       Usuario, Rol, repositorios, servicio, controlador, dto
├── alumno/        Alumno, AlumnoApoderado(+Id), repositorios, servicio, controlador, dto
├── docente/       Docente, repositorio, servicio, controlador, dto
├── apoderado/     Apoderado, repositorio, servicio, controlador, dto
├── academico/     AnioLectivo, Grado, Aula, Curso, AsignacionDocente, repositorios, servicio, controlador, dto
├── matricula/     Matricula, repositorio, servicio, controlador, dto
├── calificacion/  Calificacion, repositorio, servicio, controlador, dto
├── asistencia/    Asistencia, repositorio, servicio, controlador, dto
└── shared/        exception/ (manejo global de errores), response/ (ApiError)
```
Convención: **Controller** recibe la petición HTTP, **Service** aplica reglas de negocio, **Repository** (JPA) accede a datos, **Entity** representa una tabla y **DTO** define lo que entra y sale de la API.

## Notas
- `spring.jpa.hibernate.ddl-auto=none`: el esquema lo crea el script SQL. Se puede cambiar a `validate` para que Hibernate compruebe que las entidades coinciden con las tablas.
- El secreto del JWT tiene un valor por defecto solo para desarrollo; en un entorno real se define con la variable `JWT_SECRET`.
- Las contraseñas se guardan con BCrypt; el token JWT no contiene contraseñas.
