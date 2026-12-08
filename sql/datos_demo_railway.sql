SET @hash = '$2b$10$WzLHJPzVlltOJgf6R2Gct.cbuhJUg.F4NHGC2ASWB7gqOFmIYrZAe';   -- BCrypt de "Colegio2026*"

INSERT INTO usuarios (id, nombres, apellidos, correo, password_hash, activo) VALUES
  (1, 'Administrador', 'del Sistema',      'admin@santarosa.edu.pe',          @hash, TRUE),
  (2, 'Roberto',       'Castillo Mendoza', 'director@santarosa.edu.pe',       @hash, TRUE),
  (3, 'Lucía',         'Torres Vásquez',   'lucia.torres@santarosa.edu.pe',   @hash, TRUE),
  (4, 'Carlos',        'Rojas Medina',     'carlos.rojas@santarosa.edu.pe',   @hash, TRUE),
  (5, 'Marta',         'Vega Linares',     'marta.vega@santarosa.edu.pe',     @hash, TRUE),
  (6, 'Rosa',          'Ramos de Quispe',  'rosa.quispe@correo.com',          @hash, TRUE),
  (7, 'Juan',          'Salazar Rojas',    'juan.salazar@correo.com',         @hash, TRUE),
  (8, 'Ana',           'Huamán Paredes',   'ana.huaman@correo.com',           @hash, TRUE);

INSERT INTO usuario_roles (usuario_id, rol_id) VALUES
  (1, 1), (2, 2), (3, 3), (4, 3), (5, 3), (6, 4), (7, 4), (8, 4);

INSERT INTO docentes (id, usuario_id, codigo_docente, especialidad, telefono) VALUES
  (1, 3, 'DOC-001', 'Matemática y Ciencia y Tecnología', '987111222'),
  (2, 4, 'DOC-002', 'Comunicación y Personal Social',    '987333444'),
  (3, 5, 'DOC-003', 'Educación Física y Arte',           '987555666');

INSERT INTO apoderados (id, usuario_id, documento, telefono) VALUES
  (1, 6, '45871236', '999111222'),
  (2, 7, '40125896', '999333444'),
  (3, 8, '47563214', '999555666');

INSERT INTO alumnos (id, codigo_alumno, nombres, apellidos, fecha_nacimiento, sexo, estado) VALUES
  (1, 'AL-2026-001', 'Mateo',     'Quispe Ramos',   '2019-05-14', 'M', 'ACTIVO'),
  (2, 'AL-2026-002', 'Valentina', 'Salazar Cruz',   '2019-09-02', 'F', 'ACTIVO'),
  (3, 'AL-2026-003', 'Diego',     'Huamán Paredes', '2019-01-27', 'M', 'ACTIVO'),
  (4, 'AL-2026-004', 'Camila',    'Quispe Ramos',   '2018-07-19', 'F', 'ACTIVO'),
  (5, 'AL-2026-005', 'Sebastián', 'Salazar Cruz',   '2018-11-05', 'M', 'ACTIVO'),
  (6, 'AL-2026-006', 'Luciana',   'Huamán Paredes', '2018-03-30', 'F', 'ACTIVO');

INSERT INTO alumno_apoderado (alumno_id, apoderado_id, parentesco, contacto_principal) VALUES
  (1, 1, 'Madre', TRUE),
  (4, 1, 'Madre', TRUE),
  (2, 2, 'Padre', TRUE),
  (5, 2, 'Padre', TRUE),
  (3, 3, 'Madre', TRUE),
  (6, 3, 'Madre', TRUE);

INSERT INTO anios_lectivos (id, anio, fecha_inicio, fecha_fin, activo) VALUES
  (1, 2026, '2026-03-16', '2026-12-18', TRUE),
  (2, 2025, '2025-03-17', '2025-12-19', FALSE);

INSERT INTO aulas (id, grado_id, anio_lectivo_id, seccion, capacidad) VALUES
  (1, 1, 1, 'A', 25),
  (2, 1, 1, 'B', 25),
  (3, 2, 1, 'A', 25),
  (4, 3, 1, 'A', 30);

