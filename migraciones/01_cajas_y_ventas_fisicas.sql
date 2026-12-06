-- Fase 1: cajas y ventas físicas
-- Ejecuta este script UNA vez si ya tienes la base de datos creada.
-- Si creas la base desde cero con schema_yuliana_calzados.sql, no hace falta.

-- 1. Observación que el vendedor escribe al cerrar su caja
ALTER TABLE caja
    ADD COLUMN observacion_caja VARCHAR(500) NULL AFTER monto_final_caja;

-- 2. La venta física ya no guarda cliente ("Cliente ocasional")
ALTER TABLE venta_fisica
    DROP FOREIGN KEY fk_venta_fisica_cliente;

ALTER TABLE venta_fisica
    DROP COLUMN id_cliente;
