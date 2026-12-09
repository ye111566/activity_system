# 校园活动报名与签到管理系统

一个 Java Web 课程项目 实现学生浏览活动 报名 签到 以及管理员发布活动 管理报名名单和签到

整个项目只用 Servlet + JDBC 手写 没有用 Spring MyBatis jQuery 之类的框架 前端是原生 HTML/CSS/JS 用 fetch 调接口
数据库用 MySQL 打包用 Maven 部署在 Tomcat 9 上

## 1 功能

学生

- 账号密码登录 退出
- 活动列表 可以按名称搜索 按状态筛选
- 活动详情 报名 取消报名
- 我的报名 查看自己报过的活动和签到情况
- 活动开始前 30 分钟到活动结束之间 输入签到码签到

管理员

- 发布活动 修改活动 取消活动
- 设置活动时间 报名时间 人数上限 签到码 签到码不填会自动生成
- 查看每个活动的报名名单
- 给没有签到的人补签
- 查看活动数 报名人次 签到人次 签到率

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

## 3 目录

```text
activity_system/
├─ pom.xml
├─ run.bat                      一键打包 部署 启动
├─ db/
│  ├─ init.sql                  建库 建表 演示数据
│  └─ README.md                 数据库说明
├─ src/main/java/edu/activity/
│  ├─ controller/               servlet 只处理参数 权限 返回 json
│  ├─ service/                  业务规则
│  ├─ dao/                      sql
│  ├─ model/                    实体类
│  └─ util/                     数据库连接 json session 小工具
└─ src/main/webapp/
   ├─ index.html                登录
   ├─ activities.html           活动列表
   ├─ activity.html             活动详情 报名 签到
   ├─ my.html                   我的报名
   ├─ admin.html                后台管理
   ├─ css/style.css
   ├─ js/                       每个页面一个 js 加一个公共 js
   ├─ favicon.svg
   └─ WEB-INF/web.xml
```

## 4 数据库设计

### 4.1 表

`users` 用户表 学生和管理员放在一起 用 role 区分

```sql
username    varchar(32) 主键 学号或者管理员账号
password    varchar(64) 密码 演示项目明文存的
real_name   varchar(50) 姓名
role        varchar(10) student 或 admin
phone       varchar(20) 手机号
create_time datetime
```

`activities` 活动表

```sql
activity_id int 自增主键
title       varchar(100) 活动名称
category    varchar(20)  类型 讲座 文艺 体育 志愿 其他
location    varchar(100) 地点
start_time  datetime     活动开始
end_time    datetime     活动结束
sign_start  datetime     报名开始
sign_end    datetime     报名截止
capacity    int          人数上限
sign_code   varchar(10)  签到码
description varchar(500) 简介
status      varchar(20)  published 已发布 cancelled 已取消
create_by   varchar(32)  发布人
create_time datetime
```

`signups` 报名表

```sql
signup_id    int 自增主键
activity_id  int 活动id 外键
username     varchar(32) 学号 外键
sign_time    datetime 报名时间
status       varchar(20) signed 已报名 cancelled 已取消
checkin_time datetime 签到时间 没签到是 null
checkin_type varchar(10) code 学生自己输码 admin 后台补签
```

### 4.2 约束

- `signups` 上 `(activity_id, username)` 建了唯一索引 同一个人不能对同一个活动插两条记录 取消以后再次报名是 update 这一行
- `activities` 上有检查约束 保证开始时间早于结束时间 报名截止不晚于活动开始 人数上限大于 0
- 取消报名只改 `signups.status` 取消活动只改 `activities.status` 数据都不删 后台还能查到记录
- 用户名和活动名称用 `utf8mb4_bin` 排序 大小写敏感

### 4.3 业务规则

- 报名 活动必须是 published 当前时间在 sign_start 和 sign_end 之间 已报名人数小于 capacity 重复报名会被拒绝
- 取消报名 活动开始之前可以取消 已经开始的不能取消
- 签到 报名状态必须是 signed 当前时间在活动开始前 30 分钟到活动结束之间 签到码要和活动的一致 一个人只能签一次
- 补签 管理员在后台操作 不需要签到码 也不限制签到时间 但是活动结束了就不能再补
- 取消活动以后 学生活动列表里看不到 已经报名的记录还在 我的报名里显示活动已取消

### 4.4 演示数据

| 账号 | 密码 | 角色 |
| --- | --- | --- |
| admin | admin123 | 管理员 |
| 20260001 | 123456 | 学生 张三 |
| 20260002 | 123456 | 学生 李四 |
| 20260003 | 123456 | 学生 王五 |

演示活动的时间用 `NOW()` 算 导库的时候会自动按当前时间生成 所以不会出现演示数据全部过期的情况
数字资源使用培训开始时间比导库时间早 30 分钟 结束时间晚 90 分钟 张三已经报名 可以用签到码 998877 测签到
人工智能专题讲座只有 2 个名额 并且已经被报满 用来测名额限制
校园摄影展是已取消状态

