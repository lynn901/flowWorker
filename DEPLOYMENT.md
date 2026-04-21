# Flow Worker 本地容器部署指南

本文档提供详细的步骤来使用 Docker Compose 在本地部署完整的 Flow Worker 环境。

## 前置条件

### 检查依赖工具

确保已安装以下工具：

```bash
# 检查 Docker
docker --version
# 预期输出：Docker version 20.10.0 或更高版本

# 检查 Docker Compose
docker-compose --version
# 预期输出：Docker Compose version 1.29.0 或更高版本
```

如果未安装，请根据你的操作系统安装：
- **Windows/macOS**：安装 [Docker Desktop](https://www.docker.com/products/docker-desktop)
- **Linux**：按照 [Docker 官方文档](https://docs.docker.com/engine/install/) 安装

### 系统资源

- **CPU**：至少 2 核
- **RAM**：至少 4 GB
- **磁盘空间**：至少 5 GB（用于 Docker 镜像和数据库）

## 快速启动

### 1. 构建 Flow Worker 镜像

```bash
cd /home/yuan/flowWorker

# 构建 Docker 镜像
docker build -t flow-worker:1.0.0 .

# 验证镜像构建成功
docker images | grep flow-worker
```

**预期输出**：
```
REPOSITORY      TAG         IMAGE ID       CREATED         SIZE
flow-worker     1.0.0       abc123def456   2 seconds ago    450MB
```

### 2. 启动完整环境

```bash
# 从项目根目录启动所有服务（Camunda + Flow Worker）
docker-compose up -d

# 显示启动过程（可选）
# docker-compose up  # 不加 -d 以看到实时日志
```

### 3. 验证服务状态

```bash
# 查看所有容器状态
docker-compose ps

# 预期输出示例：
# NAME                COMMAND             STATUS           PORTS
# camunda-engine      catalina.sh run     Up (healthy)    0.0.0.0:8080->8080/tcp
# flow-worker         java ... app.jar    Up (healthy)    0.0.0.0:8081->8080/tcp
```

### 4. 访问 Camunda Cockpit 监控界面

在浏览器中打开：**http://localhost:8080/camunda/app/cockpit**

使用以下凭证登录：
- **用户名**：`demo`
- **密码**：`demo`

## 部署后操作

### 查看实时日志

```bash
# 查看所有容器日志
docker-compose logs -f

# 只查看 Flow Worker 日志
docker-compose logs -f flow-worker

# 只查看 Camunda 引擎日志
docker-compose logs -f camunda

# 查看最近 100 行日志
docker-compose logs -f --tail 100 flow-worker
```

### 访问各个服务

| 服务 | URL | 用户名 | 密码 |
|------|-----|--------|------|
| Camunda Cockpit（流程监控） | http://localhost:8080/camunda/app/cockpit | demo | demo |
| Camunda Tasklist（任务管理） | http://localhost:8080/camunda/app/tasklist | demo | demo |
| Camunda Admin（用户管理） | http://localhost:8080/camunda/app/admin | demo | demo |
| Flow Worker REST API | http://localhost:8081/engine-rest | - | - |

### 部署工作流

在容器运行状态下，部署工作流定义：

```bash
# 方式 1：使用 deploy.sh 脚本
chmod +x deploy.sh
./deploy.sh

# 方式 2：手动使用 curl 部署
# 部署基础工作流
curl -u admin:admin \
  -X POST http://localhost:8080/engine-rest/deployment/create \
  -F "deployment-name=CloudHostWorkflow" \
  -F "enable-duplicate-filtering=true" \
  -F "deploy-changed-only=true" \
  -F "data=@cloud_host_workflow.bpmn"

# 部署漫游迁移工作流
curl -u admin:admin \
  -X POST http://localhost:8080/engine-rest/deployment/create \
  -F "deployment-name=CloudHostRoamingWorkflow" \
  -F "enable-duplicate-filtering=true" \
  -F "deploy-changed-only=true" \
  -F "data=@cloud_host_roaming_workflow.bpmn"
```

### 启动工作流实例

```bash
# 启动基础工作流
curl -X POST \
  -H "Content-Type: application/json" \
  http://localhost:8080/engine-rest/process-definition/key/cloud-host-workflow/start

# 启动漫游迁移工作流
curl -X POST \
  -H "Content-Type: application/json" \
  -d '{"variables": {"hostId": {"value": "test-host-001"}}}' \
  http://localhost:8080/engine-rest/process-definition/key/cloud-host-roaming-workflow/start

# 或使用提供的脚本
./start_roaming_migration.sh my-host-001
```

## 故障排除

### 问题 1：容器无法启动

**症状**：`docker-compose ps` 显示容器状态为 `Exited`

**解决方案**：
```bash
# 查看详细错误日志
docker-compose logs camunda
docker-compose logs flow-worker

# 清空并重新启动
docker-compose down -v  # 删除容器和卷
docker-compose up -d    # 重新启动
```

### 问题 2：Flow Worker 无法连接 Camunda

**症状**：Flow Worker 日志显示连接错误

**原因**：可能 Camunda 引擎还未完全启动

**解决方案**：
```bash
# 检查 Camunda 健康状态
curl -u admin:admin http://localhost:8080/engine-rest/engine

# 如果返回 500 错误，等待 Camunda 完全启动（通常 30-60 秒）
# 查看 Camunda 启动日志
docker-compose logs camunda | grep -i "tomcat\|started\|error"
```

### 问题 3：端口被占用

**症状**：`docker-compose up` 出现 `port is already in use` 错误

**解决方案**：
```bash
# 查看占用端口的进程
lsof -i :8080
lsof -i :8081

# 停止占用端口的进程（Linux/macOS）
kill -9 <PID>

# 或修改 docker-compose.yml 中的端口映射
# 例如，将 8080 改为 18080：
# ports:
#   - "18080:8080"
```

### 问题 4：磁盘空间不足

**症状**：Docker 报告磁盘空间不足

**解决方案**：
```bash
# 清理未使用的 Docker 资源
docker system prune -a --volumes

# 查看 Docker 磁盘使用情况
docker system df
```

## 性能优化

### 扩展 Flow Worker 实例

启动多个 Flow Worker 实例以处理更多并发任务：

```bash
# 启动 3 个 Flow Worker 实例
docker-compose up -d --scale flow-worker=3

# 查看所有实例
docker-compose ps
```

### 调整内存和 CPU 限制

编辑 `docker-compose.yml`，在 services 下的相应服务添加：

```yaml
services:
  flow-worker:
    deploy:
      resources:
        limits:
          cpus: '2'
          memory: 2G
        reservations:
          cpus: '1'
          memory: 1G
```

## 停止和清理

### 停止服务（保留数据）

```bash
# 停止所有容器
docker-compose stop

# 重新启动（保持数据）
docker-compose start
```

### 完全移除服务（删除数据）

```bash
# 停止并删除所有容器、网络和卷
docker-compose down -v

# 仅删除容器（保留卷和网络）
docker-compose down
```

### 清理 Docker 镜像

```bash
# 删除 Flow Worker 镜像
docker rmi flow-worker:1.0.0

# 删除所有未使用的镜像
docker image prune -a
```

## 监控和日志

### 实时监控容器资源使用

```bash
# 查看 CPU、内存使用情况
docker stats

# 只监控特定容器
docker stats camunda-engine flow-worker
```

### 导出日志

```bash
# 导出所有日志到文件
docker-compose logs > deployment.log

# 导出特定服务日志
docker-compose logs flow-worker > flow-worker.log
```

### 查看事件

```bash
# 查看 Docker 事件
docker events --filter 'label=com.docker.compose.service=flow-worker'
```

## 生产部署考虑

在生产环境中部署时，请考虑以下事项：

1. **数据持久化**
   - 使用专业数据库（如 PostgreSQL）而不是 H2
   - 配置数据库备份策略

2. **安全性**
   - 更改默认认证凭证
   - 配置 HTTPS/TLS
   - 使用网络隔离和防火墙规则

3. **日志和监控**
   - 集成 ELK Stack 或其他日志服务
   - 配置 Prometheus 和 Grafana 监控
   - 设置告警规则

4. **高可用部署**
   - 使用 Kubernetes 编排
   - 配置多副本和负载均衡
   - 设置自动故障转移

5. **版本控制和更新**
   - 固定 Docker 镜像版本
   - 实施蓝绿部署或金丝雀部署策略

## 相关资源

- [Docker 官方文档](https://docs.docker.com/)
- [Docker Compose 文档](https://docs.docker.com/compose/)
- [Camunda Docker 镜像](https://hub.docker.com/r/camunda/camunda-bpm-platform)
- [本项目 README](README.md)
