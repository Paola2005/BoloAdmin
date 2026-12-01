-- BoloAdmin: esquema MySQL del Sprint 1 + Sprint 2 (reservas y turnos).
-- Se ejecuta antes de la validación de Hibernate (ddl-auto=validate).
-- Las sentencias dinámicas permiten ejecutar el script sobre una base del
-- Sprint 1 sin perder datos: solo agregan columnas/índices si faltan.

CREATE TABLE IF NOT EXISTS usuarios (
    id_usuario BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(120) NOT NULL,
    correo VARCHAR(180) NOT NULL,
    clave_hash VARCHAR(100) NOT NULL,
    rol VARCHAR(40) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id_usuario),
    CONSTRAINT uk_usuarios_correo UNIQUE (correo),
    CONSTRAINT chk_usuarios_rol CHECK (rol IN (
        'ADMIN_GENERAL', 'RECEPCIONISTA', 'CAJERO', 'COORDINADOR_PISTAS',
        'TECNICO_MANTENIMIENTO', 'GERENTE', 'CLIENTE'
    ))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS clientes (
    id_cliente BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(150) NOT NULL,
    telefono VARCHAR(30) NULL,
    correo VARCHAR(180) NULL,
    id_usuario BIGINT NULL,
    PRIMARY KEY (id_cliente),
    CONSTRAINT uk_clientes_correo UNIQUE (correo),
    INDEX idx_clientes_usuario (id_usuario),
    CONSTRAINT fk_clientes_usuario FOREIGN KEY (id_usuario)
        REFERENCES usuarios (id_usuario) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS pistas (
    id_pista BIGINT NOT NULL AUTO_INCREMENT,
    codigo VARCHAR(20) NOT NULL,
    capacidad INT NOT NULL,
    estado VARCHAR(30) NOT NULL,
    descripcion VARCHAR(300) NULL,
    PRIMARY KEY (id_pista),
    CONSTRAINT uk_pistas_codigo UNIQUE (codigo),
    CONSTRAINT chk_pistas_capacidad CHECK (capacidad > 0),
    CONSTRAINT chk_pistas_estado CHECK (estado IN (
        'DISPONIBLE', 'OCUPADA', 'RESERVADA', 'MANTENIMIENTO', 'FUERA_DE_SERVICIO'
    ))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tarifas (
    id_tarifa BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(100) NOT NULL,
    duracion_minutos INT NOT NULL,
    precio DECIMAL(10,2) NOT NULL,
    activa BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id_tarifa),
    CONSTRAINT chk_tarifas_duracion CHECK (duracion_minutos > 0),
    CONSTRAINT chk_tarifas_precio CHECK (precio > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS reservas (
    id_reserva BIGINT NOT NULL AUTO_INCREMENT,
    codigo VARCHAR(30) NOT NULL,
    id_usuario BIGINT NULL,
    id_cliente BIGINT NULL,
    id_pista BIGINT NOT NULL,
    id_tarifa BIGINT NOT NULL,
    fecha_reserva DATE NOT NULL,
    hora_inicio TIME(6) NOT NULL,
    hora_fin TIME(6) NOT NULL,
    jugadores INT NOT NULL DEFAULT 1,
    slot_key VARCHAR(120) NULL,
    creada_en DATETIME(6) NOT NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'CONFIRMADA',
    PRIMARY KEY (id_reserva),
    CONSTRAINT uk_reservas_codigo UNIQUE (codigo),
    CONSTRAINT uk_reservas_slot UNIQUE (slot_key),
    CONSTRAINT chk_reservas_jugadores CHECK (jugadores > 0),
    CONSTRAINT chk_reservas_estado CHECK (estado IN (
        'CONFIRMADA', 'EN_CURSO', 'CANCELADA', 'FINALIZADA'
    )),
    CONSTRAINT fk_reservas_usuario FOREIGN KEY (id_usuario)
        REFERENCES usuarios (id_usuario) ON DELETE RESTRICT,
    CONSTRAINT fk_reservas_cliente FOREIGN KEY (id_cliente)
        REFERENCES clientes (id_cliente) ON DELETE RESTRICT,
    CONSTRAINT fk_reservas_pista FOREIGN KEY (id_pista)
        REFERENCES pistas (id_pista) ON DELETE RESTRICT,
    CONSTRAINT fk_reservas_tarifa FOREIGN KEY (id_tarifa)
        REFERENCES tarifas (id_tarifa) ON DELETE RESTRICT,
    INDEX idx_reservas_fecha (fecha_reserva),
    INDEX idx_reservas_pista_fecha (id_pista, fecha_reserva),
    INDEX idx_reservas_cliente (id_cliente)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS turnos_juego (
    id_turno BIGINT NOT NULL AUTO_INCREMENT,
    id_reserva BIGINT NOT NULL,
    hora_inicio_real DATETIME(6) NOT NULL,
    hora_fin_real DATETIME(6) NULL,
    estado VARCHAR(20) NOT NULL,
    PRIMARY KEY (id_turno),
    CONSTRAINT uk_turnos_reserva UNIQUE (id_reserva),
    CONSTRAINT chk_turnos_estado CHECK (estado IN ('EN_CURSO', 'FINALIZADO')),
    CONSTRAINT fk_turnos_reserva FOREIGN KEY (id_reserva)
        REFERENCES reservas (id_reserva) ON DELETE RESTRICT,
    INDEX idx_turnos_estado (estado)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Sprint 3: pagos y abonos. La fecha se registra automáticamente desde la
-- aplicación; el valor debe ser positivo y la reserva debe existir.
CREATE TABLE IF NOT EXISTS pagos (
    id_pago BIGINT NOT NULL AUTO_INCREMENT,
    id_reserva BIGINT NOT NULL,
    valor DECIMAL(12,2) NOT NULL,
    fecha_pago DATETIME(6) NOT NULL,
    medio_pago VARCHAR(30) NOT NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'PAGADO',
    PRIMARY KEY (id_pago),
    CONSTRAINT chk_pagos_valor CHECK (valor > 0),
    CONSTRAINT chk_pagos_medio CHECK (medio_pago IN (
        'EFECTIVO', 'TARJETA', 'TRANSFERENCIA'
    )),
    CONSTRAINT chk_pagos_estado CHECK (estado IN ('PENDIENTE', 'PAGADO')),
    CONSTRAINT fk_pagos_reserva FOREIGN KEY (id_reserva)
        REFERENCES reservas (id_reserva) ON DELETE RESTRICT,
    INDEX idx_pagos_reserva (id_reserva),
    INDEX idx_pagos_fecha (fecha_pago)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Estado de pago para bases creadas antes del Sprint 3.
SET @sql = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE pagos ADD COLUMN estado VARCHAR(20) NOT NULL DEFAULT ''PAGADO''',
    'SELECT 1')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'pagos' AND COLUMN_NAME = 'estado');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE pagos ADD CONSTRAINT chk_pagos_estado CHECK (estado IN (''PENDIENTE'', ''PAGADO''))',
    'SELECT 1')
    FROM information_schema.TABLE_CONSTRAINTS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'pagos'
      AND CONSTRAINT_NAME = 'chk_pagos_estado' AND CONSTRAINT_TYPE = 'CHECK');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Unicidad de correo de cliente solo si no hay duplicados previos.
SET @sql = (SELECT IF(
    COUNT(*) = 0 AND (SELECT COUNT(*) FROM (
        SELECT correo FROM clientes
        WHERE correo IS NOT NULL AND correo <> ''
        GROUP BY correo HAVING COUNT(*) > 1
    ) d) = 0,
    'CREATE UNIQUE INDEX uk_clientes_correo ON clientes (correo)',
    'SELECT 1')
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'clientes'
      AND INDEX_NAME = 'uk_clientes_correo');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ----------------------------------------------------------------------------
-- Migración idempotente para bases creadas con el esquema del Sprint 1.
-- ----------------------------------------------------------------------------

SET @sql = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE reservas ADD COLUMN codigo VARCHAR(30) NULL',
    'SELECT 1')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reservas' AND COLUMN_NAME = 'codigo');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

UPDATE reservas SET codigo = CONCAT('RES-', LPAD(id_reserva, 8, '0'))
WHERE codigo IS NULL OR codigo = '';

SET @sql = (SELECT IF(COUNT(*) > 0,
    'ALTER TABLE reservas MODIFY codigo VARCHAR(30) NOT NULL',
    'SELECT 1')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reservas'
      AND COLUMN_NAME = 'codigo' AND IS_NULLABLE = 'YES');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0,
    'CREATE UNIQUE INDEX uk_reservas_codigo ON reservas (codigo)',
    'SELECT 1')
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reservas'
      AND INDEX_NAME = 'uk_reservas_codigo');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE reservas ADD COLUMN id_cliente BIGINT NULL',
    'SELECT 1')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reservas' AND COLUMN_NAME = 'id_cliente');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

UPDATE reservas r
INNER JOIN clientes c ON c.id_usuario = r.id_usuario
SET r.id_cliente = c.id_cliente
WHERE r.id_cliente IS NULL;

SET @sql = (SELECT IF(COUNT(*) = 0,
    'CREATE INDEX idx_reservas_cliente ON reservas (id_cliente)',
    'SELECT 1')
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reservas'
      AND INDEX_NAME = 'idx_reservas_cliente');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE reservas ADD CONSTRAINT fk_reservas_cliente FOREIGN KEY (id_cliente) REFERENCES clientes (id_cliente) ON DELETE RESTRICT',
    'SELECT 1')
    FROM information_schema.TABLE_CONSTRAINTS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reservas'
      AND CONSTRAINT_NAME = 'fk_reservas_cliente' AND CONSTRAINT_TYPE = 'FOREIGN KEY');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE reservas ADD COLUMN jugadores INT NOT NULL DEFAULT 1',
    'SELECT 1')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reservas' AND COLUMN_NAME = 'jugadores');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE reservas ADD CONSTRAINT chk_reservas_jugadores CHECK (jugadores > 0)',
    'SELECT 1')
    FROM information_schema.TABLE_CONSTRAINTS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reservas'
      AND CONSTRAINT_NAME = 'chk_reservas_jugadores' AND CONSTRAINT_TYPE = 'CHECK');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- El usuario del portal pasa a ser opcional: las altas de recepción se
-- asocian a Cliente y no necesitan crear una cuenta de acceso.
SET @sql = (SELECT IF(COUNT(*) > 0,
    'SELECT 1',
    'ALTER TABLE reservas MODIFY id_usuario BIGINT NULL')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reservas'
      AND COLUMN_NAME = 'id_usuario' AND IS_NULLABLE = 'YES');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Se amplían los estados permitidos de la reserva.
SET @sql = (SELECT IF(COUNT(*) > 0,
    'ALTER TABLE reservas DROP CHECK chk_reservas_estado',
    'SELECT 1')
    FROM information_schema.TABLE_CONSTRAINTS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reservas'
      AND CONSTRAINT_NAME = 'chk_reservas_estado' AND CONSTRAINT_TYPE = 'CHECK');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

ALTER TABLE reservas ADD CONSTRAINT chk_reservas_estado CHECK (estado IN (
    'CONFIRMADA', 'EN_CURSO', 'CANCELADA', 'FINALIZADA'
));
