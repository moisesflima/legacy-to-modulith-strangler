-- Seed data for modern app - identical to legacy for characterization test parity
-- Using same fixed UUIDs for deterministic migration verification

INSERT INTO catalog_products (id, name, description, price, category, sku, stock_quantity, is_active, created_at, updated_at, version) VALUES
('a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11', 'Java Programming Book', 'Comprehensive guide to Java 21', 49.99, 'BOOKS', 'BOOK-JAVA-001', 100, true, '2024-01-15 10:00:00+00', '2024-01-15 10:00:00+00', 0),
('b1eebc99-9c0b-4ef8-bb6d-6bb9bd380a12', 'Spring Boot in Action', 'Learn Spring Boot 3.x', 54.99, 'BOOKS', 'BOOK-SB-002', 75, true, '2024-01-16 10:00:00+00', '2024-01-16 10:00:00+00', 0),
('c2eebc99-9c0b-4ef8-bb6d-6bb9bd380a13', 'Wireless Headphones', 'Noise cancelling Bluetooth headphones', 199.99, 'ELECTRONICS', 'ELEC-WH-003', 50, true, '2024-01-17 10:00:00+00', '2024-01-17 10:00:00+00', 0),
('d3eebc99-9c0b-4ef8-bb6d-6bb9bd380a14', 'Mechanical Keyboard', 'RGB backlit mechanical keyboard', 129.99, 'ELECTRONICS', 'ELEC-MK-004', 30, true, '2024-01-18 10:00:00+00', '2024-01-18 10:00:00+00', 0),
('e4eebc99-9c0b-4ef8-bb6d-6bb9bd380a15', 'Coffee Maker', 'Programmable drip coffee maker', 79.99, 'HOME', 'HOME-CM-005', 25, true, '2024-01-19 10:00:00+00', '2024-01-19 10:00:00+00', 0),
('f5eebc99-9c0b-4ef8-bb6d-6bb9bd380a16', 'Inactive Product', 'This product is not active', 10.00, 'OTHER', 'OTHER-INACTIVE-001', 0, false, '2024-01-20 10:00:00+00', '2024-01-20 10:00:00+00', 0);

INSERT INTO subscription_subscriptions (id, customer_email, customer_name, product_id, monthly_price, status, billing_cycle_day, created_at, updated_at, version) VALUES
('11111111-1111-1111-1111-111111111111', 'john.doe@example.com', 'John Doe', 'a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11', 49.99, 'ACTIVE', 1, '2024-02-01 10:00:00+00', '2024-02-01 10:00:00+00', 0),
('22222222-2222-2222-2222-222222222222', 'jane.smith@example.com', 'Jane Smith', 'a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11', 49.99, 'ACTIVE', 15, '2024-02-02 10:00:00+00', '2024-02-02 10:00:00+00', 0),
('33333333-3333-3333-3333-333333333333', 'bob.wilson@example.com', 'Bob Wilson', 'c2eebc99-9c0b-4ef8-bb6d-6bb9bd380a13', 199.99, 'ACTIVE', 1, '2024-02-03 10:00:00+00', '2024-02-03 10:00:00+00', 0),
('44444444-4444-4444-4444-444444444444', 'alice.brown@example.com', 'Alice Brown', 'd3eebc99-9c0b-4ef8-bb6d-6bb9bd380a14', 129.99, 'PAUSED', 1, '2024-02-04 10:00:00+00', '2024-02-04 10:00:00+00', 0),
('55555555-5555-5555-5555-555555555555', 'charlie.davis@example.com', 'Charlie Davis', 'e4eebc99-9c0b-4ef8-bb6d-6bb9bd380a15', 79.99, 'CANCELLED', 1, '2024-02-05 10:00:00+00', '2024-02-05 10:00:00+00', 0);