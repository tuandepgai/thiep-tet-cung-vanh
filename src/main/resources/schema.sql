CREATE TABLE IF NOT EXISTS home_settings (
    id TINYINT PRIMARY KEY,
    hero_title VARCHAR(160) NOT NULL,
    hero_description TEXT NOT NULL,
    footer_about TEXT NOT NULL,
    footer_privacy TEXT NOT NULL,
    popup_enabled BOOLEAN NOT NULL,
    busy_message VARCHAR(255)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS customer_accounts (
    username VARCHAR(30) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    display_name VARCHAR(80) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS revoked_account_tokens (
    token_id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    expires_at TIMESTAMP NOT NULL,
    INDEX idx_revoked_account_tokens_expiry (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS account_refresh_tokens (
    id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    token_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL UNIQUE,
    username VARCHAR(30) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    INDEX idx_account_refresh_tokens_expiry (expires_at),
    FOREIGN KEY (username) REFERENCES customer_accounts(username) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS home_media (
    settings_id TINYINT NOT NULL,
    placement VARCHAR(16) NOT NULL,
    sort_order INT NOT NULL,
    image_path VARCHAR(255) NOT NULL,
    target_url VARCHAR(255) NOT NULL,
    alt_text VARCHAR(255) NOT NULL,
    PRIMARY KEY (settings_id, placement, sort_order),
    FOREIGN KEY (settings_id) REFERENCES home_settings(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS card_packages (
    code SMALLINT PRIMARY KEY,
    price_vnd INT NOT NULL,
    label VARCHAR(100) NOT NULL,
    description VARCHAR(255) NOT NULL,
    min_stars TINYINT NOT NULL,
    max_stars TINYINT NOT NULL,
    random_draw BOOLEAN NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS card_scenes (
    code VARCHAR(12) PRIMARY KEY,
    title VARCHAR(100) NOT NULL,
    category VARCHAR(16) NOT NULL,
    rare BOOLEAN NOT NULL,
    sort_order INT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS customer_wallets (
    username VARCHAR(30) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    balance_vnd BIGINT NOT NULL CHECK (balance_vnd >= 0),
    FOREIGN KEY (username) REFERENCES customer_accounts(username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO customer_wallets (username, balance_vnd)
SELECT account.username, 0
FROM customer_accounts account
LEFT JOIN customer_wallets wallet ON wallet.username = account.username
WHERE wallet.username IS NULL
ON DUPLICATE KEY UPDATE balance_vnd = customer_wallets.balance_vnd;

CREATE TABLE IF NOT EXISTS checkout_orders (
    id CHAR(36) PRIMARY KEY,
    username VARCHAR(30) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    idempotency_key CHAR(36) NOT NULL,
    request_hash CHAR(64) NOT NULL,
    total_vnd BIGINT NOT NULL,
    print_name VARCHAR(24) NOT NULL,
    portrait LONGBLOB NOT NULL,
    age_confirmed BOOLEAN NOT NULL,
    image_consent BOOLEAN NOT NULL,
    guardian_consent BOOLEAN NOT NULL,
    publish_consent BOOLEAN NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    UNIQUE (username, idempotency_key),
    FOREIGN KEY (username) REFERENCES customer_accounts(username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS checkout_order_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id CHAR(36) NOT NULL,
    username VARCHAR(30) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    package_code SMALLINT NOT NULL,
    scene_code VARCHAR(12) NOT NULL,
    price_vnd INT NOT NULL,
    stars TINYINT NOT NULL,
    draw_round INT NOT NULL,
    INDEX idx_checkout_draw_history (username, package_code, draw_round),
    FOREIGN KEY (order_id) REFERENCES checkout_orders(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS wallet_payments (
    order_id CHAR(36) PRIMARY KEY,
    username VARCHAR(30) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    amount_vnd BIGINT NOT NULL,
    balance_after_vnd BIGINT NOT NULL,
    paid_at TIMESTAMP(6) NOT NULL,
    FOREIGN KEY (order_id) REFERENCES checkout_orders(id),
    FOREIGN KEY (username) REFERENCES customer_wallets(username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS wallet_topups (
    reference VARCHAR(34) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    username VARCHAR(30) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    idempotency_key CHAR(36) NOT NULL,
    amount_vnd BIGINT NOT NULL CHECK (amount_vnd > 0),
    status VARCHAR(16) NOT NULL,
    balance_after_vnd BIGINT,
    created_at TIMESTAMP(6) NOT NULL,
    credited_at TIMESTAMP(6),
    UNIQUE (username, idempotency_key),
    INDEX idx_wallet_topup_history (username, created_at),
    FOREIGN KEY (username) REFERENCES customer_wallets(username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS wallet_sepay_receipts (
    transaction_id BIGINT PRIMARY KEY,
    top_up_reference VARCHAR(34) CHARACTER SET ascii COLLATE ascii_bin NOT NULL UNIQUE,
    FOREIGN KEY (top_up_reference) REFERENCES wallet_topups(reference)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS wallet_scratch_card_attempts (
    reference VARCHAR(34) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    fingerprint CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    reserved_fingerprint CHAR(64) CHARACTER SET ascii COLLATE ascii_bin UNIQUE,
    FOREIGN KEY (reference) REFERENCES wallet_topups(reference)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
