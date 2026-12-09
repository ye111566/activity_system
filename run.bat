@echo off
chcp 65001 >nul
setlocal EnableExtensions
cd /d "%~dp0"
title 校园活动报名与签到系统

echo ============================================================
echo   校园活动报名与签到系统
echo   JDK 11+ / Tomcat 9 / MySQL / Servlet 4.0
echo ============================================================
echo.

rem ---------- 1.JDK ----------
if "%JAVA_HOME%"=="" set "JAVA_HOME=C:\Program Files\Java\jdk-11"
if not exist "%JAVA_HOME%\bin\java.exe" (
    echo [错误] 没有找到JDK,请把JAVA_HOME设置到JDK11或以上版本
    pause
    exit /b 1
)
set "PATH=%JAVA_HOME%\bin;%PATH%"
echo [信息] JAVA_HOME=%JAVA_HOME%

rem ---------- 2.找MySQL ----------
set "MYSQLD="
for /f "delims=" %%I in ('where mysqld 2^>nul') do if not defined MYSQLD set "MYSQLD=%%I"
if not defined MYSQLD if defined MYSQL_HOME if exist "%MYSQL_HOME%\bin\mysqld.exe" set "MYSQLD=%MYSQL_HOME%\bin\mysqld.exe"
if not defined MYSQLD if exist "C:\Program Files\MySQL\MySQL Server 9.2\bin\mysqld.exe" set "MYSQLD=C:\Program Files\MySQL\MySQL Server 9.2\bin\mysqld.exe"
if not defined MYSQLD (
    for /d %%D in ("C:\Program Files\MySQL\MySQL Server *") do (
        if exist "%%~fD\bin\mysqld.exe" set "MYSQLD=%%~fD\bin\mysqld.exe"
    )
)
if not defined MYSQLD (
    echo [错误] 没有找到MySQL,请安装MySQL8.0以上版本或者设置MYSQL_HOME
    pause
    exit /b 1
)
for %%I in ("%MYSQLD%") do set "MYSQL_BIN=%%~dpI"
for %%I in ("%MYSQL_BIN%..") do set "MYSQL_SERVER_HOME=%%~fI"
if not exist "%MYSQL_SERVER_HOME%\bin\mysql.exe" (
    echo [错误] MySQL目录不对: %MYSQL_SERVER_HOME%
    pause
    exit /b 1
)
set "MYSQL=%MYSQL_SERVER_HOME%\bin\mysql.exe"
set "MYSQLADMIN=%MYSQL_SERVER_HOME%\bin\mysqladmin.exe"
set "MYSQL_BASE=%~dp0.mysql"
set "MYSQL_DATA=%MYSQL_BASE%\data"
set "MYSQL_LOG=%MYSQL_BASE%\mysql-error.log"
set "MYSQL_PORT=3308"
set "STARTED_MYSQL=0"
echo [信息] MYSQL_HOME=%MYSQL_SERVER_HOME%

netstat -ano | findstr /C:":%MYSQL_PORT% " | findstr /C:"LISTENING" >nul
if not errorlevel 1 (
    echo [信息] %MYSQL_PORT%端口已经有MySQL在跑,直接用它
    goto :mysql_ready
)

echo [1/4] 初始化项目MySQL...
if not exist "%MYSQL_BASE%" mkdir "%MYSQL_BASE%"
if not exist "%MYSQL_DATA%\mysql" (
    "%MYSQLD%" --no-defaults --initialize-insecure --basedir="%MYSQL_SERVER_HOME%" --datadir="%MYSQL_DATA%" --console > "%MYSQL_LOG%" 2>&1
    if errorlevel 1 (
        echo [错误] MySQL初始化失败,看 %MYSQL_LOG%
        goto :fail
    )
)
start "ActivitySystemMySQL" /min "%MYSQLD%" --no-defaults --basedir="%MYSQL_SERVER_HOME%" --datadir="%MYSQL_DATA%" --port=%MYSQL_PORT% --bind-address=127.0.0.1 --mysqlx=0 --log-error="%MYSQL_LOG%"
set "STARTED_MYSQL=1"

set /a MYSQL_TRIES=0
:wait_mysql
"%MYSQLADMIN%" --no-defaults --protocol=TCP --host=127.0.0.1 --port=%MYSQL_PORT% --user=root --connect-timeout=2 ping >nul 2>&1
if not errorlevel 1 goto :mysql_ready
set /a MYSQL_TRIES+=1
if %MYSQL_TRIES% GEQ 40 (
    echo [错误] MySQL 40秒内没有启动,看 %MYSQL_LOG%
    goto :fail
)
timeout /t 1 /nobreak >nul
goto :wait_mysql

:mysql_ready
echo [2/4] 检查数据库结构...
"%MYSQL%" --no-defaults --protocol=TCP --host=127.0.0.1 --port=%MYSQL_PORT% --user=root --default-character-set=utf8mb4 < "%~dp0db\init.sql" > "%MYSQL_LOG%.init" 2>&1
if errorlevel 1 (
    echo [错误] 导入db\init.sql失败,看 %MYSQL_LOG%.init
    echo        如果%MYSQL_PORT%端口是别的MySQL而且root有密码 先把它关掉再运行
    goto :fail
)
echo [信息] 数据库结构已就绪 原有数据会保留

