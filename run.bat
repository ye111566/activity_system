@echo off
chcp 65001 >nul
setlocal EnableExtensions
cd /d "%~dp0"
title 校园活动报名与签到系统

if "%JAVA_HOME%"=="" set "JAVA_HOME=C:\Program Files\Java\jdk-11"
if not exist "%JAVA_HOME%\bin\java.exe" (
    echo [错误] 没找到JDK 11或以上版本,请设置JAVA_HOME
    pause
    exit /b 1
)

if "%CATALINA_HOME%"=="" (
    echo [错误] 没找到Tomcat,请把CATALINA_HOME设置到Tomcat9目录
    pause
    exit /b 1
)
if not exist "%CATALINA_HOME%\lib\servlet-api.jar" (
    echo [错误] %CATALINA_HOME% 不是Tomcat9目录
    pause
    exit /b 1
)

set "ACTIVITY_DB_URL=jdbc:mysql://127.0.0.1:3306/activity_system?useUnicode=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
set "ACTIVITY_DB_USER=activity_app"
set "ACTIVITY_DB_PASSWORD=ActivityApp2026"
set "CATALINA_OPTS=-Dfile.encoding=UTF-8 %CATALINA_OPTS%"

netstat -ano | findstr /C:":3306 " | findstr /C:"LISTENING" >nul
if errorlevel 1 (
    echo [警告] 3306端口没有监听,请先启动MySQL并执行db\init.sql
    pause
)

echo [1/3] 编译打包
if not exist "target" mkdir "target"
where mvn >nul 2>&1
if errorlevel 1 (
    if exist "target\activity_system.war" (
        echo [提示] 没装maven,直接用target里现成的war
    ) else (
        echo [错误] 需要先安装maven3.8以上版本
        pause
        exit /b 1
    )
) else (
    call mvn -q clean package
    if errorlevel 1 (
        echo [错误] maven打包失败,看上面的报错
        pause
        exit /b 1
    )
)
if not exist "target\activity_system.war" (
    echo [错误] 没有生成target\activity_system.war
    pause
    exit /b 1
)

echo [2/3] 部署到Tomcat
set "CATALINA_BASE=%~dp0.tomcat"
if not exist "%CATALINA_BASE%" mkdir "%CATALINA_BASE%"
if not exist "%CATALINA_BASE%\conf\server.xml" (
    xcopy "%CATALINA_HOME%\conf" "%CATALINA_BASE%\conf\" /E /I /Q /Y >nul
)
if exist "%CATALINA_BASE%\conf\Catalina" rmdir /s /q "%CATALINA_BASE%\conf\Catalina"
for %%D in (logs temp webapps work) do (
    if not exist "%CATALINA_BASE%\%%D" mkdir "%CATALINA_BASE%\%%D"
)
if exist "%CATALINA_BASE%\webapps\activity_system" rmdir /s /q "%CATALINA_BASE%\webapps\activity_system"
if exist "%CATALINA_BASE%\webapps\activity_system.war" del /q "%CATALINA_BASE%\webapps\activity_system.war"
copy /y "target\activity_system.war" "%CATALINA_BASE%\webapps\activity_system.war" >nul

echo [3/3] 启动Tomcat
echo.
echo   地址:   http://localhost:8080/activity_system/
echo   学生:   20260001 / 123456
echo   管理员: admin / admin123
echo   数据库: 127.0.0.1:3306/activity_system
echo   关闭这个窗口或者按Ctrl+C就停止Tomcat
echo.

start "" cmd /c "timeout /t 6 /nobreak >nul & explorer http://localhost:8080/activity_system/"
call "%CATALINA_HOME%\bin\catalina.bat" run

echo.
echo Tomcat已停止
pause
exit /b 0
