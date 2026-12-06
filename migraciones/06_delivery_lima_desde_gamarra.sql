-- Precios de delivery en Lima según la distancia desde la tienda en Gamarra (La Victoria).
-- Más cerca de Gamarra, más barato. El administrador puede ajustarlos en Envíos.

-- MySQL Workbench bloquea UPDATE sin clave primaria (safe update mode)
SET SQL_SAFE_UPDATES = 0;

-- 0 a 5 km desde Gamarra: S/ 8.00
UPDATE zona_envio SET precio_envio = 8.00 WHERE ciudad_zona = 'Lima' AND distrito_zona IN ('La Victoria', 'Cercado de Lima', 'San Luis', 'Lince', 'Breña', 'El Agustino', 'Rímac');

-- 5 a 8 km desde Gamarra: S/ 10.00
UPDATE zona_envio SET precio_envio = 10.00 WHERE ciudad_zona = 'Lima' AND distrito_zona IN ('Jesús María', 'San Isidro', 'San Borja', 'Surquillo', 'Santa Anita', 'Pueblo Libre', 'Miraflores');

-- 8 a 11 km desde Gamarra: S/ 12.00
UPDATE zona_envio SET precio_envio = 12.00 WHERE ciudad_zona = 'Lima' AND distrito_zona IN ('Magdalena del Mar', 'San Miguel', 'Barranco', 'Santiago de Surco', 'San Martín de Porres', 'San Juan de Lurigancho', 'Ate', 'Independencia', 'Carmen de la Legua Reynoso');

-- 11 a 17 km desde Gamarra: S/ 15.00
UPDATE zona_envio SET precio_envio = 15.00 WHERE ciudad_zona = 'Lima' AND distrito_zona IN ('Chorrillos', 'La Molina', 'San Juan de Miraflores', 'Comas', 'Los Olivos', 'Callao', 'Bellavista', 'La Perla', 'La Punta', 'Villa María del Triunfo');

-- 17 a 30 km desde Gamarra: S/ 18.00
UPDATE zona_envio SET precio_envio = 18.00 WHERE ciudad_zona = 'Lima' AND distrito_zona IN ('Villa El Salvador', 'Puente Piedra', 'Carabayllo', 'Ventanilla', 'Mi Perú', 'Chaclacayo', 'Lurigancho-Chosica', 'Cieneguilla', 'Pachacámac', 'Lurín');

-- más de 30 km desde Gamarra: S/ 25.00
UPDATE zona_envio SET precio_envio = 25.00 WHERE ciudad_zona = 'Lima' AND distrito_zona IN ('Ancón', 'Santa Rosa', 'Punta Hermosa', 'Punta Negra', 'San Bartolo', 'Santa María del Mar', 'Pucusana');
