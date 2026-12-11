CREATE DATABASE IF NOT EXISTS terralog_usuarios CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS terralog_clientes CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS terralog_equipos CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS terralog_instrumentos CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS terralog_protocolos CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS terralog_pruebas CHARACTER SET utf8mb4;

USE terralog_usuarios;
CREATE TABLE IF NOT EXISTS usuarios (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(255),
    rut VARCHAR(255),
    correo VARCHAR(255) NOT NULL,
    clave VARCHAR(255),
    rol VARCHAR(255),
    activo BIT NOT NULL,
    cliente_id BIGINT,
    codigo_recuperacion VARCHAR(255),
    codigo_expira BIGINT,
    PRIMARY KEY (id),
    UNIQUE KEY uk_usuarios_correo (correo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

USE terralog_clientes;
CREATE TABLE IF NOT EXISTS clientes (
    id BIGINT NOT NULL AUTO_INCREMENT,
    razon_social VARCHAR(255),
    rut VARCHAR(255),
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS instalaciones (
    id BIGINT NOT NULL AUTO_INCREMENT,
    cliente_id BIGINT,
    nombre VARCHAR(255),
    comuna VARCHAR(255),
    observaciones_acceso VARCHAR(255),
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

USE terralog_equipos;
CREATE TABLE IF NOT EXISTS equipos (
    id BIGINT NOT NULL AUTO_INCREMENT,
    instalacion_id BIGINT,
    tag VARCHAR(255),
    tipo VARCHAR(255),
    marca VARCHAR(255),
    nro_serie VARCHAR(255),
    anio INT NOT NULL,
    datos_placa VARCHAR(255),
    max_contactos DOUBLE,
    ruta_foto_placa VARCHAR(255),
    PRIMARY KEY (id),
    UNIQUE KEY uk_equipos_instalacion_tag (instalacion_id, tag)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

USE terralog_instrumentos;
CREATE TABLE IF NOT EXISTS instrumentos (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(255),
    marca_modelo VARCHAR(255),
    nro_serie VARCHAR(255),
    vencimiento_calibracion DATE,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

USE terralog_protocolos;
CREATE TABLE IF NOT EXISTS protocolos (
    id BIGINT NOT NULL AUTO_INCREMENT,
    numero VARCHAR(255) NOT NULL,
    equipo_id BIGINT,
    tecnico_id BIGINT,
    fecha_hora DATETIME(6),
    temperatura DOUBLE,
    humedad DOUBLE,
    estado VARCHAR(255),
    resultado_global VARCHAR(255),
    motivo VARCHAR(255),
    comentario_ingeniero VARCHAR(255),
    formalizado_por_id BIGINT,
    fecha_formalizacion DATETIME(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_protocolos_numero (numero)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

USE terralog_pruebas;
CREATE TABLE IF NOT EXISTS pruebas (
    id BIGINT NOT NULL AUTO_INCREMENT,
    protocolo_id BIGINT,
    tipo_prueba VARCHAR(255),
    instrumento_id BIGINT,
    realizada BIT NOT NULL,
    motivo_no_realizada VARCHAR(255),
    resultado VARCHAR(255),
    comentario VARCHAR(255),
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS mediciones (
    id BIGINT NOT NULL AUTO_INCREMENT,
    prueba_id BIGINT,
    clave VARCHAR(255),
    nombre VARCHAR(255),
    valor DOUBLE,
    unidad VARCHAR(255),
    calculado BIT NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;