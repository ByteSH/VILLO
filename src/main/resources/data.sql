-- VILLO sample data
-- Runs on every startup; every statement is idempotent (no duplicates).

-- ---------------------------------------------------------------- users (5)
INSERT IGNORE INTO users (name, email, password_hash, phone, role, created_at) VALUES
('Ramesh Patil',   'host1@villo.test',  'CHANGE_ME_BCRYPT_HASH', '9876543210', 'HOST',  NOW()),
('Sunita Devi',    'host2@villo.test',  'CHANGE_ME_BCRYPT_HASH', '9876543211', 'HOST',  NOW()),
('Aarav Sharma',   'guest1@villo.test', 'CHANGE_ME_BCRYPT_HASH', '9876543212', 'GUEST', NOW()),
('Priya Nair',     'guest2@villo.test', 'CHANGE_ME_BCRYPT_HASH', '9876543213', 'GUEST', NOW()),
('Imran Qureshi',  'guest3@villo.test', 'CHANGE_ME_BCRYPT_HASH', '9876543214', 'GUEST', NOW()),
('Admin User',     'admin@villo.test',  'CHANGE_ME_BCRYPT_HASH', '9000000000', 'ADMIN', NOW());

-- ----------------------------------------------------------- properties (5)
INSERT INTO properties (host_id, title, description, city, district, state, address,
                        price_per_night, max_guests, bedrooms, bathrooms, pool, turf,
                        status, created_at, updated_at)
SELECT u.id, 'Konkan Village House',
       'Sea-facing traditional village house with an open courtyard and home-cooked Konkani meals.',
       'Guhagar', 'Ratnagiri', 'Maharashtra', 'Near Guhagar Beach, Tal. Guhagar',
       1800.00, 6, 2, 2, 0, 1, 'ACTIVE', NOW(), NOW()
FROM users u WHERE u.email = 'host1@villo.test'
  AND NOT EXISTS (SELECT 1 FROM properties p WHERE p.title = 'Konkan Village House');

INSERT INTO properties (host_id, title, description, city, district, state, address,
                        price_per_night, max_guests, bedrooms, bathrooms, pool, turf,
                        status, created_at, updated_at)
SELECT u.id, 'Sahyadri Farm Stay',
       'Quiet farm stay surrounded by mango trees, with a private pool and bonfire area.',
       'Igatpuri', 'Nashik', 'Maharashtra', 'Village Ghoti, Tal. Igatpuri',
       2600.00, 8, 3, 2, 1, 0, 'ACTIVE', NOW(), NOW()
FROM users u WHERE u.email = 'host1@villo.test'
  AND NOT EXISTS (SELECT 1 FROM properties p WHERE p.title = 'Sahyadri Farm Stay');

INSERT INTO properties (host_id, title, description, city, district, state, address,
                        price_per_night, max_guests, bedrooms, bathrooms, pool, turf,
                        status, created_at, updated_at)
SELECT u.id, 'Desert Haveli Rooms',
       'Restored haveli with mud-plaster walls and a rooftop view of the dunes.',
       'Jaisalmer', 'Jaisalmer', 'Rajasthan', 'Near Patwon Ki Haveli, Jaisalmer',
       1500.00, 4, 2, 1, 0, 0, 'ACTIVE', NOW(), NOW()
FROM users u WHERE u.email = 'host2@villo.test'
  AND NOT EXISTS (SELECT 1 FROM properties p WHERE p.title = 'Desert Haveli Rooms');

INSERT INTO properties (host_id, title, description, city, district, state, address,
                        price_per_night, max_guests, bedrooms, bathrooms, pool, turf,
                        status, created_at, updated_at)
SELECT u.id, 'Backwater Heritage Home',
       'Kerala-style heritage home on the backwaters, with a private jetty and canoe rides.',
       'Alleppey', 'Alappuzha', 'Kerala', 'Punnamada Road, Alleppey',
       2200.00, 5, 2, 2, 1, 0, 'ACTIVE', NOW(), NOW()
FROM users u WHERE u.email = 'host2@villo.test'
  AND NOT EXISTS (SELECT 1 FROM properties p WHERE p.title = 'Backwater Heritage Home');

INSERT INTO properties (host_id, title, description, city, district, state, address,
                        price_per_night, max_guests, bedrooms, bathrooms, pool, turf,
                        status, created_at, updated_at)
