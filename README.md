# 校园活动报名与签到管理系统

一个 Java Web 课程项目 支持学生 老师 管理员三种账号
学生报名活动 老师发布和管理活动 发布签到 管理员管理账号和考勤

项目只用 Servlet + JDBC 手写 没有用 Spring MyBatis jQuery 之类的框架
前端是原生 HTML/CSS/JS 用 fetch 调接口 数据库用 MySQL 打包用 Maven 部署在 Tomcat 9 上

## 1 功能

### 学生

- 注册 登录 退出
- 活动列表 可以按名称搜索 按状态筛选
- 活动详情 报名 取消报名
- 我的报名 查看报名和签到状态
- 修改自己的昵称
- 老师发布签到以后 打开的页面会在 5 秒内弹窗提示
- 在我的报名或者活动详情输入 4 位数字口令签到

### 老师

- 注册 登录 退出
- 修改自己的昵称
- 创建活动
- 修改活动 只能改自己发布的
- 删除活动 只能删自己发布的 删除以后报名和签到记录一起删
- 发布签到 可以选随机 4 位数字口令或者固定 4 位数字口令
- 发布签到的时候可以设置持续时间 到时间自动结束
- 查看自己活动的报名名单
- 给没有签到的学生补签

### 管理员

- 创建 删除学生和老师账号
- 修改学生和老师账号的密码 昵称
- 删除任意活动
- 强制修改某个学生在某个活动的签到状态 可以改成签到或者缺勤

### 注册

注册只要用户ID 密码 选学生或者老师
注册以后昵称默认就是用户ID 学生和老师可以自己改
管理员账号不开放注册 也不允许被删除

### 用户ID和昵称

- 用户ID是登录用的 注册 登录 管理员建账号都用它 建好以后不能改
- 昵称是页面上显示的名字 数据库里是 real_name 学生和老师可以在页面右上角自己改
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
学生端的签到通知是页面定时请求接口实现的 没有用 WebSocket

## 3 目录

```text
activity_system/
├─ pom.xml
├─ run.bat                      一键启动 MySQL 打包 部署 Tomcat
├─ db/
│  ├─ init.sql                  重建表 插入演示数据
│  └─ README.md                 数据库说明
├─ src/main/java/edu/activity/
│  ├─ controller/
│  │  ├─ LoginServlet.java
│  │  ├─ RegisterServlet.java
│  │  ├─ LogoutServlet.java
│  │  ├─ MeServlet.java
│  │  ├─ ActivityServlet.java          学生活动列表和详情
│  │  ├─ SignupServlet.java            学生报名 取消 我的报名
│  │  ├─ CheckinServlet.java           学生口令签到
│  │  ├─ AlertServlet.java             学生签到通知
│  │  ├─ TeacherActivityServlet.java   老师活动增删改查
│  │  ├─ TeacherCheckinServlet.java    老师发布签到
│  │  ├─ TeacherSignupServlet.java     老师报名名单和补签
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
   ├─ activity.html             学生活动详情 报名 签到
   ├─ my.html                   学生我的报名 签到按钮
   ├─ teacher.html              老师端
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
create_time datetime
```

`activities` 活动

```sql
activity_id int 自增主键
title       varchar(100) 活动名称
category    varchar(20)  类型
location    varchar(100) 地点
start_time  datetime     活动开始
end_time    datetime     活动结束
sign_start  datetime     报名开始
sign_end    datetime     报名截止
capacity    int          人数上限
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
status         varchar(20) signed 已报名 cancelled 已取消
checkin_status varchar(10) present 已签到 absent 缺勤 null 没签
checkin_time   datetime 签到时间
checkin_type   varchar(10) code 学生输口令 teacher 老师补签 admin 管理员改
```

`checkin_sessions` 老师发布的签到

```sql
session_id  int 自增主键
activity_id int 活动id
code        char(4) 4位数字口令
start_time  datetime 开始时间
end_time    datetime 结束时间
create_by   varchar(32) 发布的老师
create_time datetime
```

### 4.2 约束和删除规则

- `signups` 的 `(activity_id, user_id)` 有唯一索引 同一个人不能重复报名
- 取消报名只改 status 取消以后再次报名是 update 原来那一行
- `signups.activity_id` 和 `signups.user_id` 都是级联删除 删除活动或者学生账号的时候报名记录会自动删
- `checkin_sessions` 跟着活动级联删除 老师账号删了 他的活动 签到 报名也一起删掉
- 管理员账号不能通过接口删除或者修改
- 活动时间有检查约束 报名截止不能晚于活动开始 开始必须早于结束
### 4.3 业务规则

