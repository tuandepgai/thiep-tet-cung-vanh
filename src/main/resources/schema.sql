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
