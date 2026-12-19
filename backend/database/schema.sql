DROP TABLE IF EXISTS expense_shares;
DROP TABLE IF EXISTS expenses;
DROP TABLE IF EXISTS expense_settlement_balances;
DROP TABLE IF EXISTS expense_settlements;
DROP TABLE IF EXISTS travel_notes;
DROP TABLE IF EXISTS photo_locations;
DROP TABLE IF EXISTS photos;
DROP TABLE IF EXISTS trip_locations;
DROP TABLE IF EXISTS trip_members;
DROP TABLE IF EXISTS trips;
DROP TABLE IF EXISTS locations;
DROP TABLE IF EXISTS regions;
DROP TABLE IF EXISTS users;

CREATE TABLE users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL,
    nickname VARCHAR(50) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    is_deleted TINYINT(1) NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT username_unique UNIQUE (username)
);

CREATE TABLE regions (
    region_id INT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(50) NOT NULL,
    level TINYINT NOT NULL DEFAULT 1,
    parent_id INT DEFAULT NULL,
    CONSTRAINT fk_region_parent FOREIGN KEY (parent_id)
        REFERENCES regions (region_id) ON DELETE SET NULL
);

CREATE TABLE locations (
    location_id INT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    region_id INT NOT NULL,
    CONSTRAINT uk_location_region_name UNIQUE (region_id, name),
    CONSTRAINT fk_location_region FOREIGN KEY (region_id)
        REFERENCES regions (region_id) ON DELETE RESTRICT
);

CREATE TABLE trips (
    trip_id INT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(100) NOT NULL,
    start_time DATETIME NOT NULL,
    end_time DATETIME NOT NULL,
    description VARCHAR(500) DEFAULT NULL,
    creator_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_trip_creator FOREIGN KEY (creator_id)
        REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT ck_trip_time CHECK (
        end_time >= start_time
    )
);

CREATE TABLE trip_members (
    trip_id INT NOT NULL,
    user_id BIGINT NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'member',
    joined_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (trip_id, user_id),
    CONSTRAINT fk_member_trip FOREIGN KEY (trip_id)
        REFERENCES trips (trip_id) ON DELETE CASCADE,
    CONSTRAINT fk_member_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE RESTRICT
);

CREATE TABLE trip_locations (
    visit_id INT PRIMARY KEY AUTO_INCREMENT,
    trip_id INT NOT NULL,
    location_id INT NOT NULL,
    visited_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_trip_location_visit UNIQUE (trip_id, location_id, visited_at),
    CONSTRAINT uk_trip_visit_id UNIQUE (trip_id, visit_id),
    CONSTRAINT fk_tl_trip FOREIGN KEY (trip_id)
        REFERENCES trips (trip_id) ON DELETE CASCADE,
    CONSTRAINT fk_tl_location FOREIGN KEY (location_id)
        REFERENCES locations (location_id) ON DELETE CASCADE
);

CREATE TABLE photos (
    photo_id INT PRIMARY KEY AUTO_INCREMENT,
    trip_id INT NOT NULL,
    visit_id INT DEFAULT NULL,
    file_path VARCHAR(255) NOT NULL,
    caption VARCHAR(255) DEFAULT NULL,
    shot_time DATETIME DEFAULT NULL,
    display_order INT NOT NULL DEFAULT 0,
    uploaded_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_photo_file_path UNIQUE (file_path),
    INDEX idx_photo_trip_order (trip_id, display_order),
    CONSTRAINT fk_photo_trip FOREIGN KEY (trip_id)
        REFERENCES trips (trip_id) ON DELETE CASCADE,
    CONSTRAINT fk_photo_visit FOREIGN KEY (trip_id, visit_id)
        REFERENCES trip_locations (trip_id, visit_id) ON DELETE RESTRICT
);

CREATE TABLE travel_notes (
    note_id INT PRIMARY KEY AUTO_INCREMENT,
    trip_id INT NOT NULL,
    visit_id INT DEFAULT NULL,
    author_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    content MEDIUMTEXT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_note_trip FOREIGN KEY (trip_id)
        REFERENCES trips (trip_id) ON DELETE CASCADE,
    CONSTRAINT fk_note_visit FOREIGN KEY (trip_id, visit_id)
        REFERENCES trip_locations (trip_id, visit_id) ON DELETE RESTRICT,
    CONSTRAINT fk_note_author FOREIGN KEY (author_id)
        REFERENCES users (id) ON DELETE RESTRICT
);

