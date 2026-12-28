# 校园活动报名与签到管理系统

一个 Java Web 课程项目 支持学生 老师 管理员三种账号
学生报名活动 老师发布和管理活动 发布签到 管理员管理账号和考勤

项目只用 Servlet + JDBC 手写 没有用 Spring MyBatis jQuery 之类的框架
前端是原生 HTML/CSS/JS 用 fetch 调接口 数据库用 MySQL 打包用 Maven 部署在 Tomcat 9 上

## 1 功能

### 学生

- 注册 登录 退出
- 活动列表 可以按名称搜索 按状态筛选 整张活动卡片都能点进详情 卡片上显示活动ID
- 活动分报名 进行 结束三个阶段
- 报名阶段可以加入和退出 需要审核的活动提交申请以后等老师处理
- 进行阶段只能签到 不能加入也不能退出
- 活动结束以后只能看报名和签到结果
- 我的报名 查看报名和签到状态
- 活动详情显示活动ID 和 已经加入的参与人
- 账户设置里可以改昵称 改密码 控制允不允许老师把自己拉进活动
- 老师发布签到以后 打开的页面会在 5 秒内弹窗提示
- 活动开始前30分钟 会提醒已经报名的学生 消息中心也有记录
- 签到结束前5分钟 会提醒还没签到的学生 弹窗会打开签到页面
- 老师通过申请 发布签到 把签到改成缺勤 拒绝申请 的时候 在线页面会 alert 提醒
- 如果当时不在线 下次登录会按时间顺序把没弹过的 alert 补弹出来
- 签到相关的 alert 会新开标签页并切到对应活动的签到位置
- 消息中心按时间显示申请 加入 审核 签到和签到状态修改记录 支持分类 排序和搜索
- 签到结束后还没签到的人会被记成缺勤 也会收到 alert
- 在我的报名或者活动详情输入 4 位数字口令签到

### 老师

- 注册 登录 退出
- 账户设置里可以改昵称 改密码 创建活动 可以设置加入方式是直接报名还是需要老师审核
- 报名阶段可以修改活动 删除活动 编辑名单 加人 移除 审核申请
- 活动开始以后活动和名单都锁定 不能再改
- 只有活动进行中才能发布签到 可以选随机 4 位数字口令或者固定 4 位数字口令
- 发布签到的时候可以设置持续时间 到时间自动结束 超过活动结束时间也会结束
- 查看签到名单 能看到谁签到了 随时可以把学生改成签到或者缺勤
- 有人申请加入的时候会弹 alert 提示是谁申请的
- 有学生申请加入时 老师端弹的窗口带「打开名单审批」按钮 可以直接打开对应活动的名单去通过或者拒绝
- 老师把一个学生移出活动时 学生会收到在线或者离线 alert 消息中心也有记录
- 老师强制把学生改成签到或者缺勤 学生都会收到 alert 改成缺勤的 alert 还会打开签到页面
- 消息中心显示谁申请 谁加入 谁退出 你通过了谁 你拒绝了谁 谁签到成功和当前签到人数
- 活动结束以后也能改签到状态

### 管理员

- 创建 删除学生和老师账号
- 修改学生和老师账号的密码 昵称
- 删除任意活动
- 强制修改某个学生在某个活动的签到状态 可以改成签到或者缺勤
- 活动列表显示活动ID

### 注册

注册只要用户ID 密码 选学生或者老师
注册以后昵称默认就是用户ID 学生和老师可以自己改
管理员账号不开放注册 也不允许被删除

### 用户ID和昵称

- 用户ID是登录用的 注册 登录 管理员建账号都用它 建好以后不能改
- 昵称是页面上显示的名字 数据库里是 real_name 学生和老师可以在账户设置里自己改
- 管理员可以改学生和老师的昵称 但是不能改用户ID和角色

## 2 环境

| 项目 | 版本 |
| --- | --- |
| JDK | 11 以上 |
| Web 容器 | Tomcat 9.0.x |
| Web 规范 | Servlet 4.0 javax.servlet |
| 构建 | Maven 3.8 以上 |
| 数据库 | MySQL 8.0.19 以上 开发时用的 9.2.0 |
| JDBC 驱动 | mysql-connector-j 9.2.0 |
| 前端 | 原生 HTML CSS JavaScript |

没有引入 JSON 库 接口返回的 JSON 是在 `Json` 类里拼字符串的
没有引入连接池 每次请求直接 `DriverManager.getConnection`
学生端的通知是页面每 5 秒轮询一次接口 加上数据库里的离线消息队列实现的 没有用 WebSocket
服务端用事务保证同一个 alert 只会被一个标签页领走

