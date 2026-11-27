@echo off
chcp 65001 >nul
setlocal

rem ============================================================
rem  居家养老智能咨询客服系统 - 本地向量库启动脚本（ChromaDB）
rem  通过 python 包 chromadb 的 chroma 命令启动
rem  数据目录: 项目下的 chroma-data
rem  服务地址: http://127.0.0.1:8000
rem  未安装时先执行: pip install chromadb
rem  不启动本服务也能跑系统，AI 问答会走 MySQL 关键词检索兜底
rem ============================================================

for %%I in ("%~dp0..\chroma-data") do set "CHROMA_DATA=%%~fI"

if not exist "%CHROMA_DATA%" (
    mkdir "%CHROMA_DATA%" >nul 2>nul
    if errorlevel 1 (
        echo [错误] 无法创建数据目录: %CHROMA_DATA%
        echo        请检查磁盘空间或目录权限后重试。
        echo.
        pause
        exit /b 1
    )
    echo [准备] 已创建数据目录: %CHROMA_DATA%
)

echo ============================================================
echo   居家养老系统 - 本地向量库启动（ChromaDB）
echo   数据目录: %CHROMA_DATA%
echo   服务地址: http://127.0.0.1:8000
echo ============================================================
echo.

where chroma >nul 2>nul
if errorlevel 1 (
    echo [错误] 未检测到 chroma 命令。
    echo        请先执行: pip install chromadb
    echo        若已安装仍提示找不到，请把 Python 的 Scripts 目录加入 PATH
    echo        后重新打开命令行窗口；不装也可以在后台改用关键词检索兜底。
    echo.
    pause
    exit /b 1
)

netstat -an | findstr /C:":8000" | findstr /C:"LISTENING" >nul 2>nul
if not errorlevel 1 (
    echo [提示] 8000 端口已被占用，可能是 ChromaDB 已经在运行，或被其他程序占用。
    echo        如已在运行无需重复启动；否则请先释放 8000 端口再试。
    echo.
    pause
    exit /b 0
)

echo 正在启动 ChromaDB，启动后请保持本窗口不要关闭 ...
echo.

call chroma run --path "%CHROMA_DATA%" --host 127.0.0.1 --port 8000

echo.
echo [提示] ChromaDB 进程已退出。若是异常退出，请查看上方报错信息。
echo.
pause
endlocal