INSERT INTO cursos (id, codigo, nombre) VALUES
  (1, 'MAT', 'Matemática'),
  (2, 'COM', 'Comunicación'),
  (3, 'PS',  'Personal Social'),
  (4, 'CYT', 'Ciencia y Tecnología'),
  (5, 'ART', 'Arte y Cultura'),
  (6, 'EF',  'Educación Física');

-- Docente 1: Matemática y Ciencia y Tecnología | Docente 2: Comunicación y Personal Social | Docente 3: Arte y Educación Física
INSERT INTO asignaciones_docentes (docente_id, curso_id, aula_id) VALUES
  (1, 1, 1), (1, 4, 1), (2, 2, 1), (2, 3, 1), (3, 5, 1), (3, 6, 1),
  (1, 1, 3), (1, 4, 3), (2, 2, 3), (2, 3, 3), (3, 5, 3), (3, 6, 3);

-- Primer grado A (aula 1): alumnos 1, 2, 3 | Segundo grado A (aula 3): alumnos 4, 5, 6
INSERT INTO bloques_horario (id, asignacion_id, dia, inicio, fin) VALUES
  (1, 1, 1, '08:00:00', '08:45:00'),
  (2, 2, 2, '08:00:00', '08:45:00'),
  (3, 3, 1, '08:45:00', '09:30:00'),
  (4, 4, 2, '08:45:00', '09:30:00'),
  (5, 5, 3, '08:00:00', '08:45:00'),
  (6, 6, 4, '08:00:00', '08:45:00'),
  (7, 7, 1, '09:50:00', '10:35:00'),
  (8, 8, 2, '09:50:00', '10:35:00'),
  (9, 9, 1, '10:35:00', '11:20:00'),
  (10, 10, 2, '10:35:00', '11:20:00'),
  (11, 11, 3, '09:50:00', '10:35:00'),
  (12, 12, 4, '09:50:00', '10:35:00');
INSERT INTO matriculas (id, alumno_id, aula_id, fecha_matricula, estado) VALUES
  (1, 1, 1, '2026-03-02', 'ACTIVA'),
  (2, 2, 1, '2026-03-02', 'ACTIVA'),
  (3, 3, 1, '2026-03-03', 'ACTIVA'),
  (4, 4, 3, '2026-03-02', 'ACTIVA'),
  (5, 5, 3, '2026-03-03', 'ACTIVA'),
  (6, 6, 3, '2026-03-04', 'ACTIVA');

INSERT INTO calificaciones (matricula_id, curso_id, docente_id, periodo, nota, observacion) VALUES
  (1, 1, 1, 1, 17.50, 'Resuelve problemas con rapidez'),
  (1, 2, 2, 1, 16.00, NULL),
  (1, 4, 1, 1, 18.00, 'Muy buena participación'),
  (1, 1, 1, 2, 18.00, NULL),
  (2, 1, 1, 1, 15.00, NULL),
  (2, 2, 2, 1, 14.50, 'Debe reforzar la lectura'),
  (2, 4, 1, 1, 16.00, NULL),
  (3, 1, 1, 1, 13.50, 'Necesita apoyo en sumas con llevada'),
  (3, 2, 2, 1, 15.00, NULL),
  (4, 1, 1, 1, 19.00, 'Excelente desempeño'),
  (4, 2, 2, 1, 17.50, NULL),
  (4, 3, 2, 1, 18.00, NULL),
  (5, 1, 1, 1, 12.00, 'Se recomienda reunión con el apoderado'),
  (5, 2, 2, 1, 13.00, NULL),
  (6, 1, 1, 1, 16.50, NULL),
  (6, 6, 3, 1, 19.00, 'Destaca en las actividades físicas');

INSERT INTO asistencias (matricula_id, fecha, estado, observacion) VALUES
  (1, '2026-04-06', 'ASISTIO',     NULL),
  (2, '2026-04-06', 'TARDANZA',    'Llegó a las 8:20 a. m.'),
  (3, '2026-04-06', 'FALTA',       NULL),
  (1, '2026-04-07', 'ASISTIO',     NULL),
  (2, '2026-04-07', 'ASISTIO',     NULL),
  (3, '2026-04-07', 'JUSTIFICADA', 'Cita médica presentada por la madre'),
  (4, '2026-04-06', 'ASISTIO',     NULL),
  (5, '2026-04-06', 'ASISTIO',     NULL),
  (6, '2026-04-06', 'TARDANZA',    NULL);