## 5 代码结构

### 5.1 分层

| 层 | 类 | 干什么 |
| --- | --- | --- |
| controller | `LoginServlet` `SignupServlet` `AdminActivityServlet` 等 | 取参数 判断登录和角色 调 service 返回 json |
| service | `UserService` `ActivityService` `SignupService` | 业务校验 抛 `ServiceException` 带错误码 |
| dao | `UserDao` `ActivityDao` `SignupDao` | 只写 sql 和结果映射 |
| model | `User` `Activity` `Signup` `Stat` | 普通实体类 字段 public |
| util | `Db` `Json` `Sessions` `Params` `Times` | 连接 序列化 session 参数 时间 |

sql 只在 dao 里出现 service 和 controller 不直接碰数据库

### 5.2 几个实现说明

登录成功后会把旧 session 销毁 再建新的 session 把用户对象放进去 防止 session 固定攻击
session 里不存密码 登录校验完就把密码字段清空
接口统一返回 `{"code":"...","message":"...","data":...}` 出错时 data 为 null
活动列表里的报名人数 剩余名额 能不能报名 能不能签到 都是查询的时候算好再返回 前端不自己算时间
`ActivityService.save` 同时处理新增和修改 有 id 就是修改 修改时如果人数上限小于已报名人数会拒绝
json 里的时间格式是 `yyyy-MM-dd HH:mm` 前端显示前会统一转一下

## 6 接口

所有接口返回

```json
{"code":"SUCCESS","message":"查询成功","data":null}
```

登录以后靠 Cookie 里的 JSESSIONID 识别用户 未登录返回 401 不是管理员访问后台接口返回 403

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| POST | /api/login | 公开 | 参数 username password |
| POST | /api/logout | 登录 | 退出 |
| GET | /api/me | 登录 | 当前登录用户 |
| GET | /api/activities | 登录 | 参数 keyword 可选 id 传 id 查详情 |
| GET | /api/signups | 登录 | 我的报名记录 |
| POST | /api/signups | 登录 | activityId 报名 action=cancel 取消报名 |
| POST | /api/checkin | 登录 | activityId code 签到 |
| GET | /api/admin/activities | 管理员 | 活动列表 带签到码 |
| POST | /api/admin/activities | 管理员 | action=save 新增或修改 action=cancel 取消 |
| GET | /api/admin/signups | 管理员 | activityId 查报名名单 |
| POST | /api/admin/signups | 管理员 | activityId username 补签 |
| GET | /api/admin/stats | 管理员 | 每个活动的报名数和签到数 |

主要错误码

| code | http | 含义 |
| --- | --- | --- |
| INVALID_PARAMETER | 400 | 参数不对 |
| INVALID_CREDENTIALS | 401 | 用户名或密码错 |
| UNAUTHORIZED | 401 | 没登录 |
| FORBIDDEN | 403 | 不是管理员 |
| NOT_FOUND | 400 | 活动不存在 |
| ALREADY_SIGNED | 400 | 已经报过名 |
| FULL | 400 | 名额满了 |
| SIGNUP_CLOSED | 400 | 不在报名时间 |
| NOT_SIGNED | 400 | 没有报名 |
| BAD_CODE | 400 | 签到码不对 |
| CHECKIN_CLOSED | 400 | 不在签到时间 |
| ALREADY_CHECKED | 400 | 已经签到过 |
| INTERNAL_ERROR | 500 | 服务器或数据库异常 |

## 7 部署

### 7.1 建库

用 run.bat 启动的话这一节可以跳过 脚本会自己在项目目录下启动 MySQL 并执行 init.sql

想用本机已经装好的 MySQL 就手动执行

```bat
mysql --protocol=TCP --host=127.0.0.1 --port=3306 --user=root --default-character-set=utf8mb4 < db/init.sql
```

脚本会建库 activity_system 建应用账号 activity_app 密码 ActivityApp2026 并插入演示数据
脚本可以重复执行 重复执行会把演示数据恢复成初始状态

### 7.2 环境变量

手动部署的时候要设置 用 run.bat 会自动设好不用管

应用只从环境变量读数据库配置

```bat
set "ACTIVITY_DB_URL=jdbc:mysql://127.0.0.1:3306/activity_system?useUnicode=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
set "ACTIVITY_DB_USER=activity_app"
set "ACTIVITY_DB_PASSWORD=ActivityApp2026"
```

改了端口或者密码 要同时改 `db/init.sql` 和这里 改完重启 Tomcat

### 7.3 打包

```bat
mvn clean package
```

生成 `target/activity_system.war`

### 7.4 部署到 Tomcat

