-- =============================================================================
-- LuxeStay — Seed Data (reference data only)
-- Loaded by SeedDataInitializer (@Order(2)) AFTER UbigeoDataInitializer (@Order(1)) populates the ubigeo table.
-- Users are created in Java via PasswordEncoder (no pgcrypto needed here).
--
-- Enum codes stored as VARCHAR (via AttributeConverter, not @Enumerated):
--   RoomStatus:      AVAILABLE=01  OCCUPIED=02  MAINTENANCE=03  CLEANING=04
--   RoomCategory:    INDIVIDUAL=01  DOBLE=02  MATRIMONIAL=03  TRIPLE=04  FAMILIAR=05
--   AmenityCategory: CONNECTIVITY=01  FOOD=02  WELLNESS=03  ENTERTAINMENT=04  COMFORT=05  SERVICE=06
--   RoomTagName:     POPULAR=01  ECO_CERTIFIED=02  TRENDING=03  FIRMA=04  BEST_VALUE=05  NEW=06
-- =============================================================================


-- ---------------------------------------------------------------------------
-- 1. HOTEL
-- ubigeo_id → reniec_code '140103' (Lima / Lima / Ate).
-- manager_id → gerente@hostalsantaclara.pe (creado en SeedDataInitializer.seedUsers()).
-- ---------------------------------------------------------------------------
INSERT INTO hotels (name, description, address, ubigeo_id, manager_id,
                    timezone, latitude, longitude, star_rating, is_active,
                    created_at, modified_at, created_by, modified_by)
SELECT
    'Hostal Santa Clara',
    'Hostal familiar ubicado en Ate, Lima. Ofrece habitaciones confortables con ambiente tranquilo, cerca a la Carretera Central y a los principales corredores comerciales del distrito.',
    'Av. Nicolas Ayllon 1523, Ate',
    (SELECT id FROM ubigeo  WHERE reniec_code = '140103' LIMIT 1),
    (SELECT id FROM users   WHERE email       = 'gerente@hostalsantaclara.pe' LIMIT 1),
    'America/Lima', -12.0264, -76.9214, 3, TRUE,
    NOW(), NOW(), 'system', 'system'
WHERE NOT EXISTS (SELECT 1 FROM hotels WHERE name = 'Hostal Santa Clara');


-- ---------------------------------------------------------------------------
-- 2. ROOM TYPES
-- category codes: INDIVIDUAL=01  DOBLE=02  MATRIMONIAL=03  TRIPLE=04  FAMILIAR=05
-- ---------------------------------------------------------------------------

INSERT INTO room_types (hotel_id, name, category, description,
                        max_guests, area_sqm, base_price_night, base_price_hour,
                        allows_velocity, is_active,
                        created_at, modified_at, created_by, modified_by)
SELECT h.id,
       'Habitacion Individual', '01',
       'Habitacion intima y funcional para viajeros solos. Cama de una plaza, escritorio de trabajo y bano privado.',
       1, 12.00, 80.00, 30.00, TRUE, TRUE,
       NOW(), NOW(), 'system', 'system'
FROM hotels h WHERE h.name = 'Hostal Santa Clara'
ON CONFLICT DO NOTHING;

INSERT INTO room_types (hotel_id, name, category, description,
                        max_guests, area_sqm, base_price_night, base_price_hour,
                        allows_velocity, is_active,
                        created_at, modified_at, created_by, modified_by)
SELECT h.id,
       'Habitacion Doble', '02',
       'Habitacion con dos camas de una plaza, ideal para companeros de viaje o hermanos. Amplio closet y bano privado.',
       2, 16.00, 120.00, 45.00, TRUE, TRUE,
       NOW(), NOW(), 'system', 'system'
FROM hotels h WHERE h.name = 'Hostal Santa Clara'
ON CONFLICT DO NOTHING;

INSERT INTO room_types (hotel_id, name, category, description,
                        max_guests, area_sqm, base_price_night, base_price_hour,
                        allows_velocity, is_active,
                        created_at, modified_at, created_by, modified_by)
SELECT h.id,
       'Habitacion Matrimonial', '03',
       'Habitacion romantica con cama matrimonial queen size. Decoracion acogedora, bano privado con agua caliente todo el dia.',
       2, 18.00, 130.00, 50.00, TRUE, TRUE,
       NOW(), NOW(), 'system', 'system'
FROM hotels h WHERE h.name = 'Hostal Santa Clara'
ON CONFLICT DO NOTHING;

INSERT INTO room_types (hotel_id, name, category, description,
                        max_guests, area_sqm, base_price_night, base_price_hour,
                        allows_velocity, is_active,
                        created_at, modified_at, created_by, modified_by)
SELECT h.id,
       'Habitacion Triple', '04',
       'Espaciosa habitacion con tres camas de una plaza. Perfecta para grupos de amigos o companeros de trabajo.',
       3, 22.00, 160.00, 60.00, FALSE, TRUE,
       NOW(), NOW(), 'system', 'system'
