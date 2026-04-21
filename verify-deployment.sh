#!/bin/bash

# Flow Worker 部署验证脚本
# 检查所有必需的文件和配置是否正确

set -e

echo "=========================================="
echo "Flow Worker 部署验证"
echo "=========================================="
echo ""

# 颜色定义
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# 计数器
TOTAL=0
PASSED=0
FAILED=0

# 验证函数
check_file() {
    local file=$1
    local description=$2
    TOTAL=$((TOTAL + 1))
    
    if [ -f "$file" ]; then
        local size=$(du -h "$file" | cut -f1)
        echo -e "${GREEN}✓${NC} $file ($size) - $description"
        PASSED=$((PASSED + 1))
    else
        echo -e "${RED}✗${NC} $file - $description [文件不存在]"
        FAILED=$((FAILED + 1))
    fi
}

check_directory() {
    local dir=$1
    local description=$2
    TOTAL=$((TOTAL + 1))
    
    if [ -d "$dir" ]; then
        local count=$(find "$dir" -type f | wc -l)
        echo -e "${GREEN}✓${NC} $dir (包含 $count 个文件) - $description"
        PASSED=$((PASSED + 1))
    else
        echo -e "${RED}✗${NC} $dir - $description [目录不存在]"
        FAILED=$((FAILED + 1))
    fi
}

# 开始检查

echo "📄 文档文件"
echo "───────────────────"
check_file "README.md" "项目完整文档"
check_file "AGENTS.md" "AI 代理指南"
check_file "DEPLOYMENT.md" "详细部署指南"
check_file "DEPLOYMENT_SUMMARY.md" "部署总结"
echo ""

echo "🐳 容器配置"
echo "───────────────────"
check_file "docker-compose.yml" "Docker Compose 编排配置"
check_file "Dockerfile" "Docker 镜像定义"
echo ""

echo "📊 工作流定义"
echo "───────────────────"
check_file "cloud_host_workflow.bpmn" "基础云主机管理工作流"
check_file "cloud_host_roaming_workflow.bpmn" "漫游迁移工作流"
echo ""

echo "🔧 脚本文件"
echo "───────────────────"
check_file "deploy.sh" "工作流部署脚本"
check_file "start_roaming_migration.sh" "启动漫游迁移脚本"
check_file "verify-deployment.sh" "部署验证脚本（本脚本）"
echo ""

echo "⚙️  配置文件"
echo "───────────────────"
check_file "pom.xml" "Maven 项目配置"
check_file ".gitignore" "Git 忽略文件"
check_file "src/main/resources/application.yml" "Spring Boot 应用配置"
echo ""

echo "📁 源代码目录"
echo "───────────────────"
check_directory "src/main/java/com/example/worker" "Flow Worker Java 源代码"
check_directory "src/main/resources" "资源文件"
echo ""

echo "=========================================="
echo "验证结果总结"
echo "=========================================="
echo "总检查数：$TOTAL"
echo -e "${GREEN}通过：$PASSED${NC}"
echo -e "${RED}失败：$FAILED${NC}"
echo ""

if [ $FAILED -eq 0 ]; then
    echo -e "${GREEN}✅ 所有检查通过！项目已准备好部署。${NC}"
    echo ""
    echo "下一步操作："
    echo "  1. 阅读 README.md 了解项目"
    echo "  2. 参考 DEPLOYMENT.md 进行部署"
    echo "  3. 运行 'docker-compose up -d' 启动服务"
    echo "  4. 访问 http://localhost:8080/camunda 监控"
    echo ""
    exit 0
else
    echo -e "${RED}❌ 检查发现 $FAILED 个问题需要解决。${NC}"
    echo ""
    echo "请检查上述标记为 [✗] 的文件。"
    echo ""
    exit 1
fi
