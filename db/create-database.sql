-- BoloAdmin: creacion de base de datos y usuario de desarrollo.
-- Ejecutar con una cuenta con privilegios de administrador:
--   C:\mysql\bin\mysql.exe -u root -p < db\create-database.sql

CREATE DATABASE IF NOT EXISTS boloadmin
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS boloadmin_test
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'boloadmin'@'localhost' IDENTIFIED BY 'boloadmin';
CREATE USER IF NOT EXISTS 'boloadmin'@'127.0.0.1' IDENTIFIED BY 'boloadmin';

GRANT ALL PRIVILEGES ON boloadmin.* TO 'boloadmin'@'localhost';
GRANT ALL PRIVILEGES ON boloadmin.* TO 'boloadmin'@'127.0.0.1';
GRANT ALL PRIVILEGES ON boloadmin_test.* TO 'boloadmin'@'localhost';
GRANT ALL PRIVILEGES ON boloadmin_test.* TO 'boloadmin'@'127.0.0.1';

FLUSH PRIVILEGES;