FROM hotels h WHERE h.name = 'Hostal Santa Clara'
ON CONFLICT DO NOTHING;

INSERT INTO room_types (hotel_id, name, category, description,
                        max_guests, area_sqm, base_price_night, base_price_hour,
                        allows_velocity, is_active,
                        created_at, modified_at, created_by, modified_by)
SELECT h.id,
       'Habitacion Familiar', '05',
       'Nuestra habitacion mas grande: cama matrimonial + litera doble. Ideal para familias con ninos. Cuenta con frigobar y TV cable.',
       5, 30.00, 200.00, NULL, FALSE, TRUE,
       NOW(), NOW(), 'system', 'system'
FROM hotels h WHERE h.name = 'Hostal Santa Clara'
ON CONFLICT DO NOTHING;


-- ---------------------------------------------------------------------------
-- 3. AMENITIES
-- category codes: CONNECTIVITY=01  FOOD=02  WELLNESS=03  ENTERTAINMENT=04  COMFORT=05  SERVICE=06
-- ---------------------------------------------------------------------------
INSERT INTO amenities (name, icon, category, description,
                       created_at, modified_at, created_by, modified_by)
VALUES
    ('WiFi gratuito',       'wifi',     '01', 'Conexion inalambrica de alta velocidad en toda la habitacion', NOW(), NOW(), 'system', 'system'),
    ('Bano privado',        'bath',     '03', 'Bano exclusivo dentro de la habitacion',                       NOW(), NOW(), 'system', 'system'),
    ('Agua caliente 24h',   'shower',   '03', 'Agua caliente disponible las 24 horas del dia',               NOW(), NOW(), 'system', 'system'),
    ('Televisor',           'tv',       '04', 'Televisor LED de 32 pulgadas',                                 NOW(), NOW(), 'system', 'system'),
    ('TV Cable',            'cast',     '04', 'Acceso a canales de cable nacionales e internacionales',       NOW(), NOW(), 'system', 'system'),
    ('Frigobar',            'kitchen',  '02', 'Refrigerador de uso personal incluido en la habitacion',       NOW(), NOW(), 'system', 'system'),
    ('Aire acondicionado',  'air-vent', '05', 'Sistema de aire acondicionado frio/calor',                     NOW(), NOW(), 'system', 'system'),
    ('Ventilador de techo', 'fan',      '05', 'Ventilador de techo de tres velocidades',                      NOW(), NOW(), 'system', 'system'),
    ('Servicio de limpieza','sparkles', '06', 'Limpieza diaria de la habitacion',                             NOW(), NOW(), 'system', 'system'),
    ('Caja de seguridad',   'lock',     '06', 'Caja fuerte digital para objetos de valor',                    NOW(), NOW(), 'system', 'system')
ON CONFLICT (name) DO NOTHING;


-- ---------------------------------------------------------------------------
-- 4. ROOM TYPE — AMENITY ASSOCIATIONS
-- ---------------------------------------------------------------------------

INSERT INTO room_type_amenities (room_type_id, amenity_id, is_complimentary)
SELECT rt.id, a.id, TRUE
FROM room_types rt CROSS JOIN amenities a
WHERE rt.hotel_id = (SELECT id FROM hotels WHERE name = 'Hostal Santa Clara')
  AND a.name IN ('WiFi gratuito','Bano privado','Agua caliente 24h','Televisor','Servicio de limpieza')
ON CONFLICT DO NOTHING;

INSERT INTO room_type_amenities (room_type_id, amenity_id, is_complimentary)
SELECT rt.id, a.id, TRUE
FROM room_types rt CROSS JOIN amenities a
WHERE rt.hotel_id = (SELECT id FROM hotels WHERE name = 'Hostal Santa Clara')
  AND rt.category IN ('03','04','05')
  AND a.name IN ('TV Cable','Caja de seguridad')
ON CONFLICT DO NOTHING;

INSERT INTO room_type_amenities (room_type_id, amenity_id, is_complimentary)
SELECT rt.id, a.id, TRUE
FROM room_types rt CROSS JOIN amenities a
WHERE rt.hotel_id = (SELECT id FROM hotels WHERE name = 'Hostal Santa Clara')
  AND rt.category = '05'
  AND a.name IN ('Frigobar','Aire acondicionado')
ON CONFLICT DO NOTHING;

INSERT INTO room_type_amenities (room_type_id, amenity_id, is_complimentary)
SELECT rt.id, a.id, TRUE
FROM room_types rt CROSS JOIN amenities a
WHERE rt.hotel_id = (SELECT id FROM hotels WHERE name = 'Hostal Santa Clara')
  AND rt.category IN ('01','02')
  AND a.name = 'Ventilador de techo'
ON CONFLICT DO NOTHING;


-- ---------------------------------------------------------------------------
-- 5. ROOMS
-- status code: AVAILABLE=01
-- ---------------------------------------------------------------------------

