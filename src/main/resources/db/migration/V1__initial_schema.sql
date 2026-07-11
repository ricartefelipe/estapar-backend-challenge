CREATE TABLE schema_version_marker (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    description VARCHAR(120) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO schema_version_marker (description) VALUES ('initial schema');