- 报名 当前时间要在 sign_start 和 sign_end 之间 已报名人数小于 capacity 重复报名会被拒绝
- 取消报名 活动开始之前可以取消
- 老师只能修改删除自己发布的活动 后台会校验 create_by
- 发布签到 活动不能已经结束 同一个活动同一时间只能有一个进行中的签到
- 签到 必须有正在进行的签到 口令要和签到的一致 学生要报名了 并且没签过
- 补签 老师只能给自己的活动补签 补签以后状态是 present 类型是 teacher
- 昵称 学生和老师只能改自己的 改完 session 里的用户信息也一起更新
- 管理员改状态 直接覆盖 checkin_status 改成 present 的时候签到时间取当前时间 类型是 admin 改成 absent 的时候签到时间清空
- 学生端每 5 秒请求一次 `api/alerts` 有新签到就 alert 弹窗 同一个签到只弹一次
- 管理员删除老师以后 这个老师的活动和签到会级联删除 页面上会有确认提示

### 4.4 演示数据

| 账号 | 密码 | 角色 |
| --- | --- | --- |
| admin | admin123 | 管理员 |
| t1001 | 123456 | 老师 王老师 |
| t1002 | 123456 | 老师 李老师 |
| 20260001 | 123456 | 学生 张三 |
| 20260002 | 123456 | 学生 李四 |
| 20260003 | 123456 | 学生 王五 |

活动时间都是 `NOW()` 算出来的 导库以后就能直接演示
数字资源使用培训正在进行 王老师已经发布了签到 口令 1234
校园义诊正在进行 李老师已经发布了签到 口令 5678
人工智能专题讲座只有 2 个名额 已经报满 用来测名额限制
校园摄影展还没有签到 可以拿来测发布签到

## 5 代码结构

### 5.1 分层

| 层 | 类 | 干什么 |
| --- | --- | --- |
| controller | `TeacherActivityServlet` `AdminUserServlet` 等 | 判断登录和角色 取参数 调 service 返回 json |
| service | `UserService` `ActivityService` `SignupService` `CheckinService` `AdminUserService` | 业务规则 抛 `ServiceException` |
| dao | `UserDao` `ActivityDao` `SignupDao` `CheckinSessionDao` | 只写 sql 和结果映射 |
| model | `User` `Activity` `Signup` `CheckinSession` | 普通实体类 字段 public |
| util | `Db` `Json` `Sessions` `Params` `Times` | 连接 序列化 session 参数 时间 |

sql 只在 dao 里出现 controller 和 service 不直接碰数据库

### 5.2 权限

- 没登录访问接口返回 401
- 角色不对返回 403 页面上会跳回自己角色的首页
- 学生接口只允许 student 老师接口只允许 teacher 管理员接口只允许 admin
- 老师修改删除活动 发布签到 补签 都要再校验一次活动是不是自己的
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
| POST | /api/profile | 学生 老师 | realName 修改自己的昵称 |
| GET | /api/activities | 学生 | keyword 可选 id 传了就是详情 |
| GET | /api/signups | 学生 | 我的报名 带 activeSessionId |
| POST | /api/signups | 学生 | activityId 报名 action=cancel 取消 |
| POST | /api/checkin | 学生 | activityId code 4位口令 |
| GET | /api/alerts | 学生 | 当前能签到的签到通知 不带口令 |
| GET | /api/teacher/activities | 老师 | 自己发布的活动 带签到口令 |
| POST | /api/teacher/activities | 老师 | action=save 新增修改 action=delete 删除 |
| POST | /api/teacher/checkin | 老师 | activityId mode=random/fixed code minutes |
| GET | /api/teacher/signups | 老师 | activityId 报名名单 |
| POST | /api/teacher/signups | 老师 | activityId userId 补签 |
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
| FULL | 400 | 名额满了 |
| SIGNUP_CLOSED | 400 | 不在报名时间 |
| NOT_SIGNED | 400 | 没有报名 |
| SESSION_OPEN | 400 | 这个活动已经有签到在进行 |
| CHECKIN_CLOSED | 400 | 没有签到或者活动结束 |
| BAD_CODE | 400 | 口令不对 |
| ALREADY_CHECKED | 400 | 已经签到过 |
| CANCEL_CLOSED | 400 | 活动开始不能取消报名 |
| INTERNAL_ERROR | 500 | 服务器或者数据库异常 |

## 7 部署

### 7.1 建库