## 3 目录

```text
activity_system/
├─ pom.xml
├─ run.bat                      一键启动 MySQL 打包 部署 Tomcat
├─ db/
│  ├─ init.sql                  建表 补字段 不插入测试数据
│  └─ README.md                 数据库说明
├─ src/main/java/edu/activity/
│  ├─ controller/
│  │  ├─ LoginServlet.java
│  │  ├─ RegisterServlet.java
│  │  ├─ LogoutServlet.java
│  │  ├─ MeServlet.java
│  │  ├─ ActivityServlet.java          学生活动列表和详情
│  │  ├─ SignupServlet.java            学生报名 申请 退出 我的报名
│  │  ├─ CheckinServlet.java           学生口令签到
│  │  ├─ NotificationServlet.java      学生消息列表
│  │  ├─ PendingNotificationServlet.java 学生领取没弹过的alert
│  │  ├─ ProfileServlet.java           学生老师账户设置 昵称 密码 被拉入开关
│  │  ├─ TeacherActivityServlet.java   老师活动增删改查
│  │  ├─ TeacherCheckinServlet.java    老师发布签到
│  │  ├─ TeacherSignupServlet.java     老师名单 审核 改签到状态
│  │  ├─ TeacherStudentServlet.java    老师加人时查学生
│  │  ├─ TeacherNotificationServlet.java 老师消息列表
│  │  ├─ TeacherPendingNotificationServlet.java 老师领取没弹过的alert
│  │  ├─ CheckinCloseListener.java     定时把过期签到标缺勤和发提醒
│  │  ├─ AdminUserServlet.java         管理员账号管理
│  │  ├─ AdminActivityServlet.java     管理员删除活动
│  │  ├─ AdminSignupServlet.java       管理员强制改签到状态
│  │  └─ ApiServlet.java               登录和角色判断
│  ├─ service/
│  ├─ dao/
│  ├─ model/
│  └─ util/
└─ src/main/webapp/
   ├─ index.html                登录
   ├─ register.html             注册
   ├─ activities.html           学生活动列表
   ├─ activity.html             学生活动详情 报名 申请 签到
   ├─ my.html                   学生我的报名 签到按钮
   ├─ messages.html             学生消息中心
   ├─ teacher.html              老师端
   ├─ teacher-messages.html     老师消息中心
   ├─ settings.html             学生老师账户设置
   ├─ admin.html                管理员端
   ├─ css/style.css
   └─ js/
```

## 4 数据库设计

### 4.1 表

`users` 三种账号都放在这里

```sql
user_id     varchar(32) 主键 学号 工号或者管理员ID
password    varchar(64) 密码 演示项目明文存的
real_name   varchar(50) 昵称
role        varchar(10) student teacher admin
allow_pull  tinyint(1)  学生允不允许被老师直接拉进活动 默认0
create_time datetime
```

`activities` 活动

```sql
activity_id int 自增主键
title       varchar(100) 活动名称
category    varchar(20)  类型
location    varchar(100) 地点
start_time  datetime     活动开始 也是报名阶段和进行阶段的分界
end_time    datetime     活动结束 之后是结束阶段
capacity    int          人数上限
need_apply  tinyint(1)   1 表示加入需要老师审核
start_reminded tinyint(1) 活动开始提醒发过就是1
description varchar(500) 简介
create_by   varchar(32)  发布的老师
create_time datetime
```

`signups` 报名和考勤

```sql
signup_id      int 自增主键
activity_id    int 活动id
user_id        varchar(32) 学生用户ID
sign_time      datetime 报名时间
status         varchar(20) pending 申请中 signed 已报名 cancelled 已取消 rejected 已拒绝
checkin_status varchar(10) present 已签到 absent 缺勤 null 没签
checkin_time   datetime 签到时间
checkin_type   varchar(10) code 学生输口令 teacher 老师修改 admin 管理员改
```

`checkin_sessions` 老师发布的签到

```sql
session_id  int 自增主键
activity_id int 活动id
code        char(4) 4位数字口令
start_time  datetime 开始时间
end_time    datetime 结束时间
create_by   varchar(32) 发布的老师
closed      tinyint(1) 过期缺勤处理过就是1
end_reminded tinyint(1) 签到结束提醒发过就是1
create_time datetime
```

`notifications` 学生和老师的消息 以及离线 alert

