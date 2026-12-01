-- BoloAdmin: datos ficticios de prueba del Sprint 1.
-- Las contraseñas están hasheadas con BCrypt. Son credenciales académicas de demostración.

INSERT INTO usuarios (nombre, correo, clave_hash, rol, activo)
SELECT 'Administrador General', 'admin@boloadmin.test', '$2a$10$yhLeO786d8i.aEUxpHFxyeCUfuFYtnCxYJYEeUgNjdEntx1wX7/da', 'ADMIN_GENERAL', TRUE
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM usuarios WHERE correo = 'admin@boloadmin.test');

INSERT INTO usuarios (nombre, correo, clave_hash, rol, activo)
SELECT 'Recepcionista Demo', 'recepcion@boloadmin.test', '$2a$10$lCBBlaHVXRiTUjNBk2G8MegP8RjaxC4Iwrd2a0dcrijPzK8wg1BZK', 'RECEPCIONISTA', TRUE
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM usuarios WHERE correo = 'recepcion@boloadmin.test');

INSERT INTO usuarios (nombre, correo, clave_hash, rol, activo)
SELECT 'Cajero Demo', 'cajero@boloadmin.test', '$2a$10$KLSD7M7BgRDhxe1zxa6fw.1/x.CiZ5TUjtMvC0ZkTvuqWnEHHB5Au', 'CAJERO', TRUE
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM usuarios WHERE correo = 'cajero@boloadmin.test');

INSERT INTO usuarios (nombre, correo, clave_hash, rol, activo)
SELECT 'Coordinador Demo', 'coordinador@boloadmin.test', '$2a$10$dQ9aO8IpS9S6OLlx9A4yXOWsMud1DQTOjtz8NLNVYhp8OT2.UTVcK', 'COORDINADOR_PISTAS', TRUE
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM usuarios WHERE correo = 'coordinador@boloadmin.test');

INSERT INTO usuarios (nombre, correo, clave_hash, rol, activo)
SELECT 'Técnico Demo', 'tecnico@boloadmin.test', '$2a$10$VHxI70CpOoR9ySG/jAV81eDuSWWWfucIAOUwQdmuJFh8vhKOuN3By', 'TECNICO_MANTENIMIENTO', TRUE
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM usuarios WHERE correo = 'tecnico@boloadmin.test');

INSERT INTO usuarios (nombre, correo, clave_hash, rol, activo)
SELECT 'Gerente Demo', 'gerente@boloadmin.test', '$2a$10$UvMPPXUPGqeLFrPMHFEENu1ubOJbSs7bmS0HL.nAsTDK.d/VAhS8S', 'GERENTE', TRUE
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM usuarios WHERE correo = 'gerente@boloadmin.test');

INSERT INTO usuarios (nombre, correo, clave_hash, rol, activo)
SELECT 'Cliente Demo', 'cliente@boloadmin.test', '$2a$10$3SRe7Sud.NKOUheBtBCgiOwVlyRijrdkvLdaW0LMkZM/Ym0asfOvK', 'CLIENTE', TRUE
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM usuarios WHERE correo = 'cliente@boloadmin.test');

INSERT INTO pistas (codigo, capacidad, estado, descripcion)
SELECT 'P-01', 4, 'DISPONIBLE', 'Pista ficticia 1 - zona principal'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM pistas WHERE codigo = 'P-01');

INSERT INTO pistas (codigo, capacidad, estado, descripcion)
SELECT 'P-02', 6, 'DISPONIBLE', 'Pista ficticia 2 - zona principal'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM pistas WHERE codigo = 'P-02');

INSERT INTO pistas (codigo, capacidad, estado, descripcion)
SELECT 'P-03', 4, 'MANTENIMIENTO', 'Pista ficticia 3 - revisión de máquinas'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM pistas WHERE codigo = 'P-03');

INSERT INTO pistas (codigo, capacidad, estado, descripcion)
SELECT 'P-04', 8, 'FUERA_DE_SERVICIO', 'Pista ficticia 4 - fuera de servicio'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM pistas WHERE codigo = 'P-04');

INSERT INTO tarifas (nombre, duracion_minutos, precio, activa)
SELECT '60 minutos', 60, 45000.00, TRUE
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM tarifas WHERE nombre = '60 minutos');

INSERT INTO tarifas (nombre, duracion_minutos, precio, activa)
SELECT '90 minutos', 90, 65000.00, TRUE
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM tarifas WHERE nombre = '90 minutos');

INSERT INTO tarifas (nombre, duracion_minutos, precio, activa)
SELECT '30 minutos', 30, 25000.00, TRUE
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM tarifas WHERE nombre = '30 minutos');

INSERT INTO tarifas (nombre, duracion_minutos, precio, activa)
SELECT 'Tarifa nocturna (inactiva)', 60, 55000.00, FALSE
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM tarifas WHERE nombre = 'Tarifa nocturna (inactiva)');

-- Sprint 2: el usuario semilla del portal también tiene un Cliente titular.
INSERT INTO clientes (nombre, telefono, correo, id_usuario)
SELECT 'Cliente Demo', NULL, 'cliente@boloadmin.test',
       (SELECT id_usuario FROM usuarios WHERE correo = 'cliente@boloadmin.test')
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM clientes
    WHERE correo = 'cliente@boloadmin.test'
       OR id_usuario = (SELECT id_usuario FROM usuarios WHERE correo = 'cliente@boloadmin.test')
);

-- Si existían reservas del portal, se vinculan a su cliente recién creado.
UPDATE reservas r
INNER JOIN clientes c ON c.id_usuario = r.id_usuario
SET r.id_cliente = c.id_cliente
WHERE r.id_cliente IS NULL;

