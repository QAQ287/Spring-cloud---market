-- Test database initialization script

-- Role table
CREATE TABLE IF NOT EXISTS t_sys_role (
    id BIGINT PRIMARY KEY,
    role_name VARCHAR(100),
    role_code VARCHAR(100),
    role_key VARCHAR(100),
    sort INT DEFAULT 0,
    status INT DEFAULT 1,
    remark VARCHAR(500),
    create_time TIMESTAMP,
    update_time TIMESTAMP,
    create_by VARCHAR(100),
    update_by VARCHAR(100),
    deleted INT DEFAULT 0
);

-- Permission table
CREATE TABLE IF NOT EXISTS t_sys_permission (
    id BIGINT PRIMARY KEY,
    parent_id BIGINT DEFAULT 0,
    permission_name VARCHAR(100),
    permission_code VARCHAR(100),
    type INT DEFAULT 1,
    sort INT DEFAULT 0,
    status INT DEFAULT 1,
    remark VARCHAR(500),
    create_time TIMESTAMP,
    update_time TIMESTAMP,
    create_by VARCHAR(100),
    update_by VARCHAR(100),
    deleted INT DEFAULT 0
);

-- Role-Permission relation table
CREATE TABLE IF NOT EXISTS t_sys_role_permission (
    id BIGINT PRIMARY KEY,
    role_id BIGINT,
    permission_id BIGINT,
    create_time TIMESTAMP,
    update_time TIMESTAMP,
    create_by VARCHAR(100),
    update_by VARCHAR(100),
    deleted INT DEFAULT 0
);

-- User-Role relation table
CREATE TABLE IF NOT EXISTS t_sys_user_role (
    id BIGINT PRIMARY KEY,
    user_id BIGINT,
    role_id BIGINT,
    create_time TIMESTAMP,
    update_time TIMESTAMP,
    create_by VARCHAR(100),
    update_by VARCHAR(100),
    deleted INT DEFAULT 0
);

-- System config table
CREATE TABLE IF NOT EXISTS t_sys_config (
    id BIGINT PRIMARY KEY,
    config_key VARCHAR(200),
    config_value VARCHAR(2000),
    config_name VARCHAR(100),
    config_type VARCHAR(50),
    remark VARCHAR(500),
    create_time TIMESTAMP,
    update_time TIMESTAMP,
    create_by VARCHAR(100),
    update_by VARCHAR(100),
    deleted INT DEFAULT 0
);

-- Alert rule table
CREATE TABLE IF NOT EXISTS t_alert_rule (
    id BIGINT PRIMARY KEY,
    rule_name VARCHAR(200),
    metric_name VARCHAR(100),
    condition VARCHAR(20),
    threshold DOUBLE,
    severity VARCHAR(20),
    notification_channels VARCHAR(200),
    receivers VARCHAR(500),
    status INT DEFAULT 1,
    create_time TIMESTAMP,
    update_time TIMESTAMP,
    create_by VARCHAR(100),
    update_by VARCHAR(100),
    deleted INT DEFAULT 0
);

-- Alert record table
CREATE TABLE IF NOT EXISTS t_alert_record (
    id BIGINT PRIMARY KEY,
    rule_id BIGINT,
    rule_name VARCHAR(200),
    metric_name VARCHAR(100),
    current_value DOUBLE,
    threshold DOUBLE,
    condition VARCHAR(20),
    severity VARCHAR(20),
    message VARCHAR(1000),
    status INT DEFAULT 0,
    trigger_time TIMESTAMP,
    resolve_time TIMESTAMP,
    handler VARCHAR(100),
    remark VARCHAR(500),
    create_time TIMESTAMP,
    update_time TIMESTAMP,
    create_by VARCHAR(100),
    update_by VARCHAR(100),
    deleted INT DEFAULT 0
);

-- Insert test data (MERGE to avoid duplicate key errors when contexts are reused)
MERGE INTO t_sys_role (id, role_name, role_code, role_key, sort, status, remark, create_time, update_time, deleted) KEY(id) VALUES
    (1, 'Super Admin', 'admin', 'admin', 1, 1, 'System Super Admin', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0),
    (2, 'Operator', 'operator', 'operator', 2, 1, 'Operator Role', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);
