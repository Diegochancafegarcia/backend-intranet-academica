-- Consultas para evidenciar tablas, registros y relaciones (MySQL Workbench)
USE intranet_academica;

-- 1. Cuentas y roles (no se ve la contraseña, solo el hash BCrypt)
SELECT u.id, u.nombres, u.apellidos, u.correo, r.codigo AS rol, LEFT(u.password_hash, 12) AS hash_bcrypt
FROM usuarios u
JOIN usuario_roles ur ON ur.usuario_id = u.id
JOIN roles r ON r.id = ur.rol_id;

-- 2. Alumnos y sus apoderados (relación muchos a muchos)
SELECT a.codigo_alumno, CONCAT(a.nombres, ' ', a.apellidos) AS alumno,
       CONCAT(u.nombres, ' ', u.apellidos) AS apoderado, aa.parentesco, aa.contacto_principal
FROM alumno_apoderado aa
JOIN alumnos a ON a.id = aa.alumno_id
JOIN apoderados ap ON ap.id = aa.apoderado_id
JOIN usuarios u ON u.id = ap.usuario_id;

-- 3. Matrículas por grado, sección y año lectivo
SELECT a.codigo_alumno, a.nombres, a.apellidos, g.nombre AS grado, au.seccion, al.anio, m.estado
FROM matriculas m
JOIN alumnos a ON a.id = m.alumno_id
JOIN aulas au ON au.id = m.aula_id
JOIN grados g ON g.id = au.grado_id
JOIN anios_lectivos al ON al.id = au.anio_lectivo_id
ORDER BY g.nivel, au.seccion, a.apellidos;

-- 4. Qué docente dicta qué curso en cada aula
SELECT g.nombre AS grado, au.seccion, c.nombre AS curso, CONCAT(u.nombres, ' ', u.apellidos) AS docente
FROM asignaciones_docentes ad
JOIN aulas au ON au.id = ad.aula_id
JOIN grados g ON g.id = au.grado_id
JOIN cursos c ON c.id = ad.curso_id
JOIN docentes d ON d.id = ad.docente_id
JOIN usuarios u ON u.id = d.usuario_id
ORDER BY g.nivel, au.seccion, c.nombre;

-- 5. Notas por alumno, curso y periodo
SELECT a.codigo_alumno, c.nombre AS curso, ca.periodo, ca.nota
FROM calificaciones ca
JOIN matriculas m ON m.id = ca.matricula_id
JOIN alumnos a ON a.id = m.alumno_id
JOIN cursos c ON c.id = ca.curso_id
ORDER BY a.codigo_alumno, ca.periodo, c.nombre;

-- 6. Promedio por alumno
SELECT a.codigo_alumno, CONCAT(a.nombres, ' ', a.apellidos) AS alumno, ROUND(AVG(ca.nota), 2) AS promedio
FROM calificaciones ca
JOIN matriculas m ON m.id = ca.matricula_id
JOIN alumnos a ON a.id = m.alumno_id
GROUP BY a.id, a.codigo_alumno, a.nombres, a.apellidos
ORDER BY promedio DESC;

-- 7. Asistencia de un aula en una fecha (equivale a GET /api/v1/asistencias?fecha=2026-04-06&aulaId=1)
SELECT a.codigo_alumno, a.apellidos, a.nombres, s.estado, s.observacion
FROM asistencias s
JOIN matriculas m ON m.id = s.matricula_id
JOIN alumnos a ON a.id = m.alumno_id
WHERE s.fecha = '2026-04-06' AND m.aula_id = 1;

-- 8. Conteo de registros por tabla
SELECT 'usuarios' AS tabla, COUNT(*) AS registros FROM usuarios
UNION ALL SELECT 'alumnos', COUNT(*) FROM alumnos
UNION ALL SELECT 'docentes', COUNT(*) FROM docentes
UNION ALL SELECT 'apoderados', COUNT(*) FROM apoderados
UNION ALL SELECT 'matriculas', COUNT(*) FROM matriculas
UNION ALL SELECT 'calificaciones', COUNT(*) FROM calificaciones
UNION ALL SELECT 'asistencias', COUNT(*) FROM asistencias;