```sql
notification_id int 自增主键
user_id         varchar(32) 收消息的人 学生或者老师
activity_id     int 活动id 活动删了会变成null
activity_title  varchar(100) 活动名称快照
type            varchar(20) applied joined approved rejected exited removed session checked attendance reminder
category        varchar(10) prepare 活动准备 checkin 活动签到
title           varchar(100) 消息标题
content         varchar(500) 消息内容
alert_flag      tinyint(1) 1 表示需要弹 alert
open_checkin    tinyint(1) 1 表示 alert 要打开签到页面
created_time    datetime 消息时间
delivered_time  datetime 弹过的时间 null 就是还没弹
```

### 4.2 约束和删除规则

- `signups` 的 `(activity_id, user_id)` 有唯一索引 同一个人不能重复报名
- 取消报名只改 status 取消以后再次报名是 update 原来那一行
- `signups.activity_id` 和 `signups.user_id` 都是级联删除 删除活动或者学生账号的时候报名记录会自动删
- `checkin_sessions` 跟着活动级联删除 老师账号删了 他的活动 签到 报名也一起删掉
- `notifications` 跟着学生账号级联删除 活动删了通知里的 activity_id 变成 null 消息内容还留着
- 管理员账号不能通过接口删除或者修改
- 活动时间只有开始和结束 开始之前算报名阶段 开始到结束算进行阶段 结束以后算结束阶段
### 4.3 业务规则

- 阶段 当前时间早于 start_time 是报名阶段 在 start_time 和 end_time 之间是进行阶段 晚于 end_time 是结束阶段
- 学生加入和退出只能在报名阶段 进行阶段和结束阶段都不能加入退出
- 加入方式 直接报名就是 signed 需要审核就是 pending 老师通过以后变 signed 拒绝以后变 rejected
- 被拒绝的学生不能自己重新申请 老师可以在名单里直接把他加回来
- 名额只算 signed 的人 申请中的不占名额 老师审核通过的时候会再检查一次名额
- 报名阶段老师可以加人 移除 通过 拒绝 活动一开始名单就锁定
- 老师直接加人之前会检查学生的 allow_pull 开关 关闭的时候不能拉 学生自己报名不受影响
- 老师修改活动和删除活动只能在报名阶段 开始以后只能管理签到
- 发布签到只能在活动进行阶段 同一个活动同一时间只能有一个进行中的签到
- 签到 必须有正在进行的签到 口令要和签到的一致 学生要报名了 并且没签过
- 老师修改签到状态 活动进行和结束都可以 可以改成 present 或者 absent 类型是 teacher
- 昵称 密码 被拉入开关 都在账户设置里改 密码要输入原密码
- 管理员改状态 直接覆盖 checkin_status 改成 present 的时候签到时间取当前时间 类型是 admin 改成 absent 的时候签到时间清空
- 老师通过申请 发布签到 把某个学生改成签到或者缺勤 拒绝申请 把学生移出名单 都会写通知 这些 alert_flag 是 1
- 学生申请 加入 退出 老师通过 拒绝 加人 移除 学生签到成功 签到结束 也会写通知
- 老师端的消息中心显示谁申请 谁加入 谁退出 你通过了谁 你拒绝了谁 谁签到成功和当前签到人数
- 学生和老师都用账户设置页面改昵称 密码 学生额外有 allow_pull 开关
- 签到结束以后 没签到的人会被自动记成缺勤 给学生发 alert 给老师发签到结束汇总
- 活动开始前30分钟 给已经报名的学生发开始提醒 alert 和消息 活动开始提醒发过以后 start_reminded 是 1
- 签到结束前5分钟 给还没签到的学生发签到截止提醒 alert 并且打开签到页面 发过以后 end_reminded 是 1
- 老师在报名阶段改了活动开始时间 开始提醒会重新算 等新时间到了30分钟再发一次
- 活动开始提醒已经发过以后 老师再加人或者审核通过的学生 会单独补一条开始提醒 同一个活动不重复
- 后台每10秒检查一次 先处理过期签到 再发两种提醒 提醒标记能防止重复发
- 学生端和老师端每 5 秒请求一次自己角色的 pending 接口 服务端用事务 SELECT FOR UPDATE 把没弹过的 alert 领走 同一个 alert 只会被一个标签页拿到
- 离线期间 alert 一直留在 notifications 里 delivered_time 是 null 下次登录以后哪个学生页面先轮询 就在哪个标签页弹
- 多个 alert 按 created_time 和 notification_id 从早到晚返回 前端按这个顺序依次 alert
- 同一个账号开多个标签页的时候 用 Web Locks 只让一个标签页轮询和弹 alert 弹完通过 BroadcastChannel 通知所有标签页刷新 其它标签页不弹 alert 但会跟着刷新 这个标签页关了以后另一个标签页自动接手
- 一批 alert 全部弹完以后 如果这些 alert 没有打开签到页或者名单页 会自动刷新当前页面 让报名和签到数据立刻更新
- 刷新放在所有弹窗之后 不会把还没弹出来的离线 alert 刷掉 没领走的通知还在数据库里 下次轮询继续弹
- open_checkin 是 1 的 alert 前端会 window.open 到 activity.html?id=xxx&checkin=1 并 focus 新标签页 被浏览器拦截的时候会问要不要在当前页打开
- 消息中心显示所有通知 不删除 分类是 prepare 活动准备和 checkin 活动签到 支持排序和模糊搜索
- 管理员删除老师以后 这个老师的活动和签到会级联删除 页面上会有确认提示

