CREATE TABLE IF NOT EXISTS cards (
    id BIGSERIAL PRIMARY KEY,
    card_number_encrypted VARCHAR(255) NOT NULL,
    owner_id BIGINT NOT NULL,
    expiration_date DATE NOT NULL,
    status VARCHAR(25) NOT NULL,
    balance DECIMAL(19, 2) NOT NULL,
    CONSTRAINT fk_cards_owner FOREIGN KEY (owner_id) REFERENCES users(id)
);