INSERT INTO rooms (room_type_id, hotel_id, room_number, floor, status, is_active,
                   created_at, modified_at, created_by, modified_by)
SELECT rt.id, h.id, room_number, 1, '01', TRUE, NOW(), NOW(), 'system', 'system'
FROM hotels h
JOIN room_types rt ON rt.hotel_id = h.id AND rt.category = '01'
CROSS JOIN (VALUES ('101'),('102'),('103')) AS r(room_number)
WHERE h.name = 'Hostal Santa Clara'
ON CONFLICT (hotel_id, room_number) DO NOTHING;

INSERT INTO rooms (room_type_id, hotel_id, room_number, floor, status, is_active,
                   created_at, modified_at, created_by, modified_by)
SELECT rt.id, h.id, room_number, 2, '01', TRUE, NOW(), NOW(), 'system', 'system'
FROM hotels h
JOIN room_types rt ON rt.hotel_id = h.id AND rt.category = '02'
CROSS JOIN (VALUES ('201'),('202')) AS r(room_number)
WHERE h.name = 'Hostal Santa Clara'
ON CONFLICT (hotel_id, room_number) DO NOTHING;

INSERT INTO rooms (room_type_id, hotel_id, room_number, floor, status, is_active,
                   created_at, modified_at, created_by, modified_by)
SELECT rt.id, h.id, room_number, 2, '01', TRUE, NOW(), NOW(), 'system', 'system'
FROM hotels h
JOIN room_types rt ON rt.hotel_id = h.id AND rt.category = '03'
CROSS JOIN (VALUES ('203'),('204')) AS r(room_number)
WHERE h.name = 'Hostal Santa Clara'
ON CONFLICT (hotel_id, room_number) DO NOTHING;

INSERT INTO rooms (room_type_id, hotel_id, room_number, floor, status, is_active,
                   created_at, modified_at, created_by, modified_by)
SELECT rt.id, h.id, room_number, 3, '01', TRUE, NOW(), NOW(), 'system', 'system'
FROM hotels h
JOIN room_types rt ON rt.hotel_id = h.id AND rt.category = '04'
CROSS JOIN (VALUES ('301'),('302')) AS r(room_number)
WHERE h.name = 'Hostal Santa Clara'
ON CONFLICT (hotel_id, room_number) DO NOTHING;

INSERT INTO rooms (room_type_id, hotel_id, room_number, floor, status, is_active,
                   created_at, modified_at, created_by, modified_by)
SELECT rt.id, h.id, '401', 4, '01', TRUE, NOW(), NOW(), 'system', 'system'
FROM hotels h
JOIN room_types rt ON rt.hotel_id = h.id AND rt.category = '05'
WHERE h.name = 'Hostal Santa Clara'
ON CONFLICT (hotel_id, room_number) DO NOTHING;


-- ---------------------------------------------------------------------------
-- 6. ROOM TAGS
-- tag codes: POPULAR=01  BEST_VALUE=05  NEW=06
-- ---------------------------------------------------------------------------

INSERT INTO room_tags (room_type_id, tag)
SELECT rt.id, '01' FROM room_types rt JOIN hotels h ON h.id = rt.hotel_id
WHERE h.name = 'Hostal Santa Clara' AND rt.category = '01'
ON CONFLICT (room_type_id, tag) DO NOTHING;

INSERT INTO room_tags (room_type_id, tag)
SELECT rt.id, '05' FROM room_types rt JOIN hotels h ON h.id = rt.hotel_id
WHERE h.name = 'Hostal Santa Clara' AND rt.category = '03'
ON CONFLICT (room_type_id, tag) DO NOTHING;

INSERT INTO room_tags (room_type_id, tag)
SELECT rt.id, '06' FROM room_types rt JOIN hotels h ON h.id = rt.hotel_id
WHERE h.name = 'Hostal Santa Clara' AND rt.category = '05'
ON CONFLICT (room_type_id, tag) DO NOTHING;


-- ---------------------------------------------------------------------------
-- 7. SEASONAL PRICING
-- ---------------------------------------------------------------------------

INSERT INTO seasonal_pricing (room_type_id, name, start_date, end_date,
                              price_multiplier, is_active,
                              created_at, modified_at, created_by, modified_by)
SELECT rt.id, 'Fiestas Patrias', '2025-07-25', '2025-07-31', 1.30, TRUE,
       NOW(), NOW(), 'system', 'system'
FROM room_types rt JOIN hotels h ON h.id = rt.hotel_id
WHERE h.name = 'Hostal Santa Clara';

INSERT INTO seasonal_pricing (room_type_id, name, start_date, end_date,
                              price_multiplier, is_active,
                              created_at, modified_at, created_by, modified_by)
SELECT rt.id, 'Navidad y Anio Nuevo', '2025-12-24', '2026-01-02', 1.50, TRUE,
       NOW(), NOW(), 'system', 'system'
FROM room_types rt JOIN hotels h ON h.id = rt.hotel_id
WHERE h.name = 'Hostal Santa Clara';