### 4.4 初始数据

脚本不再插入任何学生 老师 活动 报名 消息测试数据 只保证有一个管理员账号

| 用户ID | 密码 | 角色 |
| --- | --- | --- |
| admin | admin123 | 管理员 |

第一次启动或者手动执行 init.sql 以后 用 admin 登录 自己建老师账号 也可以让学生自己注册
重复执行 init.sql 不会清掉已有的账号 活动 报名和消息 只会补缺的表和字段
数据库里的数据会一直保留到你自己删除为止

## 5 代码结构

### 5.1 分层

| 层 | 类 | 干什么 |
| --- | --- | --- |
| controller | `TeacherActivityServlet` `AdminUserServlet` 等 | 判断登录和角色 取参数 调 service 返回 json |
| service | `UserService` `ActivityService` `SignupService` `CheckinService` `CheckinCloseService` `ReminderService` `MessageService` `AdminUserService` | 业务规则 抛 `ServiceException` |
| dao | `UserDao` `ActivityDao` `SignupDao` `CheckinSessionDao` `NotificationDao` | 只写 sql 和结果映射 |
| model | `User` `Activity` `Signup` `CheckinSession` `Notification` | 普通实体类 字段 public |
| util | `Db` `Json` `Sessions` `Params` `Times` | 连接 序列化 session 参数 时间 |

sql 只在 dao 里出现 controller 和 service 不直接碰数据库

### 5.2 消息系统

所有消息和弹窗统一走 `src/main/java/edu/activity/service/MessageService.java`
别的 service 不直接拼通知 也不直接调 NotificationDao

- `applySubmitted` 学生申请 给老师发 alert
- `joined` `exited` `approved` `rejected` 报名和审核消息
- `removedByTeacher` 老师移出学生 学生收到 alert
- `sessionStarted` 发布签到 给没签到的人发 alert 带 openCheckin
- `activityStartReminder` 活动开始前30分钟提醒已报名学生
- `checkinEndReminder` 签到结束前5分钟提醒还没签到的学生 带 openCheckin
- `checkedIn` 学生签到成功 给老师发当前签到人数
- `attendanceChanged` 老师改签到状态 改成签到或者缺勤都给学生发 alert
- `autoAbsent` `sessionEnded` 签到结束自动缺勤和老师汇总
- `list` `claimPending` 消息列表和领取离线 alert

在线和离线用的是同一张 notifications 表
alert_flag 是 1 的消息 delivered_time 为空就是还没弹 学生或者老师下次轮询就领走
一个通知只会被一个标签页领走 不会重复弹

### 5.3 权限

- 没登录访问接口返回 401
- 角色不对返回 403 页面上会跳回自己角色的首页
- 学生接口只允许 student 老师接口只允许 teacher 管理员接口只允许 admin
- 老师修改删除活动 编辑名单 发布签到 改签到状态 都要再校验一次活动是不是自己的
- 学生签到只返回成功或者错误 不会把口令返回给学生接口
- 管理员修改签到状态只能改已经报名的学生

## 6 接口

所有接口返回

```json
{"code":"SUCCESS","message":"查询成功","data":null}
```

