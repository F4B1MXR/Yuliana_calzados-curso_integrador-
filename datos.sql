INSERT INTO categorias (nombre_cat, descripcion_cat)
VALUES
('Tacones', 'Stilettos y tacones femeninos para ocasiones especiales.'),
('Sandalias', 'Sandalias femeninas de diferentes diseños y estilos.'),
('Botines', 'Botines femeninos para looks casuales y elegantes.'),
('Zapatillas', 'Zapatillas y sneakers de estilo urbano.'),
('Mocasines', 'Mocasines y loafers femeninos cómodos y versátiles.'),
('Bailarinas', 'Bailarinas y calzado femenino plano y cómodo.');

INSERT INTO productos
    (modelo_prod, descripcion_prod, estado_prod, precio_prod, id_categoria)
VALUES
-- INDEX.HTML
('Stiletto Clásico',
 'Tacón fino de 9 cm con acabado charol y plantilla acolchada.',
 'Activo', 149.90, 1),

('Sandalia Glam Dorada',
 'Diseño con tiras finas cruzadas y acabado metalizado ideal para eventos.',
 'Activo', 119.90, 2),

('Sneaker Urbana',
 'Suela ligera antideslizante y máxima comodidad diaria.',
 'Activo', 99.90, 4),

('Botín Café',
 'Ajuste elástico lateral con tacón ancho de 5 cm para uso prolongado.',
 'Activo', 119.90, 3),

('Mocasín Morado',
 'Estilo ejecutivo con detalle de hebilla metálica y suela flexible.',
 'Activo', 109.90, 5),

('Botín Camel Vintage',
 'Acabado estilo nobuck en tono mostaza/camel, cierre lateral, remaches metálicos y hebilla decorativa.',
 'Activo', 89.90, 3),

-- COLECCION.HTML
('Sandalia Siena',
 'Diseño femenino y refinado, ideal para cenas y eventos especiales.',
 'Activo', 114.90, 2),

('Stiletto Verona',
 'Tacones clásicos de diseño fino, ideales para ocasiones especiales.',
 'Activo', 139.90, 1),

('Mule París',
 'Diseño sofisticado y versátil para lucir elegante sin perder comodidad.',
 'Activo', 99.90, 5),

('Tacón Victoria',
 'Modelo elegante con acabado moderno que realza cualquier outfit.',
 'Activo', 134.90, 1),

('Sandalia Glamour',
 'Sandalias de tacón con diseño moderno y detalles elegantes.',
 'Activo', 109.90, 2),

('Tacón Elegance',
 'Tacón sofisticado con acabado delicado para complementar cualquier look formal.',
 'Activo', 119.90, 1),

('Loafer Classic',
 'Diseño casual y moderno que combina fácilmente con distintos estilos.',
 'Activo', 79.90, 5),

('Sneaker Bloom',
 'Diseño juvenil y versátil para combinar con tus outfits favoritos.',
 'Activo', 94.90, 4),

('Ballerina Soft',
 'Ballerinas delicadas y cómodas para un look femenino de todos los días.',
 'Activo', 69.90, 6),

('Mocasín Comfort',
 'Calzado práctico y ligero, perfecto para un estilo casual y cómodo.',
 'Activo', 84.90, 5),

('Sandalia Breeze',
 'Sandalias frescas y cómodas, ideales para días relajados y cálidos.',
 'Activo', 64.90, 2),

('Plataforma Street',
 'Zapatillas con plataforma y estilo urbano para destacar en cualquier ocasión.',
 'Activo', 99.90, 4);
 
INSERT INTO producto_variacion (id_producto, talla, stock, color_pv) VALUES
(1, '36', 10, 'Negro'),
(2, '35', 8, 'Dorado'),
(3, '38', 12, 'Blanco'),
(4, '37', 7, 'Café'),
(5, '36', 6, 'Morado'),
(6, '38', 10, 'Camel'),
(1, '35', 6, 'Negro'),
(1, '36', 10, 'Negro'),
(1, '37', 8, 'Negro'),
(1, '38', 5, 'Rojo Charol'),
(2, '35', 8, 'Dorado'),
(2, '36', 9, 'Dorado'),
(2, '37', 7, 'Dorado'),
(2, '38', 4, 'Champagne'),
(3, '36', 10, 'Blanco'),
(3, '37', 14, 'Blanco'),
(3, '38', 12, 'Blanco'),
(3, '39', 8, 'Gris Claro'),
(4, '36', 6, 'Café'),
(4, '37', 7, 'Café'),
(4, '38', 9, 'Café'),
(4, '39', 4, 'Chocolate'),
(5, '35', 5, 'Morado'),
(5, '36', 6, 'Morado'),
(5, '37', 8, 'Morado'),
(5, '38', 5, 'Berenjena'),
(6, '36', 7, 'Camel'),
(6, '37', 9, 'Camel'),
(6, '38', 10, 'Camel'),
(6, '39', 6, 'Mostaza'),
(7, '35', 6, 'Nude'),
(7, '36', 8, 'Nude'),
(7, '37', 7, 'Negro'),
(7, '38', 5, 'Plateado'),
(8, '35', 5, 'Negro'),
(8, '36', 9, 'Negro'),
(8, '37', 8, 'Rojo'),
(8, '38', 6, 'Beige'),
(9, '36', 7, 'Negro'),
(9, '37', 10, 'Camel'),
(9, '38', 8, 'Camel'),
(9, '39', 4, 'Negro'),
(10, '35', 5, 'Plateado'),
(10, '36', 8, 'Plateado'),
(10, '37', 6, 'Negro'),
(10, '38', 5, 'Dorado'),
(11, '35', 6, 'Dorado'),
(11, '36', 9, 'Negro'),
(11, '37', 7, 'Negro'),
(11, '38', 4, 'Rose Gold'),
(12, '36', 8, 'Negro'),
(12, '37', 10, 'Nude'),
(12, '38', 6, 'Nude'),
(12, '39', 4, 'Negro'),
(13, '36', 9, 'Negro'),
(13, '37', 11, 'Negro'),
(13, '38', 8, 'Marrón'),
(13, '39', 6, 'Marrón'),
(14, '35', 7, 'Rosa Pastel'),
(14, '36', 12, 'Blanco'),
(14, '37', 10, 'Rosa Pastel'),
(14, '38', 8, 'Blanco'),
(15, '35', 8, 'Beige'),
(15, '36', 11, 'Beige'),
(15, '37', 9, 'Negro'),
(15, '38', 7, 'Negro'),
(16, '36', 8, 'Azul Marino'),
(16, '37', 10, 'Negro'),
(16, '38', 9, 'Negro'),
(16, '39', 5, 'Azul Marino'),
(17, '35', 9, 'Blanco'),
(17, '36', 12, 'Celeste'),
(17, '37', 10, 'Blanco'),
(17, '38', 7, 'Celeste'),
(18, '36', 8, 'Blanco'),
(18, '37', 11, 'Negro'),
(18, '38', 9, 'Negro'),
(18, '39', 6, 'Blanco')
ON DUPLICATE KEY UPDATE stock = VALUES(stock);
-- Ofertas de ejemplo (el administrador puede cambiarlas desde Productos > Editar)
UPDATE productos SET en_oferta = TRUE, precio_oferta = 129.90 WHERE id_producto = 1;
UPDATE productos SET en_oferta = TRUE, precio_oferta = 99.90 WHERE id_producto = 2;
UPDATE productos SET en_oferta = TRUE, precio_oferta = 84.90 WHERE id_producto = 3;
