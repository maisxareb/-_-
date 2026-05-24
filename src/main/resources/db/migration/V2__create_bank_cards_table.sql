CREATE TABLE IF NOT EXISTS bank_cards (
    id BIGSERIAL PRIMARY KEY,
    card_number_encrypted VARCHAR(500) NOT NULL UNIQUE,
    card_number_masked VARCHAR(50) NOT NULL,
    card_holder_name VARCHAR(255) NOT NULL,
    expiry_date DATE NOT NULL,
    status VARCHAR(50) NOT NULL,
    balance DECIMAL(19,2) DEFAULT 0 NOT NULL,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_bank_card_user_id ON bank_cards(user_id);
CREATE INDEX IF NOT EXISTS idx_bank_card_status ON bank_cards(status);
CREATE INDEX IF NOT EXISTS idx_bank_card_masked ON bank_cards(card_number_masked);