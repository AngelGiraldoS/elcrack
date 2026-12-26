-- Catálogo de demostración. Solo se carga si FLYWAY_LOCATIONS incluye classpath:db/demo.
INSERT INTO products (id, name, description, category, price, created_at, updated_at)
VALUES ('00000000-0000-4000-8000-000000000001', 'Audífonos Aurora', 'Cancelación activa de ruido y 40 horas de batería.', 'ELECTRONICS', 149.90, now() - interval '1 hours', now());
INSERT INTO physical_products (id, stock, weight_grams) VALUES ('00000000-0000-4000-8000-000000000001', 25, 260);
INSERT INTO products (id, name, description, category, price, created_at, updated_at)
VALUES ('00000000-0000-4000-8000-000000000002', 'Teclado mecánico Nogal', 'Interruptores táctiles silenciosos y conexión triple.', 'ELECTRONICS', 119.00, now() - interval '6 hours', now());
INSERT INTO physical_products (id, stock, weight_grams) VALUES ('00000000-0000-4000-8000-000000000002', 18, 900);
INSERT INTO products (id, name, description, category, price, created_at, updated_at)
VALUES ('00000000-0000-4000-8000-000000000003', 'Monitor Horizonte 27', 'Panel 4K con carga USB-C de 90 W.', 'ELECTRONICS', 429.00, now() - interval '11 hours', now());
INSERT INTO physical_products (id, stock, weight_grams) VALUES ('00000000-0000-4000-8000-000000000003', 7, 5200);
INSERT INTO products (id, name, description, category, price, created_at, updated_at)
VALUES ('00000000-0000-4000-8000-000000000004', 'Cafetera Alba', 'Método por goteo con control de temperatura.', 'HOME', 89.50, now() - interval '2 hours', now());
INSERT INTO physical_products (id, stock, weight_grams) VALUES ('00000000-0000-4000-8000-000000000004', 30, 2400);
INSERT INTO products (id, name, description, category, price, created_at, updated_at)
VALUES ('00000000-0000-4000-8000-000000000005', 'Lámpara Duna', 'Luz cálida regulable para lectura.', 'HOME', 54.00, now() - interval '7 hours', now());
INSERT INTO physical_products (id, stock, weight_grams) VALUES ('00000000-0000-4000-8000-000000000005', 40, 1100);
INSERT INTO products (id, name, description, category, price, created_at, updated_at)
VALUES ('00000000-0000-4000-8000-000000000006', 'Juego de cuchillos Forja', 'Tres piezas de acero al carbono.', 'HOME', 132.75, now() - interval '12 hours', now());
INSERT INTO physical_products (id, stock, weight_grams) VALUES ('00000000-0000-4000-8000-000000000006', 3, 1500);
INSERT INTO products (id, name, description, category, price, created_at, updated_at)
VALUES ('00000000-0000-4000-8000-000000000007', 'Tapete de yoga Raíz', 'Caucho natural antideslizante de 5 mm.', 'SPORTS', 48.00, now() - interval '3 hours', now());
INSERT INTO physical_products (id, stock, weight_grams) VALUES ('00000000-0000-4000-8000-000000000007', 50, 1900);
INSERT INTO products (id, name, description, category, price, created_at, updated_at)
VALUES ('00000000-0000-4000-8000-000000000008', 'Botella térmica Cumbre', 'Mantiene el frío durante 24 horas.', 'SPORTS', 32.90, now() - interval '8 hours', now());
INSERT INTO physical_products (id, stock, weight_grams) VALUES ('00000000-0000-4000-8000-000000000008', 75, 410);
INSERT INTO products (id, name, description, category, price, created_at, updated_at)
VALUES ('00000000-0000-4000-8000-000000000009', 'Mochila Sendero 28 L', 'Impermeable, con compartimento para portátil.', 'SPORTS', 98.00, now() - interval '13 hours', now());
INSERT INTO physical_products (id, stock, weight_grams) VALUES ('00000000-0000-4000-8000-000000000009', 0, 980);
INSERT INTO products (id, name, description, category, price, created_at, updated_at)
VALUES ('00000000-0000-4000-8000-000000000010', 'Arquitectura limpia en la práctica', 'Decisiones de diseño con ejemplos en Java.', 'BOOKS', 39.90, now() - interval '4 hours', now());
INSERT INTO physical_products (id, stock, weight_grams) VALUES ('00000000-0000-4000-8000-000000000010', 22, 620);
INSERT INTO products (id, name, description, category, price, created_at, updated_at)
VALUES ('00000000-0000-4000-8000-000000000011', 'Guía de seguridad web', 'Edición digital con laboratorios de OWASP.', 'BOOKS', 24.90, now() - interval '9 hours', now());
INSERT INTO digital_products (id, download_size_mb) VALUES ('00000000-0000-4000-8000-000000000011', 85);
INSERT INTO products (id, name, description, category, price, created_at, updated_at)
VALUES ('00000000-0000-4000-8000-000000000012', 'Bóveda personal', 'Licencia anual para gestionar contraseñas.', 'SOFTWARE', 35.00, now() - interval '5 hours', now());
INSERT INTO digital_products (id, download_size_mb) VALUES ('00000000-0000-4000-8000-000000000012', 120);
INSERT INTO products (id, name, description, category, price, created_at, updated_at)
VALUES ('00000000-0000-4000-8000-000000000013', 'Estudio de diseño Trazo', 'Editor vectorial con licencia perpetua.', 'SOFTWARE', 79.00, now() - interval '10 hours', now());
INSERT INTO digital_products (id, download_size_mb) VALUES ('00000000-0000-4000-8000-000000000013', 640);