CREATE INDEX idx_photo_trip_time
    ON photos (trip_id, uploaded_at, photo_id);

CREATE TABLE expense_settlements (
    settlement_id INT PRIMARY KEY AUTO_INCREMENT,
    trip_id INT NOT NULL,
    operator_id BIGINT NOT NULL,
    total_amount DECIMAL(20, 2) NOT NULL,
    expense_count INT NOT NULL,
    settled_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT uk_settlement_trip_id
        UNIQUE (trip_id, settlement_id),

    CONSTRAINT fk_settlement_trip FOREIGN KEY (trip_id)
        REFERENCES trips (trip_id) ON DELETE CASCADE,

    CONSTRAINT fk_settlement_operator FOREIGN KEY (operator_id)
        REFERENCES users (id) ON DELETE RESTRICT,

    CONSTRAINT ck_settlement_amount CHECK (total_amount > 0),

    CONSTRAINT ck_settlement_count CHECK (expense_count > 0)
);

CREATE TABLE expense_settlement_balances (
    settlement_id INT NOT NULL,
    user_id BIGINT NOT NULL,
    paid_amount DECIMAL(20, 2) NOT NULL,
    share_amount DECIMAL(20, 2) NOT NULL,

    PRIMARY KEY (settlement_id, user_id),

    CONSTRAINT fk_balance_settlement FOREIGN KEY (settlement_id)
        REFERENCES expense_settlements (settlement_id)
        ON DELETE CASCADE,

    CONSTRAINT fk_balance_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE RESTRICT,

    CONSTRAINT ck_balance_paid CHECK (paid_amount >= 0),

    CONSTRAINT ck_balance_share CHECK (share_amount >= 0)
);

CREATE TABLE expenses (
    expense_id INT PRIMARY KEY AUTO_INCREMENT,
    trip_id INT NOT NULL,
    recorder_id BIGINT NOT NULL,
    payer_id BIGINT NOT NULL,
    amount DECIMAL(10, 2) NOT NULL,
    reason VARCHAR(100) NOT NULL,
    expense_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    location VARCHAR(100) DEFAULT NULL,
    settlement_id INT DEFAULT NULL,

    CONSTRAINT fk_expense_trip FOREIGN KEY (trip_id)
        REFERENCES trips (trip_id) ON DELETE CASCADE,

    CONSTRAINT fk_expense_recorder FOREIGN KEY (recorder_id)
        REFERENCES users (id) ON DELETE RESTRICT,

    CONSTRAINT fk_expense_payer FOREIGN KEY (payer_id)
        REFERENCES users (id) ON DELETE RESTRICT,

    CONSTRAINT fk_expense_settlement
        FOREIGN KEY (trip_id, settlement_id)
        REFERENCES expense_settlements (trip_id, settlement_id)
        ON DELETE CASCADE,

    CONSTRAINT ck_expense_amount CHECK (amount > 0)
);

CREATE TABLE expense_shares (
    expense_id INT NOT NULL,
    user_id BIGINT NOT NULL,
    share_amount DECIMAL(10, 2) NOT NULL,

    PRIMARY KEY (expense_id, user_id),

    CONSTRAINT fk_es_expense FOREIGN KEY (expense_id)
        REFERENCES expenses (expense_id) ON DELETE CASCADE,

    CONSTRAINT fk_es_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE RESTRICT,

    CONSTRAINT ck_share_amount CHECK (share_amount > 0)
);

CREATE INDEX idx_expense_trip_time
    ON expenses (trip_id, expense_time, expense_id);

CREATE INDEX idx_expense_trip_settlement
    ON expenses (trip_id, settlement_id, expense_id);

CREATE INDEX idx_expense_share_user
    ON expense_shares (user_id);

CREATE INDEX idx_settlement_trip_time
    ON expense_settlements (trip_id, settled_at, settlement_id);
