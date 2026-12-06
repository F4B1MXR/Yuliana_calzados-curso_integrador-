-- Delivery a todo el Perú: además de los distritos de Lima y Trujillo,
-- cada región tiene un precio de envío por agencia.
INSERT INTO zona_envio (ciudad_zona, distrito_zona, precio_envio)
VALUES
('Amazonas', 'Envío por agencia', 30.00),
('Áncash', 'Envío por agencia', 20.00),
('Apurímac', 'Envío por agencia', 30.00),
('Arequipa', 'Envío por agencia', 25.00),
('Ayacucho', 'Envío por agencia', 28.00),
('Cajamarca', 'Envío por agencia', 22.00),
('Cusco', 'Envío por agencia', 28.00),
('Huancavelica', 'Envío por agencia', 28.00),
('Huánuco', 'Envío por agencia', 28.00),
('Ica', 'Envío por agencia', 20.00),
('Junín', 'Envío por agencia', 25.00),
('La Libertad (provincias)', 'Envío por agencia', 15.00),
('Lambayeque', 'Envío por agencia', 18.00),
('Lima (provincias)', 'Envío por agencia', 20.00),
('Loreto', 'Envío por agencia', 35.00),
('Madre de Dios', 'Envío por agencia', 35.00),
('Moquegua', 'Envío por agencia', 28.00),
('Pasco', 'Envío por agencia', 28.00),
('Piura', 'Envío por agencia', 22.00),
('Puno', 'Envío por agencia', 30.00),
('San Martín', 'Envío por agencia', 30.00),
('Tacna', 'Envío por agencia', 28.00),
('Tumbes', 'Envío por agencia', 25.00),
('Ucayali', 'Envío por agencia', 35.00)
ON DUPLICATE KEY UPDATE precio_envio = VALUES(precio_envio);