SELECT u.id, 'Himalayan Orchard Cottage',
       'Stone-and-pine cottage in an apple orchard with mountain views and trekking trails.',
       'Mukteshwar', 'Nainital', 'Uttarakhand', 'Village Sargakhet, Mukteshwar',
       3200.00, 6, 3, 2, 0, 1, 'ACTIVE', NOW(), NOW()
FROM users u WHERE u.email = 'host1@villo.test'
  AND NOT EXISTS (SELECT 1 FROM properties p WHERE p.title = 'Himalayan Orchard Cottage');

-- ----------------------------------------------------- property_images (10)
INSERT INTO property_images (property_id, image_key, sort_order, is_cover)
SELECT p.id, 'https://picsum.photos/seed/villo-konkan-1/1200/800', 0, 1
FROM properties p WHERE p.title = 'Konkan Village House'
  AND NOT EXISTS (SELECT 1 FROM property_images i WHERE i.image_key = 'https://picsum.photos/seed/villo-konkan-1/1200/800');

INSERT INTO property_images (property_id, image_key, sort_order, is_cover)
SELECT p.id, 'https://picsum.photos/seed/villo-konkan-2/1200/800', 1, 0
FROM properties p WHERE p.title = 'Konkan Village House'
  AND NOT EXISTS (SELECT 1 FROM property_images i WHERE i.image_key = 'https://picsum.photos/seed/villo-konkan-2/1200/800');

INSERT INTO property_images (property_id, image_key, sort_order, is_cover)
SELECT p.id, 'https://picsum.photos/seed/villo-sahyadri-1/1200/800', 0, 1
FROM properties p WHERE p.title = 'Sahyadri Farm Stay'
  AND NOT EXISTS (SELECT 1 FROM property_images i WHERE i.image_key = 'https://picsum.photos/seed/villo-sahyadri-1/1200/800');

INSERT INTO property_images (property_id, image_key, sort_order, is_cover)
SELECT p.id, 'https://picsum.photos/seed/villo-sahyadri-2/1200/800', 1, 0
FROM properties p WHERE p.title = 'Sahyadri Farm Stay'
  AND NOT EXISTS (SELECT 1 FROM property_images i WHERE i.image_key = 'https://picsum.photos/seed/villo-sahyadri-2/1200/800');

INSERT INTO property_images (property_id, image_key, sort_order, is_cover)
SELECT p.id, 'https://picsum.photos/seed/villo-desert-1/1200/800', 0, 1
FROM properties p WHERE p.title = 'Desert Haveli Rooms'
  AND NOT EXISTS (SELECT 1 FROM property_images i WHERE i.image_key = 'https://picsum.photos/seed/villo-desert-1/1200/800');

INSERT INTO property_images (property_id, image_key, sort_order, is_cover)
SELECT p.id, 'https://picsum.photos/seed/villo-desert-2/1200/800', 1, 0
FROM properties p WHERE p.title = 'Desert Haveli Rooms'
  AND NOT EXISTS (SELECT 1 FROM property_images i WHERE i.image_key = 'https://picsum.photos/seed/villo-desert-2/1200/800');

INSERT INTO property_images (property_id, image_key, sort_order, is_cover)
SELECT p.id, 'https://picsum.photos/seed/villo-backwater-1/1200/800', 0, 1
FROM properties p WHERE p.title = 'Backwater Heritage Home'
  AND NOT EXISTS (SELECT 1 FROM property_images i WHERE i.image_key = 'https://picsum.photos/seed/villo-backwater-1/1200/800');

INSERT INTO property_images (property_id, image_key, sort_order, is_cover)
SELECT p.id, 'https://picsum.photos/seed/villo-backwater-2/1200/800', 1, 0
FROM properties p WHERE p.title = 'Backwater Heritage Home'
  AND NOT EXISTS (SELECT 1 FROM property_images i WHERE i.image_key = 'https://picsum.photos/seed/villo-backwater-2/1200/800');

INSERT INTO property_images (property_id, image_key, sort_order, is_cover)
SELECT p.id, 'https://picsum.photos/seed/villo-himalaya-1/1200/800', 0, 1
FROM properties p WHERE p.title = 'Himalayan Orchard Cottage'
  AND NOT EXISTS (SELECT 1 FROM property_images i WHERE i.image_key = 'https://picsum.photos/seed/villo-himalaya-1/1200/800');

