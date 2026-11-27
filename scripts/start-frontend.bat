@echo off
chcp 65001 >nul
setlocal

rem ============================================================
rem  居家养老智能咨询客服系统 - 前端启动脚本（Vue3 + Vite）
rem  首次运行会自动执行 npm install（需要联网，耗时较长）
rem  启动前请确认后端已在 http://localhost:8080 运行
rem ============================================================

cd /d "%~dp0..\eldercare-web"
if errorlevel 1 (
    echo [错误] 无法进入前端目录 eldercare-web
    echo.
    pause
    exit /b 1
)

echo ============================================================
echo   居家养老系统 - 前端启动
echo   工作目录: %CD%
echo   访问地址: http://localhost:5173
echo ============================================================
echo.

where npm >nul 2>nul
if errorlevel 1 (
    echo [错误] 未检测到 npm 命令。
    echo        请先安装 Node.js（建议 18 及以上版本），安装后重新打开命令行窗口。
    echo.
    pause
    exit /b 1
)

if not exist "node_modules" (
    echo [1/2] 未发现 node_modules，正在安装依赖 ...
    echo.
    call npm install
    if errorlevel 1 (
        echo.
        echo [失败] npm install 执行失败，请检查网络或 npm 镜像配置后重试。
        echo.
        pause
        exit /b 2
    )
) else (
    echo [1/2] 已检测到 node_modules，跳过依赖安装。
)

echo [2/2] 正在启动开发服务器 ...
echo.
call npm run dev

echo.
echo [提示] 前端进程已退出。
echo.
pause
endlocal
