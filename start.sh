#!/bin/bash

echo "========================================"
echo "日志文件查看系统 - 启动脚本"
echo "========================================"

# 检查JDK
if ! command -v java &> /dev/null; then
    echo "错误: 未找到Java，请先安装JDK 11或更高版本"
    exit 1
fi

echo "Java版本:"
java -version

# 检查Maven
if ! command -v mvn &> /dev/null; then
    echo "警告: 未找到Maven，请确保已编译打包"
else
    echo ""
    echo "开始编译打包..."
    mvn clean package -DskipTests
    
    if [ $? -ne 0 ]; then
        echo "错误: 编译失败"
        exit 1
    fi
fi

echo ""
echo "启动应用..."
echo "========================================"

# 启动应用
java -jar target/log-viewer-1.0.0.jar

echo ""
echo "应用已停止"
