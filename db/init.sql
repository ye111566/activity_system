-- 校园活动报名与签到管理系统 数据库初始化脚本
-- 适用 MySQL 8.0.19+ / 9.2
-- 执行:
--   mysql --protocol=TCP --host=127.0.0.1 --port=3306 --user=root --default-character-set=utf8mb4 < db/init.sql
-- 脚本每次执行都会重建这几张表 演示数据恢复成初始状态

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

DROP TABLE IF EXISTS notifications;
DROP TABLE IF EXISTS checkin_sessions;
DROP TABLE IF EXISTS signups;
DROP TABLE IF EXISTS activities;
DROP TABLE IF EXISTS users;

CREATE TABLE users (
    user_id     VARCHAR(32) COLLATE utf8mb4_bin NOT NULL,
    password    VARCHAR(64) COLLATE utf8mb4_bin NOT NULL,
    real_name   VARCHAR(50) NOT NULL,
    role        VARCHAR(10) NOT NULL DEFAULT 'student',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id),
    CONSTRAINT chk_users_role CHECK (role IN ('student', 'teacher', 'admin'))
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_bin;

CREATE TABLE activities (
    activity_id INT NOT NULL AUTO_INCREMENT,
    title       VARCHAR(100) NOT NULL,
    category    VARCHAR(20) NOT NULL,
    location    VARCHAR(100) NOT NULL,
    start_time  DATETIME NOT NULL,
    end_time    DATETIME NOT NULL,
    capacity    INT NOT NULL,
    need_apply  TINYINT(1) NOT NULL DEFAULT 0,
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

CREATE TABLE signups (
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
    CONSTRAINT chk_signups_status CHECK (status IN ('signed', 'cancelled', 'pending', 'rejected')),
    CONSTRAINT chk_signups_checkin_status CHECK (checkin_status IS NULL OR checkin_status IN ('present', 'absent')),
    CONSTRAINT chk_signups_checkin_type CHECK (checkin_type IS NULL OR checkin_type IN ('code', 'teacher', 'admin'))
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_bin;

CREATE TABLE checkin_sessions (
    session_id  INT NOT NULL AUTO_INCREMENT,
    activity_id INT NOT NULL,
    code        CHAR(4) NOT NULL,
    start_time  DATETIME NOT NULL,
    end_time    DATETIME NOT NULL,
    create_by   VARCHAR(32) COLLATE utf8mb4_bin NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (session_id),
    KEY idx_sessions_activity (activity_id, end_time),
    CONSTRAINT fk_sessions_activity FOREIGN KEY (activity_id) REFERENCES activities (activity_id) ON DELETE CASCADE,
    CONSTRAINT fk_sessions_user FOREIGN KEY (create_by) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT chk_sessions_time CHECK (start_time < end_time)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_bin;

CREATE TABLE notifications (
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
    CONSTRAINT chk_notifications_category CHECK (category IN ('prepare', 'checkin')),
    CONSTRAINT chk_notifications_type CHECK (type IN ('applied', 'joined', 'approved', 'session', 'checked', 'attendance'))
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_bin;

INSERT INTO users (user_id, password, real_name, role) VALUES
    ('admin', 'admin123', '系统管理员', 'admin'),
    ('t1001', '123456', '王老师', 'teacher'),
    ('t1002', '123456', '李老师', 'teacher'),
    ('20260001', '123456', '张三', 'student'),
    ('20260002', '123456', '李四', 'student'),
    ('20260003', '123456', '王五', 'student')
AS new
ON DUPLICATE KEY UPDATE
    password = new.password,
    real_name = new.real_name,
    role = new.role;

-- 活动时间都基于当前时间计算 这样任何时候导入数据都能演示
-- need_apply=1 表示加入需要老师审核
INSERT INTO activities (activity_id, title, category, location, start_time, end_time,
                        capacity, need_apply, description, create_by) VALUES
    (1, '校园歌手大赛', '文艺', '大学生活动中心',
     DATE_ADD(NOW(), INTERVAL 5 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 5 DAY), INTERVAL 3 HOUR),
     200, 1, '一年一度的校园歌手大赛 决赛现场还有抽奖环节 加入需要申请', 't1001'),
    (2, '春季篮球联赛', '体育', '东区篮球场',
     DATE_ADD(NOW(), INTERVAL 3 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 3 DAY), INTERVAL 4 HOUR),
     60, 0, '各学院混合组队 每队限报八人 比赛采用小组循环赛制', 't1002'),
    (3, '图书馆志愿整理', '志愿', '图书馆三楼',
     DATE_ADD(NOW(), INTERVAL 1 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 1 DAY), INTERVAL 2 HOUR),
     20, 0, '协助馆员整理书架 志愿者可获得志愿服务时长证明', 't1001'),
    (4, '人工智能专题讲座', '讲座', '学术报告厅',
     DATE_ADD(NOW(), INTERVAL 6 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 6 DAY), INTERVAL 2 HOUR),
     2, 0, '计算机学院邀请企业专家介绍大模型的应用与就业方向 已报名两人 名额已满', 't1002'),
    (5, '数字资源使用培训', '讲座', '图书馆报告厅',
     DATE_SUB(NOW(), INTERVAL 30 MINUTE), DATE_ADD(NOW(), INTERVAL 90 MINUTE),
     50, 0, '讲解知网 万方等数据库的检索技巧 现场签到 王老师已经发布了签到', 't1001'),
    (6, '校园摄影展', '文艺', '艺术楼一层',
     DATE_ADD(NOW(), INTERVAL 2 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 2 DAY), INTERVAL 8 HOUR),
     100, 0, '摄影协会年度作品展', 't1002'),
    (7, '校园义诊', '志愿', '校医院门口',
     DATE_SUB(NOW(), INTERVAL 30 MINUTE), DATE_ADD(NOW(), INTERVAL 2 HOUR),
     30, 0, '校医院和医学院联合义诊 现场排队签到 李老师已经发布了签到', 't1002')
