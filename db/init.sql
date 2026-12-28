-- 校园活动报名与签到管理系统 数据库结构脚本
-- 适用 MySQL 8.0.19+ / 9.2
-- 执行:
--   mysql --protocol=TCP --host=127.0.0.1 --port=3306 --user=root --default-character-set=utf8mb4 < db/init.sql
-- 这个脚本只建库 建表 补字段 不再插入任何演示数据
-- 重复执行不会删除已有数据 只会补上缺少的表和字段

CREATE DATABASE IF NOT EXISTS activity_system
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_bin;

CREATE USER IF NOT EXISTS 'activity_app'@'127.0.0.1' IDENTIFIED BY 'ActivityApp2026';
ALTER USER 'activity_app'@'127.0.0.1' IDENTIFIED BY 'ActivityApp2026';
CREATE USER IF NOT EXISTS 'activity_app'@'localhost' IDENTIFIED BY 'ActivityApp2026';
ALTER USER 'activity_app'@'localhost' IDENTIFIED BY 'ActivityApp2026';
GRANT SELECT, INSERT, UPDATE, DELETE ON activity_system.* TO 'activity_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE, DELETE ON activity_system.* TO 'activity_app'@'localhost';

USE activity_system;

CREATE TABLE IF NOT EXISTS users (
    user_id     VARCHAR(32) COLLATE utf8mb4_bin NOT NULL,
    password    VARCHAR(64) COLLATE utf8mb4_bin NOT NULL,
    real_name   VARCHAR(50) NOT NULL,
    role        VARCHAR(10) NOT NULL DEFAULT 'student',
    allow_pull  TINYINT(1) NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id),
    CONSTRAINT chk_users_role CHECK (role IN ('student', 'teacher', 'admin'))
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_bin;