rem ---------- 3.编译 ----------
echo [3/4] 编译打包...
set "MVN="
for /f "delims=" %%I in ('where mvn 2^>nul') do if not defined MVN set "MVN=%%I"
if not defined MVN if defined MAVEN_HOME if exist "%MAVEN_HOME%\bin\mvn.cmd" set "MVN=%MAVEN_HOME%\bin\mvn.cmd"
if not defined MVN if exist "%~dp0tools\apache-maven-3.9.11\bin\mvn.cmd" set "MVN=%~dp0tools\apache-maven-3.9.11\bin\mvn.cmd"
if defined MVN (
    call "%MVN%" -q clean package
    if errorlevel 1 (
        echo [错误] maven打包失败,看上面的报错
        goto :fail
    )
) else (
    if not exist "target\activity_system.war" (
        echo [错误] 没有找到maven,也没有target\activity_system.war
        echo        请安装maven3.8以上版本 或者先手动执行mvn clean package
        goto :fail
    )
    echo [提示] 没有找到maven,直接用target里现成的war
)
if not exist "target\activity_system.war" (
    echo [错误] 没有生成target\activity_system.war
    goto :fail
)

rem ---------- 4.部署 ----------
if "%CATALINA_HOME%"=="" (
    echo [错误] 没有设置CATALINA_HOME,请把它设置到Tomcat9目录
    goto :fail
)
if not exist "%CATALINA_HOME%\RELEASE-NOTES" (
    echo [错误] %CATALINA_HOME% 看起来不是Tomcat目录
    goto :fail
)
findstr /C:"Apache Tomcat Version 9.0" "%CATALINA_HOME%\RELEASE-NOTES" >nul 2>&1
if errorlevel 1 (
    echo [错误] 需要Tomcat9,当前的CATALINA_HOME不是9.0版本
    goto :fail
)
if not exist "%CATALINA_HOME%\lib\servlet-api.jar" (
    echo [错误] %CATALINA_HOME% 不是Tomcat9
    goto :fail
)

echo [4/4] 部署到Tomcat...
set "CATALINA_BASE=%~dp0.tomcat"
if not exist "%CATALINA_BASE%" mkdir "%CATALINA_BASE%"
if not exist "%CATALINA_BASE%\conf\server.xml" (
    xcopy "%CATALINA_HOME%\conf" "%CATALINA_BASE%\conf\" /E /I /Q /Y >nul
)
if exist "%CATALINA_BASE%\conf\Catalina" rmdir /s /q "%CATALINA_BASE%\conf\Catalina"
for %%D in (logs temp webapps work) do (
    if not exist "%CATALINA_BASE%\%%D" mkdir "%CATALINA_BASE%\%%D"
)
netstat -ano | findstr ":8080 " | findstr "LISTENING" >nul
if not errorlevel 1 (
    echo [错误] 8080 已经被占用, 很可能是上一次的 Tomcat 没有关
    echo        先在旧的 run.bat 窗口按 Ctrl+C
    echo        或者执行下面两条命令关掉旧 Tomcat:
    echo        set "CATALINA_HOME=%CATALINA_HOME%"
    echo        set "CATALINA_BASE=%CATALINA_BASE%"
    echo        "%CATALINA_HOME%\bin\shutdown.bat"
    goto :fail
)
netstat -ano | findstr ":8005 " | findstr "LISTENING" >nul
if not errorlevel 1 (
    echo [错误] 8005 已经被占用, 很可能是上一次的 Tomcat 没有关
    echo        先在旧的 run.bat 窗口按 Ctrl+C 再重新运行
    goto :fail
)
if exist "%CATALINA_BASE%\webapps\activity_system" rmdir /s /q "%CATALINA_BASE%\webapps\activity_system"
if exist "%CATALINA_BASE%\webapps\activity_system.war" del /q "%CATALINA_BASE%\webapps\activity_system.war"
copy /y "target\activity_system.war" "%CATALINA_BASE%\webapps\activity_system.war" >nul

set "ACTIVITY_DB_URL=jdbc:mysql://127.0.0.1:%MYSQL_PORT%/activity_system?useUnicode=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
set "ACTIVITY_DB_USER=activity_app"
set "ACTIVITY_DB_PASSWORD=ActivityApp2026"
set "CATALINA_OPTS=-Dfile.encoding=UTF-8 %CATALINA_OPTS%"

echo.
echo   地址:   http://localhost:8080/activity_system/
echo   学生:   自己注册或者管理员创建
echo   管理员: admin / admin123
echo   数据库: 127.0.0.1:%MYSQL_PORT%/activity_system
echo   按Ctrl+C会一起停止Tomcat和MySQL
echo.

if not defined ACTIVITY_NO_BROWSER (
    start "" cmd /c "timeout /t 6 /nobreak >nul & explorer http://localhost:8080/activity_system/"
)
call "%CATALINA_HOME%\bin\catalina.bat" run

echo.
echo Tomcat已停止
if "%STARTED_MYSQL%"=="1" (
    echo 正在关闭项目MySQL...
    "%MYSQLADMIN%" --no-defaults --protocol=TCP --host=127.0.0.1 --port=%MYSQL_PORT% --user=root shutdown >nul 2>&1
)
pause
exit /b 0

:fail
if "%STARTED_MYSQL%"=="1" (
    echo 正在关闭项目MySQL...
    "%MYSQLADMIN%" --no-defaults --protocol=TCP --host=127.0.0.1 --port=%MYSQL_PORT% --user=root shutdown >nul 2>&1
)
pause
exit /b 1
