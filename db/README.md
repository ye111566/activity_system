# 数据库说明

## 版本

- MySQL 9.2.0
- 驱动 com.mysql:mysql-connector-j:9.2.0
- 字符集 utf8mb4 排序规则 utf8mb4_bin 用户ID区分大小写

用 run.bat 启动时 脚本会在项目目录的 `.mysql` 下初始化一个 MySQL 实例 端口 3308 并自动执行 init.sql 不用手动建库
每次启动只检查表结构 不会清空已有数据 下面的步骤是手动使用本机已有 MySQL 的情况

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
脚本可以重复执行 不会删表也不会删数据 只会创建缺少的表 补缺少的字段
第一次执行完只有一个管理员账号 没有任何学生 老师 活动 报名 消息测试数据

## 表

```
users(user_id, password, real_name, role, allow_pull, create_time)
activities(activity_id, title, category, location, start_time, end_time,
           capacity, need_apply, description, create_by, create_time)
signups(signup_id, activity_id, user_id, sign_time, status,
        checkin_status, checkin_time, checkin_type)
checkin_sessions(session_id, activity_id, code, start_time, end_time,
                 create_by, closed, create_time)
notifications(notification_id, user_id, activity_id, activity_title, type, category,
              title, content, alert_flag, open_checkin, created_time, delivered_time)
```

- role 的值是 student teacher admin
- user_id 是登录用的用户ID 不能改 显示用的昵称是 real_name 学生和老师可以自己改
- allow_pull 是学生允不允许被老师直接拉进活动 默认 0 关闭
- activities 没有报名截止字段 开始时间之前算报名阶段 开始到结束算进行阶段 结束以后算结束阶段
- need_apply 是 1 表示加入需要老师审核 申请状态是 pending 通过以后才是 signed
- signups(activity_id, user_id) 有唯一索引 同一个人不能重复报名同一个活动
- status 是 pending 申请中 signed 已报名 cancelled 已取消 rejected 已拒绝
- checkin_status 是 present 已签到 absent 缺勤 null 没签
- checkin_type 是 code 学生输口令 teacher 老师修改 admin 管理员修改 system 签到结束自动缺勤
- closed 是 1 表示这个签到到点处理过了 不会再重复标缺勤
- signups 和 checkin_sessions 都跟着活动级联删除 删除老师账号会级联删掉他发布的活动
- notifications 的学生和老师消息都在这张表 跟着用户账号级联删除 活动删了 activity_id 变成 null 消息本身还在
- alert_flag 是 1 的通知会弹 alert delivered_time 是 null 表示还没弹 可以离线等下次登录
- open_checkin 是 1 的 alert 会打开对应活动的签到页面
- 活动删除是直接删除 没有软删除字段

## 初始账号

| 用户ID | 密码 | 角色 |
| --- | --- | --- |
| admin | admin123 | 管理员 |

没有其它测试账号和活动 用 admin 登录以后自己创建老师账号 或者让学生自己注册
重复执行 init.sql 不会重新插入已有账号 也不会改已有管理员密码

## 连接配置

run.bat 会把 ACTIVITY_DB_* 指向 3308 的项目实例 下面是自己部署时用的

```bat
set "ACTIVITY_DB_URL=jdbc:mysql://127.0.0.1:3306/activity_system?useUnicode=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
set "ACTIVITY_DB_USER=activity_app"
set "ACTIVITY_DB_PASSWORD=ActivityApp2026"
```

改端口或者密码的时候 init.sql 和上面的变量要一起改

## 说明

密码是明文存的 只是课程演示用 真实项目应该加盐哈希以后再存
连接是每次请求新建 没有引入连接池 数据量小的时候够用
