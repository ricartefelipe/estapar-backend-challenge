CREATE TABLE garages (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(50) NOT NULL,
    name VARCHAR(120) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_garages_code UNIQUE (code)
);

CREATE TABLE sectors (
    id BIGINT NOT NULL AUTO_INCREMENT,
    garage_id BIGINT NOT NULL,
    code VARCHAR(20) NOT NULL,
    base_price DECIMAL(10, 2) NOT NULL,
    max_capacity INT NOT NULL,
    current_occupancy INT NOT NULL DEFAULT 0,
    open_hour TIME NOT NULL,
    close_hour TIME NOT NULL,
    duration_limit_minutes INT NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_sectors_garage_code UNIQUE (garage_id, code),
    CONSTRAINT fk_sectors_garage FOREIGN KEY (garage_id) REFERENCES garages (id),
    CONSTRAINT chk_sectors_capacity CHECK (max_capacity > 0),
    CONSTRAINT chk_sectors_occupancy CHECK (current_occupancy >= 0 AND current_occupancy <= max_capacity),
    CONSTRAINT chk_sectors_duration_limit CHECK (duration_limit_minutes > 0)
);

CREATE TABLE parking_spots (
    id BIGINT NOT NULL,
    sector_id BIGINT NOT NULL,
    latitude DECIMAL(10, 7) NOT NULL,
    longitude DECIMAL(10, 7) NOT NULL,
    occupied BOOLEAN NOT NULL DEFAULT FALSE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_parking_spots_coordinates UNIQUE (latitude, longitude),
    CONSTRAINT fk_parking_spots_sector FOREIGN KEY (sector_id) REFERENCES sectors (id)
);

CREATE TABLE vehicles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    license_plate VARCHAR(20) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_vehicles_license_plate UNIQUE (license_plate)
);

CREATE TABLE vehicle_stays (
    id BIGINT NOT NULL AUTO_INCREMENT,
    vehicle_id BIGINT NOT NULL,
    sector_id BIGINT NOT NULL,
    parking_spot_id BIGINT NOT NULL,
    entry_time TIMESTAMP(6) NOT NULL,
    expected_exit_time TIMESTAMP(6) NOT NULL,
    parked_time TIMESTAMP(6) NULL,
    exit_time TIMESTAMP(6) NULL,
    hourly_price DECIMAL(10, 2) NOT NULL,
    total_amount DECIMAL(10, 2) NULL,
    duration_limit_exceeded BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(20) NOT NULL,
    active_vehicle_id BIGINT
        GENERATED ALWAYS AS (CASE WHEN status = 'ACTIVE' THEN vehicle_id ELSE NULL END) STORED,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_vehicle_stays_active_vehicle UNIQUE (active_vehicle_id),
    CONSTRAINT fk_vehicle_stays_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id),
    CONSTRAINT fk_vehicle_stays_sector FOREIGN KEY (sector_id) REFERENCES sectors (id),
    CONSTRAINT fk_vehicle_stays_parking_spot FOREIGN KEY (parking_spot_id) REFERENCES parking_spots (id)
);

CREATE INDEX idx_parking_spots_sector ON parking_spots (sector_id);
CREATE INDEX idx_parking_spots_sector_occupied ON parking_spots (sector_id, occupied);
CREATE INDEX idx_vehicle_stays_vehicle_status ON vehicle_stays (vehicle_id, status);
CREATE INDEX idx_vehicle_stays_sector_exit_time ON vehicle_stays (sector_id, exit_time);
