-- Nâng cấp database hiện có cho Admin quản trị tài khoản.
-- Không DROP bảng, không xóa dữ liệu, không đổi quyền hay mở khóa tài khoản có sẵn.
-- Có thể chạy lại. Hỗ trợ MySQL/MariaDB thông qua INFORMATION_SCHEMA.
USE fashion_shop;

SET @admin_upgrade_sql = (
    SELECT IF(COUNT(*) = 0,
        'ALTER TABLE users ADD COLUMN locked TINYINT(1) NOT NULL DEFAULT 0',
        'SELECT 1')
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'locked'
);
PREPARE admin_upgrade_stmt FROM @admin_upgrade_sql;
EXECUTE admin_upgrade_stmt;
DEALLOCATE PREPARE admin_upgrade_stmt;

SET @admin_upgrade_sql = (
    SELECT IF(COUNT(*) = 0,
        'ALTER TABLE users ADD COLUMN session_version BIGINT NOT NULL DEFAULT 0',
        'SELECT 1')
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'session_version'
);
PREPARE admin_upgrade_stmt FROM @admin_upgrade_sql;
EXECUTE admin_upgrade_stmt;
DEALLOCATE PREPARE admin_upgrade_stmt;

CREATE TABLE IF NOT EXISTS admin_activity_logs (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    actor_id BIGINT NOT NULL,
    actor_username VARCHAR(50) NOT NULL,
    target_id BIGINT NOT NULL,
    target_username VARCHAR(50) NOT NULL,
    action VARCHAR(30) NOT NULL,
    before_value VARCHAR(30) NOT NULL,
    after_value VARCHAR(30) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_admin_activity_created (created_at, id)
) ENGINE=InnoDB;