CREATE TABLE IF NOT EXISTS activities (
    activity_id INT NOT NULL AUTO_INCREMENT,
    title       VARCHAR(100) NOT NULL,
    category    VARCHAR(20) NOT NULL,
    location    VARCHAR(100) NOT NULL,
    start_time  DATETIME NOT NULL,
    end_time    DATETIME NOT NULL,
    capacity    INT NOT NULL,
    need_apply  TINYINT(1) NOT NULL DEFAULT 0,
    start_reminded TINYINT(1) NOT NULL DEFAULT 0,
    description VARCHAR(500) NOT NULL DEFAULT '',
    create_by   VARCHAR(32) COLLATE utf8mb4_bin NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (activity_id),
    KEY idx_activities_teacher (create_by),
    KEY idx_activities_start (start_time),
    CONSTRAINT fk_activities_user FOREIGN KEY (create_by) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT chk_activities_capacity CHECK (capacity > 0),
    CONSTRAINT chk_activities_time CHECK (start_time < end_time)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_bin;

CREATE TABLE IF NOT EXISTS signups (
    signup_id      INT NOT NULL AUTO_INCREMENT,
    activity_id    INT NOT NULL,
    user_id        VARCHAR(32) COLLATE utf8mb4_bin NOT NULL,
    sign_time      DATETIME NOT NULL,
    status         VARCHAR(20) NOT NULL DEFAULT 'signed',
    checkin_status VARCHAR(10) DEFAULT NULL,
    checkin_time   DATETIME DEFAULT NULL,
    checkin_type   VARCHAR(10) DEFAULT NULL,
    PRIMARY KEY (signup_id),
    UNIQUE KEY uk_signups_activity_user (activity_id, user_id),
    KEY idx_signups_user (user_id),
    CONSTRAINT fk_signups_activity FOREIGN KEY (activity_id) REFERENCES activities (activity_id) ON DELETE CASCADE,
    CONSTRAINT fk_signups_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT chk_signups_checkin_status CHECK (checkin_status IS NULL OR checkin_status IN ('present', 'absent'))
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_bin;

CREATE TABLE IF NOT EXISTS checkin_sessions (
    session_id  INT NOT NULL AUTO_INCREMENT,
    activity_id INT NOT NULL,
    code        CHAR(4) NOT NULL,
    start_time  DATETIME NOT NULL,
    end_time    DATETIME NOT NULL,
    create_by   VARCHAR(32) COLLATE utf8mb4_bin NOT NULL,
    closed      TINYINT(1) NOT NULL DEFAULT 0,
    end_reminded TINYINT(1) NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (session_id),
    KEY idx_sessions_activity (activity_id, end_time),
    CONSTRAINT fk_sessions_activity FOREIGN KEY (activity_id) REFERENCES activities (activity_id) ON DELETE CASCADE,
    CONSTRAINT fk_sessions_user FOREIGN KEY (create_by) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT chk_sessions_time CHECK (start_time < end_time)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_bin;

CREATE TABLE IF NOT EXISTS notifications (
    notification_id INT NOT NULL AUTO_INCREMENT,
    user_id         VARCHAR(32) COLLATE utf8mb4_bin NOT NULL,
    activity_id     INT DEFAULT NULL,
    activity_title  VARCHAR(100) DEFAULT NULL,
    type            VARCHAR(20) NOT NULL,
    category        VARCHAR(10) NOT NULL,
    title           VARCHAR(100) NOT NULL,
    content         VARCHAR(500) NOT NULL,
    alert_flag      TINYINT(1) NOT NULL DEFAULT 0,
    open_checkin    TINYINT(1) NOT NULL DEFAULT 0,
    created_time    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    delivered_time  DATETIME DEFAULT NULL,
    PRIMARY KEY (notification_id),
    KEY idx_notifications_user (user_id, created_time),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_notifications_activity FOREIGN KEY (activity_id) REFERENCES activities (activity_id) ON DELETE SET NULL,
    CONSTRAINT chk_notifications_category CHECK (category IN ('prepare', 'checkin'))
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_bin;

-- 老数据库升级 只补字段 不删数据
DROP PROCEDURE IF EXISTS add_column_if_missing;
DROP PROCEDURE IF EXISTS drop_constraint_if_exists;

DELIMITER //
CREATE PROCEDURE add_column_if_missing(IN tbl VARCHAR(64), IN col VARCHAR(64),
                                       IN ddl_text VARCHAR(500))
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = tbl
                   AND COLUMN_NAME = col) THEN
        SET @sql_text = CONCAT('ALTER TABLE `', tbl, '` ADD COLUMN ', ddl_text);
        PREPARE stmt FROM @sql_text;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END //

CREATE PROCEDURE drop_constraint_if_exists(IN tbl VARCHAR(64), IN cons VARCHAR(64))
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.TABLE_CONSTRAINTS
               WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = tbl
               AND CONSTRAINT_NAME = cons AND CONSTRAINT_TYPE = 'CHECK') THEN
        SET @sql_text = CONCAT('ALTER TABLE `', tbl, '` DROP CHECK `', cons, '`');
        PREPARE stmt FROM @sql_text;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END //
DELIMITER ;

CALL add_column_if_missing('users', 'allow_pull',
    'allow_pull TINYINT(1) NOT NULL DEFAULT 0');
CALL add_column_if_missing('activities', 'need_apply',
    'need_apply TINYINT(1) NOT NULL DEFAULT 0');
CALL add_column_if_missing('activities', 'start_reminded',
    'start_reminded TINYINT(1) NOT NULL DEFAULT 0');
CALL add_column_if_missing('checkin_sessions', 'closed',
    'closed TINYINT(1) NOT NULL DEFAULT 0');
CALL add_column_if_missing('checkin_sessions', 'end_reminded',
    'end_reminded TINYINT(1) NOT NULL DEFAULT 0');

CALL drop_constraint_if_exists('signups', 'chk_signups_status');
CALL drop_constraint_if_exists('signups', 'chk_signups_checkin_type');
CALL drop_constraint_if_exists('notifications', 'chk_notifications_type');

DROP PROCEDURE add_column_if_missing;
DROP PROCEDURE drop_constraint_if_exists;

-- 只保留一个管理员入口 已有管理员不会被覆盖
INSERT IGNORE INTO users (user_id, password, real_name, role, allow_pull)
VALUES ('admin', 'admin123', '系统管理员', 'admin', 0);