INSERT INTO property_images (property_id, image_key, sort_order, is_cover)
SELECT p.id, 'https://picsum.photos/seed/villo-himalaya-2/1200/800', 1, 0
FROM properties p WHERE p.title = 'Himalayan Orchard Cottage'
  AND NOT EXISTS (SELECT 1 FROM property_images i WHERE i.image_key = 'https://picsum.photos/seed/villo-himalaya-2/1200/800');

-- ------------------------------------------------------------ bookings (6)
-- 5 COMPLETED (past) + 1 CONFIRMED (upcoming)
INSERT INTO bookings (property_id, guest_id, check_in, check_out, guests, total_amount, status, created_at)
SELECT p.id, u.id, DATE_SUB(CURDATE(), INTERVAL 60 DAY), DATE_SUB(CURDATE(), INTERVAL 58 DAY),
       2, 3600.00, 'COMPLETED', NOW()
FROM properties p, users u
WHERE p.title = 'Konkan Village House' AND u.email = 'guest1@villo.test'
  AND NOT EXISTS (SELECT 1 FROM bookings b WHERE b.property_id = p.id AND b.guest_id = u.id
                  AND b.check_in = DATE_SUB(CURDATE(), INTERVAL 60 DAY));

INSERT INTO bookings (property_id, guest_id, check_in, check_out, guests, total_amount, status, created_at)
SELECT p.id, u.id, DATE_SUB(CURDATE(), INTERVAL 45 DAY), DATE_SUB(CURDATE(), INTERVAL 42 DAY),
       4, 7800.00, 'COMPLETED', NOW()
FROM properties p, users u
WHERE p.title = 'Sahyadri Farm Stay' AND u.email = 'guest2@villo.test'
  AND NOT EXISTS (SELECT 1 FROM bookings b WHERE b.property_id = p.id AND b.guest_id = u.id
                  AND b.check_in = DATE_SUB(CURDATE(), INTERVAL 45 DAY));

INSERT INTO bookings (property_id, guest_id, check_in, check_out, guests, total_amount, status, created_at)
SELECT p.id, u.id, DATE_SUB(CURDATE(), INTERVAL 30 DAY), DATE_SUB(CURDATE(), INTERVAL 29 DAY),
       2, 1500.00, 'COMPLETED', NOW()
FROM properties p, users u
WHERE p.title = 'Desert Haveli Rooms' AND u.email = 'guest3@villo.test'
  AND NOT EXISTS (SELECT 1 FROM bookings b WHERE b.property_id = p.id AND b.guest_id = u.id
                  AND b.check_in = DATE_SUB(CURDATE(), INTERVAL 30 DAY));

INSERT INTO bookings (property_id, guest_id, check_in, check_out, guests, total_amount, status, created_at)
SELECT p.id, u.id, DATE_SUB(CURDATE(), INTERVAL 20 DAY), DATE_SUB(CURDATE(), INTERVAL 18 DAY),
       3, 4400.00, 'COMPLETED', NOW()
FROM properties p, users u
WHERE p.title = 'Backwater Heritage Home' AND u.email = 'guest1@villo.test'
  AND NOT EXISTS (SELECT 1 FROM bookings b WHERE b.property_id = p.id AND b.guest_id = u.id
                  AND b.check_in = DATE_SUB(CURDATE(), INTERVAL 20 DAY));

INSERT INTO bookings (property_id, guest_id, check_in, check_out, guests, total_amount, status, created_at)
SELECT p.id, u.id, DATE_SUB(CURDATE(), INTERVAL 10 DAY), DATE_SUB(CURDATE(), INTERVAL 7 DAY),
       5, 9600.00, 'COMPLETED', NOW()
FROM properties p, users u
WHERE p.title = 'Himalayan Orchard Cottage' AND u.email = 'guest2@villo.test'
  AND NOT EXISTS (SELECT 1 FROM bookings b WHERE b.property_id = p.id AND b.guest_id = u.id
                  AND b.check_in = DATE_SUB(CURDATE(), INTERVAL 10 DAY));

