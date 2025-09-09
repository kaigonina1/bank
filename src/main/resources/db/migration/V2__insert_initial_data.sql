-- Liquibase formatted sql

-- changeset author:insert-admin-user
INSERT INTO users (username, password, email, first_name, last_name, role) VALUES
(
    'admin',
    '$2a$10$r8V6bW7cL8Q9z0x1y2z3AeBcDdEfFgGhHiJkLmNoPqRsTuVwXyZ', -- password: "admin123"
    'admin@bank.com',
    'System',
    'Administrator',
    'ADMIN'
);

-- changeset author:insert-test-users
INSERT INTO users (username, password, email, first_name, last_name, role) VALUES
(
    'john_doe',
    '$2a$10$r8V6bW7cL8Q9z0x1y2z3AeBcDdEfFgGhHiJkLmNoPqRsTuVwXyZ', -- password: "password123"
    'john.doe@email.com',
    'John',
    'Doe',
    'USER'
),
(
    'jane_smith',
    '$2a$10$r8V6bW7cL8Q9z0x1y2z3AeBcDdEfFgGhHiJkLmNoPqRsTuVwXyZ', -- password: "password123"
    'jane.smith@email.com',
    'Jane',
    'Smith',
    'USER'
);

-- changeset author:insert-test-cards
INSERT INTO cards (encrypted_number, card_holder, expiry_date, status, balance, user_id) VALUES
-- Карты для admin (user_id = 1)
(
    'encrypted_admin_card_1',
    'System Administrator',
    '2026-12-31',
    'ACTIVE',
    5000.00,
    1
),
(
    'encrypted_admin_card_2', 
    'System Administrator',
    '2025-06-30',
    'ACTIVE',
    3000.00,
    1
),

-- Карты для John Doe (user_id = 2)
(
    'encrypted_john_card_1',
    'John Doe',
    '2024-12-31', 
    'ACTIVE',
    1500.50,
    2
),
(
    'encrypted_john_card_2',
    'John Doe',
    '2025-03-31',
    'BLOCKED',
    750.25,
    2
),

-- Карты для Jane Smith (user_id = 3)
(
    'encrypted_jane_card_1',
    'Jane Smith',
    '2024-09-30',
    'ACTIVE',
    2000.00,
    3
),
(
    'encrypted_jane_card_2',
    'Jane Smith', 
    '2026-01-31',
    'ACTIVE',
    1250.75,
    3
);

-- changeset author:insert-test-transfers
INSERT INTO transfers (from_card_id, to_card_id, amount, description, status, timestamp) VALUES
-- Перевод от John к Jane
(
    3, -- from: john_card_1
    5, -- to: jane_card_1  
    100.00,
    'Lunch payment',
    'COMPLETED',
    '2024-01-15 12:30:00'
),

-- Перевод от Jane к John
(
    5, -- from: jane_card_1
    3, -- to: john_card_1
    50.00,
    'Coffee refund',
    'COMPLETED', 
    '2024-01-16 09:15:00'
),

-- Перевод между картами John
(
    3, -- from: john_card_1
    4, -- to: john_card_2
    200.00,
    'Savings transfer',
    'COMPLETED',
    '2024-01-17 14:20:00'
);