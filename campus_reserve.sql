CREATE DATABASE IF NOT EXISTS campus_reserve DEFAULT CHARSET utf8mb4;
USE campus_reserve;

CREATE TABLE IF NOT EXISTS users (
    username VARCHAR(50) PRIMARY KEY,
    password VARCHAR(50) NOT NULL,
    role VARCHAR(20) NOT NULL,
    register_time VARCHAR(50)
);

CREATE TABLE IF NOT EXISTS resources (
    id VARCHAR(50) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    type VARCHAR(50),
    status VARCHAR(20),
    location VARCHAR(100),
    description VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS reserve_record (
    record_id VARCHAR(50) PRIMARY KEY,
    resource_id VARCHAR(50) NOT NULL,
    applicant_username VARCHAR(50) NOT NULL,
    apply_time DATETIME,
    reserve_start_time DATETIME,
    reserve_end_time DATETIME,
    status VARCHAR(20),
    remark VARCHAR(255),
    reject_reason VARCHAR(255),
    audit_time DATETIME
);


