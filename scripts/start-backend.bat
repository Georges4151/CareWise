@echo off
chcp 65001 >nul
setlocal

rem ============================================================
rem  居家养老智能咨询客服系统 - 后端启动脚本（Spring Boot）
rem  启动前请确认:
rem    1. MySQL 已启动，并已执行 scripts\init-db.bat 初始化数据库
rem    2. Redis 已启动（默认 127.0.0.1:6379）
rem  可用环境变量覆盖配置（不设置则用 application.yml 的默认值）:
rem    DB_HOST         数据库地址       默认 127.0.0.1
rem    DB_PORT         数据库端口       默认 3306
rem    DB_NAME         数据库名         默认 eldercare
rem    DB_USERNAME     数据库账号       默认 root
rem    DB_PASSWORD     数据库密码       默认空
rem    REDIS_HOST      Redis 地址       默认 127.0.0.1
rem    REDIS_PORT      Redis 端口       默认 6379
rem    REDIS_PASSWORD  Redis 密码       默认空
rem  说明: 大模型与向量检索配置在后台「参数配置-模型设置」里改，不再用环境变量
rem  用法示例: 在命令行先 set DB_PASSWORD=你的密码，再运行本脚本
rem ============================================================

cd /d "%~dp0..\eldercare-server"
if errorlevel 1 (
    echo [错误] 无法进入后端目录 eldercare-server
    echo.
    pause
    exit /b 1
)

echo ============================================================
echo   居家养老系统 - 后端启动
echo   工作目录: %CD%
echo   接口地址: http://localhost:8080
echo   接口文档: http://localhost:8080/swagger-ui.html
echo ============================================================
echo.

where mvn >nul 2>nul
if errorlevel 1 goto :run_jar

echo [方式一] 检测到 Maven，使用源码启动: mvn spring-boot:run
echo.
call mvn spring-boot:run
goto :end

:run_jar
echo [方式二] 未检测到 Maven，尝试运行已打包的 jar。
if exist "target\eldercare-server-1.0.0.jar" (
    echo 执行: java -jar target\eldercare-server-1.0.0.jar
    echo.
    java -jar "target\eldercare-server-1.0.0.jar"
) else (
    echo [错误] 未找到 target\eldercare-server-1.0.0.jar
    echo        请先执行: mvn clean package -DskipTests
    echo.
    pause
    exit /b 1
)

:end
echo.
echo [提示] 后端进程已退出。若是异常退出，请查看上方报错信息。
echo.
pause
endlocal
