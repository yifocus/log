@echo off
chcp 65001 >nul
echo ========================================
echo 日志文件查看系统 - 启动脚本
echo ========================================

REM 检查JDK
where java >nul 2>nul
if %ERRORLEVEL% NEQ 0 (
    echo 错误: 未找到Java，请先安装JDK 11或更高版本
    pause
    exit /b 1
)

echo Java版本:
java -version

REM 检查Maven
where mvn >nul 2>nul
if %ERRORLEVEL% NEQ 0 (
    echo 警告: 未找到Maven，请确保已编译打包
) else (
    echo.
    echo 开始编译打包...
    call mvn clean package -DskipTests
    
    if %ERRORLEVEL% NEQ 0 (
        echo 错误: 编译失败
        pause
        exit /b 1
    )
)

echo.
echo 启动应用...
echo ========================================
echo.

REM 启动应用
java -jar target\log-viewer-1.0.0.jar

echo.
echo 应用已停止
pause
