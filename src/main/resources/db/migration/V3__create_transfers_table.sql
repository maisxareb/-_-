CREATE TABLE IF NOT EXISTS transfers (
    id BIGSERIAL PRIMARY KEY,
    from_card_id BIGINT NOT NULL REFERENCES bank_cards(id),
    to_card_id BIGINT NOT NULL REFERENCES bank_cards(id),
    amount DECIMAL(19,2) NOT NULL,
    transfer_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    description VARCHAR(255)
);

CREATE INDEX IF NOT EXISTS idx_transfer_from_card ON transfers(from_card_id);
CREATE INDEX IF NOT EXISTS idx_transfer_to_card ON transfers(to_card_id);
CREATE INDEX IF NOT EXISTS idx_transfer_date ON transfers(transfer_date);