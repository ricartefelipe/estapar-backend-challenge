CREATE TABLE sectors (
    code VARCHAR(20) NOT NULL,
    base_price DECIMAL(10, 2) NOT NULL,
    max_capacity INT NOT NULL,
    current_occupancy INT NOT NULL DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (code)
);

CREATE TABLE parking_spots (
    id BIGINT NOT NULL,
    sector_code VARCHAR(20) NOT NULL,
    latitude DECIMAL(10, 7) NOT NULL,
    longitude DECIMAL(10, 7) NOT NULL,
    occupied BOOLEAN NOT NULL DEFAULT FALSE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_parking_spots_sector FOREIGN KEY (sector_code) REFERENCES sectors (code)
);

CREATE TABLE vehicle_stays (
    id BIGINT NOT NULL AUTO_INCREMENT,
    license_plate VARCHAR(20) NOT NULL,
    sector_code VARCHAR(20) NOT NULL,
    parking_spot_id BIGINT NOT NULL,
    entry_time TIMESTAMP(6) NOT NULL,
    parked_time TIMESTAMP(6) NULL,
    exit_time TIMESTAMP(6) NULL,
    hourly_price DECIMAL(10, 2) NOT NULL,
    total_amount DECIMAL(10, 2) NULL,
    status VARCHAR(20) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_vehicle_stays_sector FOREIGN KEY (sector_code) REFERENCES sectors (code),
    CONSTRAINT fk_vehicle_stays_parking_spot FOREIGN KEY (parking_spot_id) REFERENCES parking_spots (id)
);

CREATE INDEX idx_parking_spots_sector ON parking_spots (sector_code);
CREATE INDEX idx_parking_spots_sector_occupied ON parking_spots (sector_code, occupied);
CREATE INDEX idx_parking_spots_coordinates ON parking_spots (latitude, longitude);
CREATE INDEX idx_vehicle_stays_license_status ON vehicle_stays (license_plate, status);
CREATE INDEX idx_vehicle_stays_sector_exit_time ON vehicle_stays (sector_code, exit_time);