登录以后靠 Cookie 里的 JSESSIONID 识别用户

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| POST | /api/register | 公开 | userId password role student/teacher |
| POST | /api/login | 公开 | userId password |
| POST | /api/logout | 登录 | 退出 |
| GET | /api/me | 登录 | 当前用户 |
| POST | /api/profile | 学生 老师 | action=nickname/password/pull 改昵称 密码 被拉入开关 |
| GET | /api/activities | 学生 | keyword 可选 id 传了就是详情 |
| GET | /api/signups | 学生 | 我的报名 带 activeSessionId |
| POST | /api/signups | 学生 | activityId 报名或者申请 action=cancel 退出 |
| POST | /api/checkin | 学生 | activityId code 4位口令 |
| GET | /api/notifications | 学生 | 我的消息列表 |
| GET | /api/notifications/pending | 学生 | 领取还没弹过的 alert 按时间从早到晚 |
| GET | /api/teacher/activities | 老师 | 自己发布的活动 带签到口令 |
| POST | /api/teacher/activities | 老师 | action=save 新增修改 action=delete 删除 |
| GET | /api/teacher/students | 老师 | activityId 可以加入名单的学生 |
| POST | /api/teacher/checkin | 老师 | activityId mode=random/fixed code minutes |
| GET | /api/teacher/signups | 老师 | activityId 报名名单 |
| POST | /api/teacher/signups | 老师 | action=add/remove/approve/reject/attendance |
| GET | /api/teacher/notifications | 老师 | 老师的消息列表 |
| GET | /api/teacher/notifications/pending | 老师 | 老师领取没弹过的 alert 按时间从早到晚 |
| GET | /api/admin/users | 管理员 | 学生和老师账号 |
| POST | /api/admin/users | 管理员 | action=create/update/delete |
| GET | /api/admin/activities | 管理员 | 全部活动 |
| POST | /api/admin/activities | 管理员 | action=delete id |
| GET | /api/admin/signups | 管理员 | activityId 名单 |
| POST | /api/admin/signups | 管理员 | activityId userId status=present/absent |

主要错误码

| code | http | 含义 |
| --- | --- | --- |
| INVALID_PARAMETER | 400 | 参数不对 |
| INVALID_CREDENTIALS | 401 | 用户ID或密码错 |
| UNAUTHORIZED | 401 | 没登录 |
| FORBIDDEN | 403 | 角色不对或者不是自己的活动 |
| USER_ID_EXISTS | 400 | 用户ID已存在 |
| ROLE_INVALID | 400 | 注册或者创建账号的角色不对 |
| NOT_FOUND | 400 | 活动或者账号不存在 |
| ALREADY_SIGNED | 400 | 已经报过名 |
| ALREADY_APPLIED | 400 | 申请还在审核中 |
| APPLY_REJECTED | 400 | 申请已经被拒绝 |
| FULL | 400 | 名额满了 |
| SIGNUP_CLOSED | 400 | 不在报名阶段 |
| NOT_SIGNED | 400 | 没有报名 |
| SESSION_OPEN | 400 | 这个活动已经有签到在进行 |
| CHECKIN_CLOSED | 400 | 不在活动进行时间或者没有开放签到 |
| BAD_CODE | 400 | 口令不对 |
| ALREADY_CHECKED | 400 | 已经签到过 |
| CANCEL_CLOSED | 400 | 活动开始不能退出报名 |
| PULL_DISABLED | 400 | 学生关闭了被老师拉入活动的开关 |
| OLD_PASSWORD_WRONG | 400 | 改密码的时候原密码不对 |
| INTERNAL_ERROR | 500 | 服务器或者数据库异常 |

## 7 部署

### 7.1 建库

用 run.bat 启动的话可以跳过这一节 脚本会自己开 MySQL 并执行 init.sql

想用本机已经装好的 MySQL 就手动执行

```bat
mysql --protocol=TCP --host=127.0.0.1 --port=3306 --user=root --default-character-set=utf8mb4 < db/init.sql
```

脚本只创建数据库 建应用账号 建表 补缺少的字段 不会删表也不会插入学生 老师 活动 报名 消息数据
第一次执行完只有一个管理员 admin / admin123
重复执行不会清掉已有数据 只会补缺的结构
会创建应用账号 activity_app 密码 ActivityApp2026

### 7.2 环境变量

手动部署时要设置 用 run.bat 会自动设好

```bat
set "ACTIVITY_DB_URL=jdbc:mysql://127.0.0.1:3306/activity_system?useUnicode=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
set "ACTIVITY_DB_USER=activity_app"
set "ACTIVITY_DB_PASSWORD=ActivityApp2026"
```

### 7.3 打包

```bat
mvn clean package
```

生成 `target/activity_system.war`

### 7.4 手动部署到 Tomcat

1. 停掉 Tomcat
2. 删掉 `webapps/activity_system` 和 `webapps/activity_system.war`
3. 复制 war 进去
4. 在启动 Tomcat 的同一个窗口设置 7.2 的环境变量
5. 启动 Tomcat 访问 http://localhost:8080/activity_system/

