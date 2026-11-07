-- RDS Catalogo (instancia exclusiva). Ejecutar desde la EC2 de Catalogo o por tunel autorizado.
-- Alternativa: dejar spring.jpa.hibernate.ddl-auto=update y que Hibernate cree las tablas.

CREATE DATABASE IF NOT EXISTS mesatech_catalogo
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

-- Usuario de aplicacion (no usar el usuario administrador de RDS en la aplicacion)
-- CREATE USER 'catalogo_app'@'%' IDENTIFIED BY '<clave-real>';
-- GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES ON mesatech_catalogo.* TO 'catalogo_app'@'%';

USE mesatech_catalogo;

CREATE TABLE IF NOT EXISTS prioridad (
  id                      BIGINT       NOT NULL AUTO_INCREMENT,
  nombre                  VARCHAR(50)  NOT NULL,
  tiempo_respuesta_horas  INT          NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_prioridad_nombre (nombre)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS categoria (
  id            BIGINT        NOT NULL AUTO_INCREMENT,
  nombre        VARCHAR(100)  NOT NULL,
  descripcion   VARCHAR(255)  NULL,
  prioridad_id  BIGINT        NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_categoria_nombre (nombre),
  CONSTRAINT fk_categoria_prioridad FOREIGN KEY (prioridad_id) REFERENCES prioridad (id)
) ENGINE=InnoDB;
