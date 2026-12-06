-- Fase 3: pago en línea con Mercado Pago
-- Ejecuta este script UNA vez si ya tienes la base de datos creada.

ALTER TABLE venta_web
    MODIFY COLUMN metodo_pago_web ENUM(
        'Tarjeta', 'Yape_Plin', 'Transferencia', 'MercadoPago'
    ) NOT NULL;
