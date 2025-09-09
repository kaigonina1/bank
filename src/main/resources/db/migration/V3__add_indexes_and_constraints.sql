-- Liquibase formatted sql

-- changeset author:add-users-indexes
CREATE INDEX idx_users_username ON users(username);
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_role ON users(role);

-- changeset author:add-cards-indexes
CREATE INDEX idx_cards_user_id ON cards(user_id);
CREATE INDEX idx_cards_status ON cards(status);
CREATE INDEX idx_cards_expiry_date ON cards(expiry_date);
CREATE INDEX idx_cards_balance ON cards(balance);

-- changeset author:add-transfers-indexes
CREATE INDEX idx_transfers_from_card ON transfers(from_card_id);
CREATE INDEX idx_transfers_to_card ON transfers(to_card_id);
CREATE INDEX idx_transfers_status ON transfers(status);
CREATE INDEX idx_transfers_timestamp ON transfers(timestamp);
CREATE INDEX idx_transfers_amount ON transfers(amount);

-- changeset author:add-composite-indexes
CREATE INDEX idx_transfers_from_to_date ON transfers(from_card_id, to_card_id, timestamp);
CREATE INDEX idx_cards_user_status ON cards(user_id, status);

-- changeset author:add-unique-constraints
ALTER TABLE cards ADD CONSTRAINT uq_cards_encrypted_number UNIQUE (encrypted_number);

-- changeset author:add-foreign-key-indexes
CREATE INDEX idx_cards_user_id_fk ON cards(user_id);
CREATE INDEX idx_transfers_from_card_fk ON transfers(from_card_id);
CREATE INDEX idx_transfers_to_card_fk ON transfers(to_card_id);