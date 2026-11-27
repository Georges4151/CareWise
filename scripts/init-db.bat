@echo off
chcp 65001 >nul
setlocal

rem ============================================================
rem  居家养老智能咨询客服系统 - 数据库初始化脚本
rem  用法: init-db.bat [用户名] [密码] [主机] [端口]
rem  示例: init-db.bat
rem        init-db.bat root 123456
rem        init-db.bat root 123456 127.0.0.1 3306
rem  说明: 依次执行 sql\eldercare.sql（建表）与 sql\eldercare-data.sql（演示数据），
rem        两个脚本都可重复执行，不会产生重复数据。
rem ============================================================

set "SQL_DIR=%~dp0..\sql"

set "DB_USER=%~1"
if "%DB_USER%"=="" set "DB_USER=root"
set "DB_PASSWORD=%~2"
set "DB_HOST=%~3"
if "%DB_HOST%"=="" set "DB_HOST=127.0.0.1"
set "DB_PORT=%~4"
if "%DB_PORT%"=="" set "DB_PORT=3306"

set "PWD_OPT="
if not "%DB_PASSWORD%"=="" set "PWD_OPT=-p%DB_PASSWORD%"

echo ============================================================
echo   居家养老智能咨询客服系统 - 数据库初始化
echo ============================================================
echo   连接账号: %DB_USER%@%DB_HOST%:%DB_PORT%
echo   脚本目录: %SQL_DIR%
echo.

where mysql >nul 2>nul
if errorlevel 1 (
    echo [错误] 未检测到 mysql 命令。
    echo        请先安装 MySQL，并把 MySQL 的 bin 目录加入系统 PATH，
    echo        或直接在 MySQL 安装目录的 bin 下运行本脚本。
    echo.
    pause
    exit /b 1
)

if not exist "%SQL_DIR%\eldercare.sql" (
    echo [错误] 找不到建表脚本: %SQL_DIR%\eldercare.sql
    echo.
    pause
    exit /b 1
)

if not exist "%SQL_DIR%\eldercare-data.sql" (
    echo [错误] 找不到演示数据脚本: %SQL_DIR%\eldercare-data.sql
    echo.
    pause
    exit /b 1
)

echo [1/2] 正在创建数据库和表结构 ...
mysql -h %DB_HOST% -P %DB_PORT% -u %DB_USER% %PWD_OPT% --default-character-set=utf8mb4 < "%SQL_DIR%\eldercare.sql"
if errorlevel 1 (
    echo.
    echo [失败] 建表脚本执行出错，请检查:
    echo        1. MySQL 服务是否已启动
    echo        2. 账号密码是否正确（本脚本默认 root + 空密码）
    echo        3. 端口是否被占用或修改
    echo.
    pause
    exit /b 2
)

echo [2/2] 正在写入演示数据 ...
mysql -h %DB_HOST% -P %DB_PORT% -u %DB_USER% %PWD_OPT% --default-character-set=utf8mb4 < "%SQL_DIR%\eldercare-data.sql"
if errorlevel 1 (
    echo.
    echo [失败] 演示数据脚本执行出错，请查看上方 MySQL 的报错信息。
    echo.
    pause
    exit /b 3
)

echo.
echo [完成] 数据库 eldercare 初始化成功。
echo        管理员: admin / 123456
echo        客服:   kf001、kf002 / 123456
echo        老人:   13800000001、13800000002、13800000003 / 123456
echo.
pause
endlocal