AS new
ON DUPLICATE KEY UPDATE
    title = new.title,
    category = new.category,
    location = new.location,
    start_time = new.start_time,
    end_time = new.end_time,
    capacity = new.capacity,
    need_apply = new.need_apply,
    description = new.description,
    create_by = new.create_by;

INSERT INTO signups (signup_id, activity_id, user_id, sign_time, status,
                     checkin_status, checkin_time, checkin_type) VALUES
    (1, 1, '20260001', DATE_SUB(NOW(), INTERVAL 1 DAY), 'signed', NULL, NULL, NULL),
    (2, 1, '20260002', DATE_SUB(NOW(), INTERVAL 1 DAY), 'signed', NULL, NULL, NULL),
    (3, 2, '20260001', DATE_SUB(NOW(), INTERVAL 12 HOUR), 'signed', NULL, NULL, NULL),
    (4, 3, '20260002', DATE_SUB(NOW(), INTERVAL 3 DAY), 'signed', NULL, NULL, NULL),
    (5, 4, '20260001', DATE_SUB(NOW(), INTERVAL 5 HOUR), 'signed', NULL, NULL, NULL),
    (6, 4, '20260002', DATE_SUB(NOW(), INTERVAL 4 HOUR), 'signed', NULL, NULL, NULL),
    (7, 5, '20260001', DATE_SUB(NOW(), INTERVAL 2 DAY), 'signed', NULL, NULL, NULL),
    (8, 5, '20260002', DATE_SUB(NOW(), INTERVAL 2 DAY), 'signed',
        'present', DATE_SUB(NOW(), INTERVAL 5 MINUTE), 'code'),
    (9, 3, '20260001', DATE_SUB(NOW(), INTERVAL 4 DAY), 'cancelled', NULL, NULL, NULL),
    (10, 7, '20260001', DATE_SUB(NOW(), INTERVAL 1 DAY), 'signed', NULL, NULL, NULL),
    (11, 7, '20260003', DATE_SUB(NOW(), INTERVAL 1 DAY), 'signed',
        'present', DATE_SUB(NOW(), INTERVAL 10 MINUTE), 'code'),
    (12, 1, '20260003', DATE_SUB(NOW(), INTERVAL 1 HOUR), 'pending', NULL, NULL, NULL)
AS new
ON DUPLICATE KEY UPDATE
    sign_time = new.sign_time,
    status = new.status,
    checkin_status = new.checkin_status,
    checkin_time = new.checkin_time,
    checkin_type = new.checkin_type;

-- 已经发布的签到 口令和结束时间都可以在老师端看到
INSERT INTO checkin_sessions (session_id, activity_id, code, start_time, end_time, create_by) VALUES
    (1, 5, '1234', DATE_SUB(NOW(), INTERVAL 10 MINUTE), DATE_ADD(NOW(), INTERVAL 30 MINUTE), 't1001'),
    (2, 7, '5678', DATE_SUB(NOW(), INTERVAL 5 MINUTE), DATE_ADD(NOW(), INTERVAL 20 MINUTE), 't1002')
AS new
ON DUPLICATE KEY UPDATE
    activity_id = new.activity_id,
    code = new.code,
    start_time = new.start_time,
    end_time = new.end_time,
    create_by = new.create_by;

-- 演示消息 20260003 申请了校园歌手大赛 这个申请老师还没有处理
INSERT INTO notifications (notification_id, user_id, activity_id, activity_title, type, category,
                           title, content, alert_flag, open_checkin, created_time, delivered_time) VALUES
    (1, '20260001', 5, '数字资源使用培训', 'joined', 'prepare', '加入活动',
        '你加入了活动「数字资源使用培训」', 0, 0, DATE_SUB(NOW(), INTERVAL 2 DAY),
        DATE_SUB(NOW(), INTERVAL 2 DAY)),
    (2, '20260001', 5, '数字资源使用培训', 'session', 'checkin', '签到开始',
        '活动「数字资源使用培训」开始签到了，口令 1234，请在 17:00 前签到', 0, 1,
        DATE_SUB(NOW(), INTERVAL 10 MINUTE), DATE_SUB(NOW(), INTERVAL 9 MINUTE)),
    (3, '20260001', 7, '校园义诊', 'joined', 'prepare', '加入活动',
        '你加入了活动「校园义诊」', 0, 0, DATE_SUB(NOW(), INTERVAL 1 DAY),
        DATE_SUB(NOW(), INTERVAL 1 DAY)),
    (4, '20260003', 1, '校园歌手大赛', 'applied', 'prepare', '申请已提交',
        '你申请加入活动「校园歌手大赛」，等待老师审核', 0, 0,
        DATE_SUB(NOW(), INTERVAL 1 HOUR), NULL),
    (5, '20260003', 7, '校园义诊', 'joined', 'prepare', '加入活动',
        '你加入了活动「校园义诊」', 0, 0, DATE_SUB(NOW(), INTERVAL 1 DAY),
        DATE_SUB(NOW(), INTERVAL 1 DAY))
AS new
ON DUPLICATE KEY UPDATE
    user_id = new.user_id,
    activity_id = new.activity_id,
    activity_title = new.activity_title,
    type = new.type,
    category = new.category,
    title = new.title,
    content = new.content,
    alert_flag = new.alert_flag,
    open_checkin = new.open_checkin,
    created_time = new.created_time,
    delivered_time = new.delivered_time;