### 7.5 双击 run.bat

`run.bat` 会依次做这些事

- 找 JDK 和 MySQL 找不到会提示
- 在项目目录的 `.mysql` 下初始化一个 MySQL 实例 端口 3308
- 等 MySQL 起来以后执行 `db/init.sql` 检查数据库结构 已有数据不会被清空
- 用 maven 打包 没装 maven 但是 target 里有 war 就直接用
- 启动 Tomcat 之前检查 8080 和 8005 端口 被占用就提示并退出 不会启动第二个 Tomcat
- 部署到项目下的 `.tomcat` 启动 Tomcat
- 打开浏览器 关 Tomcat 以后会把自己启动的 MySQL 关掉

用之前先设置 CATALINA_HOME 到 Tomcat 9 目录

```bat
set "CATALINA_HOME=C:\Users\Lenovo\Documents\study\java\web\apache-tomcat-9.0.123"
run.bat
```

3308 已经有别的 MySQL 在跑的话脚本会直接复用 退出时也不会关它
直接点窗口右上角关掉的话 Tomcat 和 MySQL 可能不会被关掉 下次运行会复用

8080 或 8005 被占用的时候 `run.bat` 会直接提示端口被占用并退出
这大概率是上一次的 Tomcat 还在跑 先去旧的 `run.bat` 窗口按 `Ctrl+C`
或者手动执行一次关掉旧 Tomcat

```bat
set "CATALINA_HOME=C:\Users\Lenovo\Documents\study\java\web\apache-tomcat-9.0.123"
set "CATALINA_BASE=C:\Users\Lenovo\Documents\study\java\web\activity_system\.tomcat"
"%CATALINA_HOME%\bin\shutdown.bat"
```

确认端口空了再重新运行 `run.bat`

### 7.6 用 VSCode 打开

用 VSCode 打开项目根目录 已经放了 `.vscode/settings.json`

- `java.configuration.runtimes` 指向 `C:/Program Files/Java/jdk-11` 路径不同就改一下
- 装了 Extension Pack for Java 和 Maven for Java VSCode 会自动导入 Maven 项目 servlet 和 jdbc 的类能补全
- servlet-api 是 provided 不会打进 war mysql-connector-j 会进 `WEB-INF/lib`

## 8 测试记录

测试环境 JDK 11 Tomcat 9.0.123 MySQL 9.2.0 数据库是 run.bat 在 3308 启动的项目实例
测试用的是临时注册的账号和临时创建的活动 测完已经删掉 新数据库第一次只有 admin 没有测试数据