1. 停掉 Tomcat
2. 删掉 `webapps/activity_system` 和 `webapps/activity_system.war`
3. 把 war 复制到 `%CATALINA_HOME%\webapps`
4. 在启动 Tomcat 的同一个命令行窗口里设置 7.2 的环境变量
5. `%CATALINA_HOME%\bin\startup.bat`

访问 http://localhost:8080/activity_system/

### 7.5 双击 run.bat

`run.bat` 会依次做这些事

- 找 JDK 和 MySQL 找不到会提示
- 在项目目录的 `.mysql` 下初始化一个 MySQL 实例 端口 3308 数据目录 `.mysql/data`
- 等 MySQL 起来 执行 `db/init.sql` 建库建表 每次启动都会把演示数据恢复成初始值
- 用 maven 打包 没装 maven 但是 target 里有 war 的话就直接用
- 复制 war 到项目下的 `.tomcat` 目录 用独立的 CATALINA_BASE 启动 不污染 Tomcat 安装目录
- 打开浏览器 关闭 Tomcat 后把它自己启动的 MySQL 也关掉

用之前先把 `CATALINA_HOME` 设成 Tomcat 9 的目录 例如

```bat
set "CATALINA_HOME=C:\Users\Lenovo\Documents\study\java\web\apache-tomcat-9.0.123"
run.bat
```

不用先启动 3306 的 MySQL 项目用的是自己的实例
如果 3308 已经被别的 MySQL 占用 脚本会直接复用 退出时也不会去关它
直接点窗口右上角关掉的话 MySQL 可能不会被关掉 下次运行会复用 3308 的实例

### 7.6 用 VSCode 打开

用 VSCode 打开项目根目录就行 已经放了 `.vscode/settings.json`

- `java.configuration.runtimes` 指向 `C:/Program Files/Java/jdk-11` 路径不一样的话改一下
- 装了 Extension Pack for Java 和 Maven for Java 以后 VSCode 会自动导入 Maven 项目 servlet 和 jdbc 的类就能补全了
- `pom.xml` 里 servlet-api 的 scope 是 provided 不会打进 war `mysql-connector-j` 会打进 `WEB-INF/lib`

## 8 测试记录

打包部署环境 JDK 11 Tomcat 9.0.123 MySQL 9.2.0 数据库用的是 run.bat 在 3308 端口启动的项目实例

| 编号 | 测试内容 | 结果 |
| --- | --- | --- |
| T01 | 20260001/123456 登录 | 200 返回张三 角色 student |
| T02 | admin/admin123 登录 | 200 返回管理员 |
| T03 | 密码错误 | 401 INVALID_CREDENTIALS |
| T04 | 学生访问 /api/admin/activities | 403 FORBIDDEN |
| T05 | 学生查活动列表 | 只返回 published 的活动 已取消的不出现 |
| T06 | 报名活动 1 再报一次 | 第一次成功 第二次 ALREADY_SIGNED |
| T07 | 报名已满的人工智能讲座 | FULL |
| T08 | 取消活动 2 的报名再重新报名 | 都成功 我的报名里状态正确 |
| T09 | 签到码错误 | BAD_CODE |
| T10 | 数字资源培训输 998877 签到 | 成功 再签一次 ALREADY_CHECKED |
| T11 | 管理员发布活动 签到码留空 | 发布成功 自动生成 6 位签到码 |
| T12 | 报名截止时间晚于活动开始 | INVALID_PARAMETER |
| T13 | 把已报名活动的容量改成 1 | INVALID_PARAMETER 容量不能小于已报名人数 |
| T14 | 管理员取消活动 | 学生列表不再显示 管理员列表状态是已取消 |
| T15 | 管理员给学生补签 再补一次 | 第一次成功 第二次 ALREADY_CHECKED |
| T16 | 退出后再调 /api/me | 401 UNAUTHORIZED |
| T17 | mvn clean package | BUILD SUCCESS |
| T18 | 部署到 Tomcat 9 访问 | 登录页和接口都正常 |
| T19 | 删掉 .mysql 和 .tomcat 以后直接运行 run.bat | 自动初始化 MySQL 建库 自动部署 Tomcat 登录和接口正常 退出后 3308 的 MySQL 一起关闭 |

页面没有写自动化测试 上面这些接口都用 PowerShell 的 Invoke-RestMethod 实际请求过一遍
前端的 js 用 node --check 检查过语法 打开页面时按 7.2 配好数据库 用演示账号登录就能点

## 9 说明

- 密码是明文存的 只是课程演示 真实项目要加盐哈希
- 没有连接池 每次请求新建连接 请求量大的时候需要换成连接池
- 报名是先查人数再插入 两步不在一个事务里 理论上并发报名可能超过人数上限 课程作业没有处理
- 签到码是固定 6 位数字 没有做防爆破
- 取消活动不会通知已经报名的人
- 列表没有分页 活动多了以后需要加分页
