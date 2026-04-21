# Flow Worker 项目指南

**项目类型**：Camunda 外部任务执行器 (External Task Worker)  
**技术栈**：Spring Boot 3.1.5 + Java 17 + Maven  
**用途**：处理云主机工作流的自动化任务执行

## 项目概述

Flow Worker 是一个独立的微服务，通过 Camunda 的外部任务模式与流程引擎解耦。它从 Camunda 引擎拉取任务并执行业务逻辑，然后将结果回传给流程。

**关键特性**：
- 支持多实例横向扩展（多个 Worker 共享同一 Topic）
- 长轮询机制降低引擎负载
- 可配置的认证和连接参数

## 项目结构

```
src/main/
  java/com/example/worker/
    FlowWorkerApplication.java          # Spring Boot 启动类
    handler/
      CloudHostWorker.java              # 任务处理器（9 个 Topic Handler）
  resources/
    application.yml                     # 配置文件
cloud_host_workflow.bpmn               # 云主机管理工作流
cloud_host_roaming_workflow.bpmn       # 漫游迁移工作流（支持错误重试）
deploy.sh                              # 流程部署脚本
Dockerfile                             # Docker 镜像构建
```

## 支持的 Task Topics

### 基础云主机管理工作流 (`cloud-host-workflow`)

| Topic | 说明 | 输入变量 | 输出变量 |
|-------|------|---------|---------|
| `create-host` | 创建云主机，生成唯一 ID | `hostName` (可选) | `hostId`, `status` ("CREATED") |
| `start-host` | 启动主机 | `hostId` | `status` ("RUNNING") |
| `stop-host` | 停止主机 | `hostId` | `status` ("STOPPED") |
| `check-status` | 检查主机状态 | `hostId` | N/A |

### 漫游迁移工作流 (`cloud-host-roaming-workflow`) - 支持3次自动重试

| Topic | 说明 | 输入变量 | 输出变量 | 重试机制 |
|-------|------|---------|---------|---------|
| `prepare-roaming` | 准备主机进行迁移 | `hostId` | `preparationStatus`, `sourceHost` | 2次重试，延迟5秒 |
| `migrate-roaming` | 迁移数据到目标主机 | `hostId`, `preparationStatus` | `migrationStatus`, `targetHost`, `dataSize` | **3次重试**，延迟5秒 |
| `switch-roaming` | 切换网络和服务到新主机 | `hostId`, `targetHost` | `networkStatus`, `serviceStatus` | 2次重试，延迟5秒 |
| `verify-roaming` | 验证迁移是否成功 | `hostId`, `targetHost` | `migrationSuccess`, `healthCheck`, `dataIntegrity`, `servicesRunning` | 2次重试，延迟5秒 |
| `rollback-roaming` | 迁移失败后回滚到原主机 | `hostId`, `targetHost` | `rollbackStatus`, `originalHostRestored` | 2次重试，延迟5秒 |

## 配置方式

通过环境变量或 `application.yml` 配置：

| 配置项 | 环境变量 | 默认值 |
|-------|---------|--------|
| Camunda REST API 地址 | `CAMUNDA_BASE_URL` | `http://localhost:8080/engine-rest` |
| Worker ID（任务锁定标识） | `WORKER_ID` | `cloud-host-worker` |
| 用户名 | `CAMUNDA_USERNAME` | `admin` |
| 密码 | `CAMUNDA_PASSWORD` | `admin` |

## 常用命令

```bash
# 编译
mvn clean install

# 本地运行
mvn spring-boot:run

# JAR 包运行
java -jar target/flow-worker-1.0.0.jar

# Docker 构建
docker build -t flow-worker .

# Docker 运行（需配置 Camunda 地址）
docker run -e CAMUNDA_BASE_URL=http://your-engine:8080/engine-rest flow-worker

# 部署 BPMN 流程
chmod +x deploy.sh
./deploy.sh
```

## 开发约定

1. **任务处理器位置**：所有 Topic Handler 在 `CloudHostWorker.java` 中以嵌套类形式定义
2. **日志级别**：
   - `com.example.worker`：DEBUG（项目代码）
   - `org.camunda.bpm.client`：WARN（Camunda 客户端）
   - `root`：INFO（其他）
3. **变量传递**：通过 `task.getVariable()` 获取输入，通过 `service.complete(task, variables)` 返回输出
4. **错误处理**：使用 `service.handleFailure()` 或 `service.handleBpmnError()` 处理任务失败

## 前置要求

- Java 17+
- Maven 3.8+
- Camunda 7.20+ 流程引擎（已启用 REST API）
- （Docker 部署）Docker 和 Docker Compose

## 相关文件

- [README.md](README.md) - 完整项目文档
- [cloud_host_workflow.bpmn](cloud_host_workflow.bpmn) - 基础云主机管理工作流定义
- [cloud_host_roaming_workflow.bpmn](cloud_host_roaming_workflow.bpmn) - 漫游迁移工作流定义（支持错误重试）
- [pom.xml](pom.xml) - Maven 依赖配置
