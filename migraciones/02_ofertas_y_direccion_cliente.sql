-- Fase 2: ofertas de productos y dirección del cliente
-- Ejecuta este script UNA vez si ya tienes la base de datos creada.

-- 1. Ofertas: el administrador marca el producto y pone el precio rebajado
ALTER TABLE productos
    ADD COLUMN en_oferta BOOLEAN NOT NULL DEFAULT FALSE AFTER precio_prod,
    ADD COLUMN precio_oferta DECIMAL(10,2) NULL AFTER en_oferta;

-- 2. Dirección del cliente, para no escribirla otra vez en cada compra
ALTER TABLE Cliente
    ADD COLUMN direccion_cli VARCHAR(255) NULL AFTER telefono_cli;
