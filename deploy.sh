#!/bin/bash

# 配置引擎地址和认证信息
ENGINE_URL="http://localhost:8080/engine-rest"
AUTH="admin:admin"
BPMN_FILE="cloud_host_workflow.bpmn"
DEPLOYMENT_NAME="CloudHostWorkflow"

echo ">>> Deploying $BPMN_FILE to $ENGINE_URL..."

# 使用 curl 调用 Camunda REST API 进行部署
curl -v -u "$AUTH" \
  -H "Accept: application/json" \
  -X POST "$ENGINE_URL/deployment/create" \
  -F "deployment-name=$DEPLOYMENT_NAME" \
  -F "enable-duplicate-filtering=true" \
  -F "deploy-changed-only=true" \
  -F "data=@$BPMN_FILE"

echo -e "\n>>> Deployment finished."