用 run.bat 启动的话可以跳过这一节 脚本会自己开 MySQL 并执行 init.sql

想用本机已经装好的 MySQL 就手动执行

```bat
mysql --protocol=TCP --host=127.0.0.1 --port=3306 --user=root --default-character-set=utf8mb4 < db/init.sql
```

脚本每次执行会 DROP 再建 users activities signups checkin_sessions 四张表 演示数据恢复成初始状态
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
- 等 MySQL 起来以后执行 `db/init.sql` 每次启动都重置演示数据
- 用 maven 打包 没装 maven 但是 target 里有 war 就直接用
- 部署到项目下的 `.tomcat` 启动 Tomcat
- 打开浏览器 关 Tomcat 以后会把自己启动的 MySQL 关掉

用之前先设置 CATALINA_HOME 到 Tomcat 9 目录

```bat
set "CATALINA_HOME=C:\Users\Lenovo\Documents\study\java\web\apache-tomcat-9.0.123"
run.bat
```

3308 已经有别的 MySQL 在跑的话脚本会直接复用 退出时也不会关它
直接点窗口右上角关掉的话 MySQL 可能不会被关掉 下次运行会复用

### 7.6 用 VSCode 打开

用 VSCode 打开项目根目录 已经放了 `.vscode/settings.json`

- `java.configuration.runtimes` 指向 `C:/Program Files/Java/jdk-11` 路径不同就改一下
- 装了 Extension Pack for Java 和 Maven for Java VSCode 会自动导入 Maven 项目 servlet 和 jdbc 的类能补全
- servlet-api 是 provided 不会打进 war mysql-connector-j 会进 `WEB-INF/lib`

## 8 测试记录

测试环境 JDK 11 Tomcat 9.0.123 MySQL 9.2.0 数据库是 run.bat 在 3308 启动的项目实例

| 编号 | 测试内容 | 结果 |
| --- | --- | --- |
| T01 | 注册学生 stu_test | 成功 登录后角色 student |
| T02 | 重复注册同一个用户ID | 400 USER_ID_EXISTS |
| T03 | 注册时选 admin | 400 ROLE_INVALID |
| T04 | 学生 老师 管理员分别登录 | 角色都返回正确 |
| T05 | 学生查活动列表 | 7 个活动 详情带签到状态和签到截止时间 |
| T06 | 学生查签到通知 | 返回 2 个进行中的签到 不带口令 |
| T07 | 学生输错口令 | 400 BAD_CODE |
| T08 | 学生输 1234 签到 | 成功 再签一次 ALREADY_CHECKED |
| T09 | 签到后再查通知 | 已签到的那个签到不再返回 |
| T10 | 取消报名再重新报名 | 都成功 状态正确 |
| T11 | 报名已截止的活动 报名已满的活动 | SIGNUP_CLOSED FULL |
| T12 | 学生访问老师接口 管理员接口 | 都是 403 |
| T13 | 王老师查自己的活动 | 只返回自己发的 3 个 带签到口令 |
| T14 | 王老师改 李老师的活动 删除李老师的活动 | 都返回 403 只能操作自己发布的活动 |
| T15 | 活动已经有签到时再发布 | 400 SESSION_OPEN |
| T16 | 随机口令发布签到 | 成功 口令是 4 位数字 学生 5 秒内能收到 |
| T17 | 固定口令 4321 发布签到 学生签到 | 发布成功 学生用 4321 签到成功 |
| T18 | 固定口令填 2 位 | 400 INVALID_PARAMETER |
| T19 | 老师查看名单并补签 再补一次 | 第一次成功 第二次 ALREADY_CHECKED |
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

页面没有做自动化点击测试 上面接口都用 PowerShell 的 Invoke-RestMethod 实际请求过
前端 js 用 node --check 检查过语法 页面打开按提示操作就能走完流程

## 9 说明

- 密码明文存的 只是课程演示 真实项目要加盐哈希
- 注册允许任何人选老师 真实项目应该加管理员审核
- 没有连接池 每个请求新建连接
- 学生签到通知是 5 秒轮询 不是实时推送 页面关闭就收不到
- 签到口令 4 位数字 随机的时候范围是 1000 到 9999 固定口令自己填
- 发布签到是先查再插入 两个人同一瞬间点发布理论上可能插两条 前端已经禁用按钮 课程项目没有加唯一约束
- 管理员把学生改成缺勤以后 如果签到还在进行 学生仍然可以自己再签 覆盖回签到
- 取消活动改成直接删除活动 不做软删除 删除不可恢复
- 列表没有分页