| 编号 | 测试内容 | 结果 |
| --- | --- | --- |
| T01 | 注册学生 stu_test | 成功 登录后角色 student |
| T02 | 重复注册同一个用户ID | 400 USER_ID_EXISTS |
| T03 | 注册时选 admin | 400 ROLE_INVALID |
| T04 | 学生 老师 管理员分别登录 | 角色都返回正确 |
| T05 | 学生查活动列表 | 活动列表和详情正常 带签到状态 |
| T06 | 学生查消息列表 | 返回该学生的消息 按时间倒序 带分类 |
| T07 | 学生输错口令 | 400 BAD_CODE |
| T08 | 学生输 1234 签到 | 成功 再签一次 ALREADY_CHECKED |
| T09 | 同一批 alert 领两次 | 第一次返回 第二次空 不会重复弹 |
| T10 | 取消报名再重新报名 | 都成功 状态正确 |
| T11 | 报名已截止的活动 报名已满的活动 | SIGNUP_CLOSED FULL |
| T12 | 学生访问老师接口 管理员接口 | 都是 403 |
| T13 | 王老师查自己的活动 | 只返回自己发的 3 个 带签到口令 |
| T14 | 王老师改 李老师的活动 删除李老师的活动 | 都返回 403 只能操作自己发布的活动 |
| T15 | 活动已经有签到时再发布 | 400 SESSION_OPEN |
| T16 | 随机口令发布签到 | 成功 口令是 4 位数字 学生 5 秒内能收到 |
| T17 | 固定口令 4321 发布签到 学生签到 | 发布成功 学生用 4321 签到成功 |
| T18 | 固定口令填 2 位 | 400 INVALID_PARAMETER |
| T19 | 老师查看签到并改签到状态 再改一次 | 都成功 |
| T20 | 管理员创建账号 改密码昵称 登录 删除 | 都成功 删除后登录返回 401 |
| T21 | 管理员删除 admin | 403 不能删除管理员账号 |
| T22 | 管理员强制改学生签到 缺勤 再签到 | 学生端状态跟着变 |
| T23 | 管理员删活动 尝试创建活动 | 删除成功 创建接口返回参数错误 |
| T24 | 删除有活动的老师账号 | 成功 老师的活动 签到 报名一起删掉 |
| T25 | 删除报过名的学生账号 | 成功 报名记录一起删掉 |
| T26 | mvn clean package | BUILD SUCCESS |
| T27 | 删掉 .mysql .tomcat 后跑 run.bat | 自动建库 部署 登录接口都正常 |
| T28 | 学生改自己的昵称 | 成功 /api/me 返回新昵称 |
| T29 | 老师改自己的昵称 | 成功 活动列表里的负责老师名字跟着变 |
| T30 | 管理员调 /api/profile | 403 管理员不能在这里改昵称 |
| T31 | 用户ID登录 注册 重复注册 | 都成功 重复注册返回 USER_ID_EXISTS |
| T32 | 进行中的活动学生报名 退出 | 都返回 SIGNUP_CLOSED CANCEL_CLOSED |
| T33 | 报名阶段学生加入退出 申请 取消申请 | 都成功 申请状态是 pending |
| T34 | 老师审核申请 通过 拒绝 | 通过变 signed 拒绝变 rejected 被拒绝的学生不能自己再申请 |
| T35 | 老师报名阶段加人 移除 | 都成功 加的学生直接 signed |
| T36 | 老师改进行中的活动 删除进行中的活动 | 都返回 403 |
| T37 | 报名阶段发布签到 进行阶段发布 | 报名阶段 CHECKIN_CLOSED 进行阶段成功 |
| T38 | 活动结束以后老师改签到状态 | 还能改成签到或者缺勤 |
| T39 | 活动结束以后学生签到 发布签到 | 签到和发布都被拒 提醒里也不会再出现这个活动 |
| T40 | 签到持续时间超过活动剩余时间 | 签到结束时间被截断到活动结束时间 |
| T41 | 老师把加入方式从需要审核改成直接报名 再改回来 | 成功 学生申请状态跟着变 |
| T42 | 活动卡片整体点击 | 卡片是 a 标签 带 点击查看详情 提示 |
| T43 | 学生离线时老师通过申请 下次登录 | 登录后领到申请通过 alert 消息中心也有记录 |
| T44 | 离线时同时有通过申请和缺勤 alert | 按时间从早到晚返回 通过在前 缺勤在后 |
| T45 | 两个标签页同时领 alert | 只有一个标签页能领到 第二个返回空 |
| T46 | 老师发布签到 | 已报名没签到的人收到 alert openCheckin 是 true 已签到的人不收 |
| T47 | 老师把学生改成缺勤 | 收到 alert 提示重新签到 openCheckin 是 true |
| T48 | 学生签到成功 | 消息中心出现 签到成功 分类是活动签到 |
| T49 | 消息分类 排序 搜索 | 活动准备 活动签到 全部筛选 从新到旧 从旧到新 模糊搜索都能用 |
| T50 | 学生账户设置改昵称 | 成功 页面和 /api/me 都更新 |
| T51 | 改密码输错原密码 再输对 | 第一次 OLD_PASSWORD_WRONG 第二次成功 旧密码不能登录 新密码能登录 |
| T52 | 学生关闭 allow_pull 老师加人 | 400 PULL_DISABLED |
| T53 | 学生开启 allow_pull 老师加人 | 成功 学生和老师都收到加入消息 |
| T54 | 学生申请 老师端 | 老师收到申请 alert 消息 内容是学生和活动 |
| T55 | 老师拒绝申请 | 学生收到拒绝 alert 老师消息中心有拒绝记录 |
| T56 | 学生签到 | 老师消息中心显示谁签到和当前已签到人数 |
| T57 | 签到结束后没签到 | 自动改成缺勤 学生收到 alert 老师收到签到结束汇总 |
| T58 | 活动详情 | 显示活动ID和参与人昵称 |
| T59 | 学生 老师 管理员活动列表 | 都显示活动ID 同名活动能区分 |
| T60 | 重复执行 init.sql 和重启 run.bat | 原有账号 活动 报名 消息都还在 只补结构 没有新测试数据 |
| T61 | 老师把学生移出名单 | 学生收到离线 alert 下次登录补弹 消息中心有移出记录 |
| T62 | 老师强制把学生改成签到 | 学生收到 alert 内容是签到状态改成签到 |
| T63 | 老师强制把学生改成缺勤 | 学生收到 alert 内容是缺勤 并且 openCheckin 是 1 |
| T64 | 学生申请加入活动 老师收到 alert | 通知带 activityId 老师弹窗可以打开对应活动名单直接审批 |
| T65 | 在线收到不跳转页面的 alert | 这一批 alert 全部弹完以后当前页刷新 没弹的离线 alert 不会丢 |
| T66 | 同一账号开两个标签页 老师通过申请 | 只有一个标签页弹 alert 两个标签页都刷新到最新状态 |
| T67 | 8080 被占用时运行 run.bat | 提示 8080 被占用并退出 不会启动第二个 Tomcat |
| T68 | 活动开始前30分钟 | 已报名学生收到开始提醒 alert 和消息 活动开始提醒标记变成1 |
| T69 | 签到结束前5分钟 | 还没签到的学生收到签到截止 alert 已签到的人收不到 alert 带 openCheckin |
| T70 | 提醒重复检查 | 等下一轮定时任务不会重复发 老师改活动开始时间后会重新提醒 |
| T71 | 提醒弹窗 | 开始提醒只弹窗不跳页面 签到截止提醒会打开签到页面 |
| T72 | 开始提醒发过以后老师再加人或者审核通过 | 新加入的学生补发一条开始提醒 同一个人不会重复 |

