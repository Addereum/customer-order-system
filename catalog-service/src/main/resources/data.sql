INSERT INTO product_offerings (id, name, price) VALUES ('po-1', 'Premium Coffee Beans', 14.99) ON CONFLICT (id) DO NOTHING;
INSERT INTO product_offerings (id, name, price) VALUES ('po-2', 'Organic Green Tea', 9.50) ON CONFLICT (id) DO NOTHING;
INSERT INTO product_offerings (id, name, price) VALUES ('po-3', 'Artisan Chocolate Bar', 4.25) ON CONFLICT (id) DO NOTHING;