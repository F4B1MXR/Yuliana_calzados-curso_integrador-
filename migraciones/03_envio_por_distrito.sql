-- Fase 3: delivery por distrito (Lima y Trujillo) y recojo en tienda
-- Ejecuta este script UNA vez si ya tienes la base de datos creada.
-- Después ejecuta la parte de "zona_envio" que está al final de datos.sql.

CREATE TABLE IF NOT EXISTS zona_envio (
    id_zona INT AUTO_INCREMENT PRIMARY KEY,
    ciudad_zona VARCHAR(30) NOT NULL,
    distrito_zona VARCHAR(80) NOT NULL,
    precio_envio DECIMAL(10,2) NOT NULL,
    activo_zona BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_zona_envio UNIQUE (ciudad_zona, distrito_zona),
    CONSTRAINT chk_zona_precio CHECK (precio_envio >= 0)
);

ALTER TABLE venta_web
    ADD COLUMN tipo_entrega_web ENUM('Delivery', 'Recojo') NOT NULL DEFAULT 'Delivery' AFTER estado_vent_web,
    ADD COLUMN id_zona INT NULL AFTER tipo_entrega_web,
    ADD COLUMN costo_envio_web DECIMAL(10,2) NOT NULL DEFAULT 0 AFTER id_zona;

ALTER TABLE venta_web
    ADD CONSTRAINT fk_venta_web_zona
        FOREIGN KEY (id_zona)
        REFERENCES zona_envio(id_zona)
        ON UPDATE CASCADE
        ON DELETE RESTRICT;
