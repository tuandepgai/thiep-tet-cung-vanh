CREATE TABLE IF NOT EXISTS home_settings (
    id TINYINT PRIMARY KEY,
    hero_title VARCHAR(160) NOT NULL,
    hero_description TEXT NOT NULL,
    footer_about TEXT NOT NULL,
    footer_privacy TEXT NOT NULL,
    popup_enabled BOOLEAN NOT NULL,
    busy_message VARCHAR(255)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS home_media (
    settings_id TINYINT NOT NULL,
    placement VARCHAR(16) NOT NULL,
    position INT NOT NULL,
    image_path VARCHAR(255) NOT NULL,
    target_url VARCHAR(255) NOT NULL,
    alt_text VARCHAR(255) NOT NULL,
    PRIMARY KEY (settings_id, placement, position),
    FOREIGN KEY (settings_id) REFERENCES home_settings(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
