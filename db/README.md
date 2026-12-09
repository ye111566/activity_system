# 数据库说明

## 版本

- MySQL 9.2.0
- 驱动 com.mysql:mysql-connector-j:9.2.0
- 字符集 utf8mb4 排序规则 utf8mb4_bin 用户名区分大小写

用 run.bat 启动时 脚本会在项目目录的 `.mysql` 下初始化一个 MySQL 实例 端口 3308 并自动执行 init.sql 不用手动建库
每次启动都会把演示数据恢复成初始值
下面的步骤是手动使用本机已有 MySQL 的情况

## 初始化

1. 先启动 MySQL 服务
2. 用管理员账号执行脚本

```bat
mysql --protocol=TCP --host=127.0.0.1 --port=3306 --user=root --default-character-set=utf8mb4 < db/init.sql
```

3. 检查连接

```bat
mysql --protocol=TCP --host=127.0.0.1 --port=3306 --user=activity_app --password=ActivityApp2026 -e "USE activity_system; SELECT COUNT(*) FROM activities;"
```

脚本会创建数据库 activity_system 和应用账号 activity_app 密码 ActivityApp2026
应用账号只有这个库的增删改查权限 不会影响其它库

## 表

```
users(username, password, real_name, role, phone, create_time)
activities(activity_id, title, category, location, start_time, end_time,
           sign_start, sign_end, capacity, sign_code, description, status,
           create_by, create_time)
signups(signup_id, activity_id, username, sign_time, status,
        checkin_time, checkin_type)
```

- signups(activity_id, username) 建了唯一索引 同一个人不能重复报名同一个活动
- 取消报名改的是 status 字段 数据不会删除 方便后台看记录
- 活动取消只改 activities.status 报名记录保留

## 演示账号

| 账号 | 密码 | 角色 |
| --- | --- | --- |
| admin | admin123 | 管理员 |
| 20260001 | 123456 | 学生 张三 |
| 20260002 | 123456 | 学生 李四 |
| 20260003 | 123456 | 学生 王五 |

演示数据里的活动时间都用 NOW() 算出来 所以什么时候导库都能直接用
数字资源使用培训这个活动正在进行中 用 20260001 登录可以测试输码签到 签到码 998877
人工智能专题讲座只有 2 个名额 并且已经被张三李四报满 用来测试名额限制
校园摄影展是已取消状态

## 连接配置

应用从环境变量读取配置 run.bat 会把 ACTIVITY_DB_* 指向 3308 的项目实例 下面是自己部署时用的

```bat
set "ACTIVITY_DB_URL=jdbc:mysql://127.0.0.1:3306/activity_system?useUnicode=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
set "ACTIVITY_DB_USER=activity_app"
set "ACTIVITY_DB_PASSWORD=ActivityApp2026"
```

改端口或者密码的时候 init.sql 和上面的变量要一起改

## 说明

密码是明文存的 只是课程演示用 真实项目应该加盐哈希以后再存
连接是每次请求新建 没有引入连接池 数据量小的时候够用
