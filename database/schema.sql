-- ============================================================================
-- Script SQL para MySQL 8.0 - Sistema de Gestión de Biblioteca Universitaria
-- Unidad Didáctica: Desarrollo de los Componentes del Negocio (IDAT)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS biblioteca_idat
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE biblioteca_idat;

-- 1. Tabla de Roles
CREATE TABLE IF NOT EXISTS roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(30) NOT NULL UNIQUE COMMENT 'ROLE_ADMIN o ROLE_USUARIO',
    descripcion VARCHAR(150)
) ENGINE=InnoDB;

-- 2. Tabla de Usuarios
CREATE TABLE IF NOT EXISTS usuarios (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    codigo_universitario VARCHAR(20) NOT NULL UNIQUE,
    nombres VARCHAR(80) NOT NULL,
    apellidos VARCHAR(80) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 3. Tabla intermedia Usuarios <-> Roles (Muchos a Muchos)
CREATE TABLE IF NOT EXISTS usuario_roles (
    usuario_id BIGINT NOT NULL,
    rol_id BIGINT NOT NULL,
    PRIMARY KEY (usuario_id, rol_id),
    CONSTRAINT fk_usuario_roles_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE,
    CONSTRAINT fk_usuario_roles_rol FOREIGN KEY (rol_id) REFERENCES roles(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 4. Tabla de Libros
CREATE TABLE IF NOT EXISTS libros (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    isbn VARCHAR(20) NOT NULL UNIQUE,
    titulo VARCHAR(180) NOT NULL,
    autor VARCHAR(120) NOT NULL,
    editorial VARCHAR(100) NOT NULL,
    anio_publicacion INT NOT NULL,
    categoria VARCHAR(60) NOT NULL,
    stock_total INT NOT NULL,
    stock_disponible INT NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_stock_valido CHECK (stock_total >= 0 AND stock_disponible >= 0 AND stock_disponible <= stock_total)
) ENGINE=InnoDB;

-- 5. Tabla de Préstamos (Uno a Muchos desde Usuario y desde Libro)
CREATE TABLE IF NOT EXISTS prestamos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id BIGINT NOT NULL,
    libro_id BIGINT NOT NULL,
    fecha_prestamo DATE NOT NULL,
    fecha_devolucion_esperada DATE NOT NULL,
    fecha_devolucion_real DATE NULL,
    estado VARCHAR(20) NOT NULL COMMENT 'ACTIVO, DEVUELTO, VENCIDO',
    observaciones VARCHAR(255),
    CONSTRAINT fk_prestamo_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id),
    CONSTRAINT fk_prestamo_libro FOREIGN KEY (libro_id) REFERENCES libros(id)
) ENGINE=InnoDB;

-- Datos iniciales de roles (también se cargan automáticamente vía DataInitializer)
INSERT IGNORE INTO roles (nombre, descripcion) VALUES
('ROLE_ADMIN', 'Administrador de biblioteca con control total sobre catálogo, préstamos y usuarios'),
('ROLE_USUARIO', 'Estudiante o docente universitario que consulta catálogo y su historial de préstamos');
