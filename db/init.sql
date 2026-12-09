-- 校园活动报名与签到管理系统 数据库初始化脚本
-- 适用 MySQL 8.0.19+ / 9.2
-- 执行:
--   mysql --protocol=TCP --host=127.0.0.1 --port=3306 --user=root --default-character-set=utf8mb4 < db/init.sql
-- 脚本可以重复执行 重复执行会把演示数据恢复成初始值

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
    username    VARCHAR(32) COLLATE utf8mb4_bin NOT NULL,
    password    VARCHAR(64) COLLATE utf8mb4_bin NOT NULL,
    real_name   VARCHAR(50) NOT NULL,
    role        VARCHAR(10) NOT NULL DEFAULT 'student',
    phone       VARCHAR(20) DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (username),
    CONSTRAINT chk_users_role CHECK (role IN ('student', 'admin'))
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
    sign_start  DATETIME NOT NULL,
    sign_end    DATETIME NOT NULL,
    capacity    INT NOT NULL,
    sign_code   VARCHAR(10) NOT NULL,
    description VARCHAR(500) NOT NULL DEFAULT '',
    status      VARCHAR(20) NOT NULL DEFAULT 'published',
    create_by   VARCHAR(32) NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (activity_id),
    KEY idx_activities_start (start_time),
    CONSTRAINT fk_activities_user FOREIGN KEY (create_by) REFERENCES users (username),
    CONSTRAINT chk_activities_capacity CHECK (capacity > 0),
    CONSTRAINT chk_activities_time CHECK (start_time < end_time AND sign_start <= sign_end AND sign_end <= start_time),
    CONSTRAINT chk_activities_status CHECK (status IN ('published', 'cancelled'))
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_bin;

CREATE TABLE IF NOT EXISTS signups (
    signup_id    INT NOT NULL AUTO_INCREMENT,
    activity_id  INT NOT NULL,
    username     VARCHAR(32) COLLATE utf8mb4_bin NOT NULL,
    sign_time    DATETIME NOT NULL,
    status       VARCHAR(20) NOT NULL DEFAULT 'signed',
    checkin_time DATETIME DEFAULT NULL,
    checkin_type VARCHAR(10) DEFAULT NULL,
    PRIMARY KEY (signup_id),
    UNIQUE KEY uk_signups_activity_user (activity_id, username),
    KEY idx_signups_username (username),
    CONSTRAINT fk_signups_activity FOREIGN KEY (activity_id) REFERENCES activities (activity_id),
    CONSTRAINT fk_signups_user FOREIGN KEY (username) REFERENCES users (username),
    CONSTRAINT chk_signups_status CHECK (status IN ('signed', 'cancelled')),
    CONSTRAINT chk_signups_checkin_type CHECK (checkin_type IS NULL OR checkin_type IN ('code', 'admin'))
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_bin;

INSERT INTO users (username, password, real_name, role, phone) VALUES
    ('admin', 'admin123', '系统管理员', 'admin', '13800000000'),
    ('20260001', '123456', '张三', 'student', '13800000001'),
    ('20260002', '123456', '李四', 'student', '13800000002'),
    ('20260003', '123456', '王五', 'student', '13800000003')
AS new
ON DUPLICATE KEY UPDATE
    password = new.password,
    real_name = new.real_name,
    role = new.role,
    phone = new.phone;

-- 活动时间都基于当前时间计算 这样任何时候导入数据都能演示
INSERT INTO activities (activity_id, title, category, location, start_time, end_time,
                        sign_start, sign_end, capacity, sign_code, description, status, create_by) VALUES
    (1, '校园歌手大赛', '文艺', '大学生活动中心',
     DATE_ADD(NOW(), INTERVAL 5 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 5 DAY), INTERVAL 3 HOUR),
     DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_ADD(NOW(), INTERVAL 3 DAY),
     200, '246810', '一年一度的校园歌手大赛 决赛现场还有抽奖环节', 'published', 'admin'),
    (2, '春季篮球联赛', '体育', '东区篮球场',
     DATE_ADD(NOW(), INTERVAL 3 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 3 DAY), INTERVAL 4 HOUR),
     DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 2 DAY),
     60, '135790', '各学院混合组队 每队限报八人 比赛采用小组循环赛制', 'published', 'admin'),
    (3, '图书馆志愿整理', '志愿', '图书馆三楼',
     DATE_ADD(NOW(), INTERVAL 1 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 1 DAY), INTERVAL 2 HOUR),
     DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY),
     20, '112233', '协助馆员整理书架 志愿者可获得志愿服务时长证明', 'published', 'admin'),
    (4, '人工智能专题讲座', '讲座', '学术报告厅',
     DATE_ADD(NOW(), INTERVAL 6 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 6 DAY), INTERVAL 2 HOUR),
     DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 4 DAY),
     2, '445566', '计算机学院邀请企业专家介绍大模型的应用与就业方向 已报名两人 名额已满', 'published', 'admin'),
    (5, '数字资源使用培训', '讲座', '图书馆报告厅',
     DATE_SUB(NOW(), INTERVAL 30 MINUTE), DATE_ADD(NOW(), INTERVAL 90 MINUTE),
     DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 1 HOUR),
     50, '998877', '讲解知网 万方等数据库的检索技巧 现场签到 可以扫码也可以输签到码', 'published', 'admin'),
    (6, '校园摄影展', '文艺', '艺术楼一层',
     DATE_ADD(NOW(), INTERVAL 2 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 2 DAY), INTERVAL 8 HOUR),
     DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY),
     100, '667788', '摄影协会年度作品展 因场地调整活动取消', 'cancelled', 'admin')
AS new
ON DUPLICATE KEY UPDATE
    title = new.title,
    category = new.category,
    location = new.location,
    start_time = new.start_time,
    end_time = new.end_time,
    sign_start = new.sign_start,
    sign_end = new.sign_end,
    capacity = new.capacity,
    sign_code = new.sign_code,
    description = new.description,
    status = new.status;

INSERT INTO signups (signup_id, activity_id, username, sign_time, status, checkin_time, checkin_type) VALUES
    (1, 1, '20260001', DATE_SUB(NOW(), INTERVAL 1 DAY), 'signed', NULL, NULL),
    (2, 1, '20260002', DATE_SUB(NOW(), INTERVAL 1 DAY), 'signed', NULL, NULL),
    (3, 2, '20260001', DATE_SUB(NOW(), INTERVAL 12 HOUR), 'signed', NULL, NULL),
    (4, 3, '20260002', DATE_SUB(NOW(), INTERVAL 3 DAY), 'signed', NULL, NULL),
    (5, 4, '20260001', DATE_SUB(NOW(), INTERVAL 5 HOUR), 'signed', NULL, NULL),
    (6, 4, '20260002', DATE_SUB(NOW(), INTERVAL 4 HOUR), 'signed', NULL, NULL),
    (7, 5, '20260001', DATE_SUB(NOW(), INTERVAL 2 DAY), 'signed', NULL, NULL),
    (8, 5, '20260002', DATE_SUB(NOW(), INTERVAL 2 DAY), 'signed',
        DATE_SUB(NOW(), INTERVAL 5 MINUTE), 'code'),
    (9, 3, '20260001', DATE_SUB(NOW(), INTERVAL 4 DAY), 'cancelled', NULL, NULL)
AS new
ON DUPLICATE KEY UPDATE
    sign_time = new.sign_time,
    status = new.status,
    checkin_time = new.checkin_time,
    checkin_type = new.checkin_type;
