-- =============================================================================
-- Datos iniciales (Seed) - Cevichería El Velero Viejo
-- Contraseña de prueba para todos los usuarios: 1234 (hasheada con BCrypt)
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;
SET search_path TO cevicheria, public;

-- 1. ROLES
INSERT INTO cevicheria.rol (nombre, descripcion) VALUES
    ('MESERO',        'Consulta mesas, registra comandas y gestiona anulaciones permitidas'),
    ('COCINERO',      'Visualiza comandas entrantes y actualiza estados de preparación'),
    ('CAJERO',        'Liquida cuentas, procesa pagos y emite boletas/facturas'),
    ('ADMINISTRADOR', 'Administra la carta de platos, categorías, precios y usuarios')
ON CONFLICT (nombre) DO NOTHING;

-- 2. USUARIOS DE PRUEBA (clave: 1234)
INSERT INTO cevicheria.usuario (id_rol, nombres, apellidos, nombre_usuario, clave_hash, activo)
SELECT r.id_rol, u.nombres, u.apellidos, u.nombre_usuario, crypt('1234', gen_salt('bf', 10)), TRUE
FROM (VALUES
    ('MESERO',        'Carlos',    'Mendoza Quispe',   'mesero'),
    ('COCINERO',      'Pedro',     'Salazar Rojas',    'cocinero'),
    ('CAJERO',        'Lucia',     'Fernandez Diaz',   'cajero'),
    ('ADMINISTRADOR', 'Yahir',     'Huaira Yauri',     'admin')
) AS u(rol_nombre, nombres, apellidos, nombre_usuario)
JOIN cevicheria.rol r ON r.nombre = u.rol_nombre
ON CONFLICT (nombre_usuario) DO NOTHING;

-- 3. MESAS DEL SALÓN (8 mesas)
INSERT INTO cevicheria.mesa (numero, capacidad, estado) VALUES
    (1, 2, 'DISPONIBLE'),
    (2, 4, 'DISPONIBLE'),
    (3, 4, 'DISPONIBLE'),
    (4, 4, 'DISPONIBLE'),
    (5, 6, 'DISPONIBLE'),
    (6, 6, 'DISPONIBLE'),
    (7, 4, 'DISPONIBLE'),
    (8, 2, 'DISPONIBLE')
ON CONFLICT (numero) DO NOTHING;

-- 4. CATEGORÍAS DE LA CARTA
INSERT INTO cevicheria.categoria (nombre, descripcion, activo) VALUES
    ('Ceviches y Tiraditos',       'Platos fríos marinos preparados al momento',          TRUE),
    ('Platos Calientes y Arroces', 'Arroces marinos, chicharrones y platos criollos',     TRUE),
    ('Guarniciones',               'Acompañamientos clásicos de cevichería',              TRUE),
    ('Bebidas',                    'Refrescos tradicionales, gaseosas y cervezas',        TRUE)
ON CONFLICT (nombre) DO NOTHING;

-- 5. PLATOS DE LA CARTA
-- Incluye 1 plato con disponible = FALSE (Ceviche de Conchas Negras) para probar CUS-04 / Excepción E1
INSERT INTO cevicheria.plato (id_categoria, nombre, descripcion, precio_actual, imagen_url, disponible, activo)
SELECT c.id_categoria, p.nombre, p.descripcion, p.precio_actual, NULL, p.disponible, TRUE
FROM (VALUES
    ('Ceviches y Tiraditos',       'Ceviche Clásico de Pescado',  'Pescado fresco del día en leche de tigre, camote, choclo y cancha', 32.00, TRUE),
    ('Ceviches y Tiraditos',       'Ceviche Mixto El Velero',     'Pescado, pulpo, calamar y langostinos con ají limo',                 38.00, TRUE),
    ('Ceviches y Tiraditos',       'Leche de Tigre Clásica',      'Concentrado marino con chicharrón de pota y cancha chulpi',          18.00, TRUE),
    ('Ceviches y Tiraditos',       'Tiradito al Ají Amarillo',    'Láminas de pescado bañadas en crema de ají amarillo',                34.00, TRUE),
    ('Ceviches y Tiraditos',       'Ceviche de Conchas Negras',   'Especialidad norteña (agotado para prueba de validación CUS-04)',    42.00, FALSE),
    ('Platos Calientes y Arroces', 'Arroz con Mariscos',          'Arroz aderezado con mariscos salteados y salsa criolla',             36.00, TRUE),
    ('Platos Calientes y Arroces', 'Chicharrón de Pescado',       'Trozos crocantes de pescado con yuca frita y salsa tártara',         34.00, TRUE),
    ('Platos Calientes y Arroces', 'Jalea Mixta Familiar',        'Chicharrón de pescado y mariscos con zarza criolla y yucas',         58.00, TRUE),
    ('Platos Calientes y Arroces', 'Chaufa de Mariscos',          'Arroz chaufa al wok con mixtura de mariscos',                        35.00, TRUE),
    ('Guarniciones',               'Porción de Chifle y Cancha',  'Cancha serrana tostada y chifles crocantes',                          8.00, TRUE),
    ('Guarniciones',               'Porción de Yuca Frita',       'Yucas doradas con crema huancaína o tártara',                        10.00, TRUE),
    ('Bebidas',                    'Jarra de Chicha Morada 1L',   'Chicha morada natural preparada con maíz morado y fruta',            16.00, TRUE),
    ('Bebidas',                    'Inca Kola 500ml',             'Bebida gaseosa helada',                                               6.00, TRUE),
    ('Bebidas',                    'Limonada Frozen 1L',          'Limonada fresca estilo frozen',                                      15.00, TRUE)
) AS p(cat_nombre, nombre, descripcion, precio_actual, disponible)
JOIN cevicheria.categoria c ON c.nombre = p.cat_nombre
WHERE NOT EXISTS (
    SELECT 1 FROM cevicheria.plato existing WHERE existing.nombre = p.nombre
);
