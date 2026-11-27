@echo off
chcp 65001 >nul
setlocal

rem ============================================================
rem  居家养老智能咨询客服系统 - 本地大模型启动脚本（Ollama）
rem  作用: 把模型目录固定到项目下的 ollama-models，再执行 ollama serve
rem  默认接口: http://127.0.0.1:11434（OpenAI 兼容路径 /v1）
rem  首次使用需要另开一个窗口下载模型:
rem    ollama pull qwen2.5:3b   对话模型
rem    ollama pull bge-m3       向量模型
rem  不启动本服务也能跑系统，AI 问答会走 MySQL 关键词检索兜底
rem ============================================================

for %%I in ("%~dp0..\ollama-models") do set "OLLAMA_MODELS=%%~fI"

if not exist "%OLLAMA_MODELS%" (
    mkdir "%OLLAMA_MODELS%" >nul 2>nul
    if errorlevel 1 (
        echo [错误] 无法创建模型目录: %OLLAMA_MODELS%
        echo        请检查磁盘空间或目录权限后重试。
        echo.
        pause
        exit /b 1
    )
    echo [准备] 已创建模型目录: %OLLAMA_MODELS%
)

echo ============================================================
echo   居家养老系统 - 本地大模型启动（Ollama）
echo   模型目录: %OLLAMA_MODELS%
echo   服务地址: http://127.0.0.1:11434
echo ============================================================
echo.

netstat -an | findstr /C:":11434" | findstr /C:"LISTENING" >nul 2>nul
if not errorlevel 1 (
    echo [提示] 检测到 11434 端口已在监听，Ollama 应该已经在运行了，无需重复启动。
    echo        可直接在后台「参数配置 - 模型设置」里使用本地模型。
    echo.
    pause
    exit /b 0
)

where ollama >nul 2>nul
if errorlevel 1 (
    echo [错误] 未检测到 ollama 命令。
    echo        请先安装 Ollama 并重新打开命令行窗口；
    echo        装不上也没关系，可在后台「参数配置 - 模型设置」里改用厂商模型。
    echo.
    pause
    exit /b 1
)

echo [首次使用] 请另开一个命令行窗口执行下面两条命令下载模型（只需一次）:
echo    ollama pull qwen2.5:3b
echo    ollama pull bge-m3
echo.
echo 正在启动 ollama serve，启动后请保持本窗口不要关闭 ...
echo.

call ollama serve

echo.
echo [提示] Ollama 进程已退出。若是异常退出，请查看上方报错信息。
echo.
pause
endlocal