页面没有做自动化点击测试 上面接口都用 PowerShell 的 Invoke-RestMethod 实际请求过
前端 js 用 node --check 检查过语法 页面打开按提示操作就能走完流程

## 9 说明

- 密码明文存的 只是课程演示 真实项目要加盐哈希
- 没有连接池 每个请求新建连接
- 注册允许任何人选老师 真实项目应该加管理员审核
- 新数据库第一次只有一个管理员 admin / admin123 不再插入任何学生 老师 活动 测试数据
- init.sql 和 run.bat 每次启动只检查表结构 不会清空数据库 第二次启动会接着用上一次的数据
- 学生默认 allow_pull 是关的 要自己在账户设置里打开老师才能直接拉人 自己报名和申请不受影响
- 签到结束后后台每 10 秒检查一次过期签到 没签到的人自动记缺勤并给学生发 alert 给老师发汇总
- 后台每 10 秒还会发两种提醒 活动开始前30分钟提醒已报名学生 签到结束前5分钟提醒还没签到的学生
- 开始提醒发过以后 start_reminded 是 1 签到结束提醒发过以后 end_reminded 是 1 用这两个字段防止重复
- 活动开始提醒发过以后再被老师加进来或者审核通过的学生会补发开始提醒 老师改了开始时间会重新提醒
- 老师也有消息中心和 alert 申请加入的时候老师在线会弹 弹窗上可以直接打开名单审批 离线下次登录补弹
- 收到不跳转其他页面的 alert 以后会等这一批弹窗全部弹完再刷新当前页 签到或者名单页的 alert 不刷新
- 同一账号开多个标签页时只有抢到 Web Locks 的那个标签页轮询和弹 alert 弹完会通知所有标签页一起刷新
- 所有消息和弹窗统一在 MessageService 里发 以后加事件只改这一个文件
- 学生 老师 管理员的活动列表都显示活动ID 因为活动名称可能重名
- 学生活动详情显示参与人昵称
- 老师发布活动表单默认收起 点发布活动才展开 修改活动也会展开
- 学生通知是 5 秒轮询 不是实时推送 页面关闭就收不到 下次登录会补弹离线 alert
- alert 的标签页是第一个轮询到这条通知的对应角色页面 多个标签页同时在线时只会有一个弹
- 签到 alert 会尝试新开标签页并切过去 浏览器拦截弹窗的时候会退化成确认框 由用户决定是否在当前页打开
- 消息中心只读 不提供删除和已读未读
- 活动阶段是按开始时间和结束时间算的 没有单独的报名截止字段
- 学生加入退出只能在报名阶段 活动一开始名单就锁死
- 老师删除活动只能在报名阶段 管理员可以删除任何阶段的活动
- 老师端查看签到看的是最近一次发布的签到 历史签到记录还在数据库里 但是页面只显示最近一次
- 签到口令 4 位数字 随机的时候范围是 1000 到 9999 固定口令自己填
- 发布签到是先查再插入 两个人同一瞬间点发布理论上可能插两条 前端已经禁用按钮 课程项目没有加唯一约束
- 管理员把学生改成缺勤以后 如果签到还在进行 学生仍然可以自己再签 覆盖回签到
- 列表没有分页
