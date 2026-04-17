# Flow Worker (云主机工作流任务执行器)

本项目是一个基于 **Spring Boot 3.1.5** 和 **Java 17** 开发的 **Camunda 外部任务执行器 (External Task Worker)**。它专门负责处理 “云主机工作流 (Cloud Host Workflow)” 中的自动化任务逻辑。

## 🏗 核心架构

本项目采用 Camunda 的 **外部任务模式 (External Task Pattern)**。与传统的嵌入式执行不同，执行器作为一个独立的微服务运行，通过 REST API 主动从流程引擎中拉取任务。

- **解耦设计**：业务逻辑与流程编排完全分离，互不干扰。
- **高可用与扩展**：可以根据任务量横向扩展（启动多个 Worker 实例），所有实例共享同一个 Topic。
- **长轮询机制**：通过长轮询（Long Polling）降低引擎负载，同时保证任务响应的实时性。

## 🛠 任务主题 (Topic Handlers)

Worker 订阅了 `cloud_host_workflow.bpmn` 中定义的以下 Topic。当流程运行到相应节点时，本程序将执行具体的业务逻辑：

| 订阅 Topic | 任务描述 | 输出变量 (Variables) |
| :--- | :--- | :--- |
| `create-host` | **创建主机**：模拟分配资源并生成唯一主机 ID。 | `hostId` (UUID), `status` ("CREATED") |
| `start-host` | **开机**：执行开机指令，更新主机状态。 | `status` ("RUNNING") |
| `stop-host` | **关机**：执行关机指令，更新主机状态。 | `status` ("STOPPED") |
| `check-status` | **状态自检**：记录并打印当前主机的详细状态信息。 | N/A |

## ⚙️ 配置说明

可以通过修改 `src/main/resources/application.yml` 或设置环境变量来配置执行器：

| 变量名 | 描述 | 默认值 |
| :--- | :--- | :--- |
| `CAMUNDA_BASE_URL` | Camunda 引擎的 REST API 地址 | `http://localhost:8080/engine-rest` |
| `WORKER_ID` | 执行器的唯一标识（用于任务锁定） | `cloud-host-worker` |
| `CAMUNDA_USERNAME` | 认证用户名 | `admin` |
| `CAMUNDA_PASSWORD` | 认证密码 | `admin` |

## 🚀 快速开始

### 前置条件

- Java 17
- Maven 3.8+
- 已启动的 Camunda 7 流程引擎 (且已开启 REST 服务)

### 本地编译与运行

1. **编译打包**:
   ```bash
   mvn clean install
   ```

2. **直接启动**:
   ```bash
   java -jar target/flow-worker-1.0.0.jar
   ```
   或者通过 Maven 插件启动:
   ```bash
   mvn spring-boot:run
   ```

### Docker 容器化

**构建镜像**:
```bash
docker build -t flow-worker .
```

**启动容器**:
```bash
docker run -e CAMUNDA_BASE_URL=http://your-engine-ip:8080/engine-rest flow-worker
```

## 📄 流程部署 (BPMN)

项目中包含了一个辅助部署脚本 `deploy.sh`，用于将 BPMN 流程定义上传至引擎：

```bash
chmod +x deploy.sh
./deploy.sh
```

> [!TIP]
> 部署前请确保 `deploy.sh` 中的 `ENGINE_URL` 和 `AUTH` 变量与你的实际环境一致。