INSERT INTO bookings (property_id, guest_id, check_in, check_out, guests, total_amount, status, created_at)
SELECT p.id, u.id, DATE_ADD(CURDATE(), INTERVAL 10 DAY), DATE_ADD(CURDATE(), INTERVAL 12 DAY),
       2, 3600.00, 'CONFIRMED', NOW()
FROM properties p, users u
WHERE p.title = 'Konkan Village House' AND u.email = 'guest3@villo.test'
  AND NOT EXISTS (SELECT 1 FROM bookings b WHERE b.property_id = p.id AND b.guest_id = u.id
                  AND b.check_in = DATE_ADD(CURDATE(), INTERVAL 10 DAY));

-- one PENDING (upcoming) and one CONFIRMED (ongoing today)
INSERT INTO bookings (property_id, guest_id, check_in, check_out, guests, total_amount, status, created_at)
SELECT p.id, u.id, DATE_ADD(CURDATE(), INTERVAL 20 DAY), DATE_ADD(CURDATE(), INTERVAL 22 DAY),
       3, 5200.00, 'PENDING', NOW()
FROM properties p, users u
WHERE p.title = 'Sahyadri Farm Stay' AND u.email = 'guest1@villo.test'
  AND NOT EXISTS (SELECT 1 FROM bookings b WHERE b.property_id = p.id AND b.guest_id = u.id
                  AND b.check_in = DATE_ADD(CURDATE(), INTERVAL 20 DAY));

INSERT INTO bookings (property_id, guest_id, check_in, check_out, guests, total_amount, status, created_at)
SELECT p.id, u.id, DATE_SUB(CURDATE(), INTERVAL 1 DAY), DATE_ADD(CURDATE(), INTERVAL 2 DAY),
       2, 4500.00, 'CONFIRMED', NOW()
FROM properties p, users u
WHERE p.title = 'Desert Haveli Rooms' AND u.email = 'guest2@villo.test'
  AND NOT EXISTS (SELECT 1 FROM bookings b WHERE b.property_id = p.id AND b.guest_id = u.id
                  AND b.check_in = DATE_SUB(CURDATE(), INTERVAL 1 DAY));

-- ------------------------------------------------------------- reviews (5)-- only COMPLETED bookings get a review; booking_id is unique so IGNORE handles reruns
INSERT IGNORE INTO reviews (booking_id, property_id, guest_id, rating, comment, created_at)
SELECT b.id, b.property_id, b.guest_id, 5,
       'Right on the beach, home-cooked fish thali was excellent. Host family was very welcoming.',
       NOW()
FROM bookings b
WHERE b.status = 'COMPLETED' AND b.property_id = (SELECT id FROM properties WHERE title = 'Konkan Village House');

INSERT IGNORE INTO reviews (booking_id, property_id, guest_id, rating, comment, created_at)
SELECT b.id, b.property_id, b.guest_id, 4,
       'Lovely property and pool. Road to the farm is a bit rough but worth it.',
       NOW()
FROM bookings b
WHERE b.status = 'COMPLETED' AND b.property_id = (SELECT id FROM properties WHERE title = 'Sahyadri Farm Stay');

INSERT IGNORE INTO reviews (booking_id, property_id, guest_id, rating, comment, created_at)
SELECT b.id, b.property_id, b.guest_id, 5,
       'Beautiful haveli and the rooftop sunset view was the highlight of our trip.',
       NOW()
FROM bookings b
WHERE b.status = 'COMPLETED' AND b.property_id = (SELECT id FROM properties WHERE title = 'Desert Haveli Rooms');

INSERT IGNORE INTO reviews (booking_id, property_id, guest_id, rating, comment, created_at)
SELECT b.id, b.property_id, b.guest_id, 4,
       'Peaceful backwater stay, canoe ride in the morning was great. Food could be better.',
       NOW()
FROM bookings b
WHERE b.status = 'COMPLETED' AND b.property_id = (SELECT id FROM properties WHERE title = 'Backwater Heritage Home');

INSERT IGNORE INTO reviews (booking_id, property_id, guest_id, rating, comment, created_at)
SELECT b.id, b.property_id, b.guest_id, 5,
       'Cold nights, clear skies and an orchard all around. Perfect weekend away from the city.',
       NOW()
FROM bookings b
WHERE b.status = 'COMPLETED' AND b.property_id = (SELECT id FROM properties WHERE title = 'Himalayan Orchard Cottage');
