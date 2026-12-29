#!/usr/bin/env bash
set -e

cd "$(dirname "$0")"

ES_URL="${ES_URL:-http://127.0.0.1:9200}"
ES_USER="${ES_USER:-elastic}"
ES_PASSWORD="${ES_PASSWORD:-Bycd@Elk2026!}"
KIBANA_URL="${KIBANA_URL:-http://127.0.0.1:5601}"
AUTH="${ES_USER}:REPLACE_WITH_YOUR_SECRET"

echo "等待 Elasticsearch 启动：${ES_URL}"
ready=0
for i in $(seq 1 60); do
  if curl -fsS -u "$AUTH" "${ES_URL}/_cluster/health" >/dev/null 2>&1; then
    ready=1
    break
  fi
  sleep 2
done
if [ "$ready" -ne 1 ]; then
  echo "Elasticsearch 在 120 秒内没有就绪，请先检查 docker compose 日志"
  exit 1
fi

echo "创建 ILM 保留策略：bycd-logs-policy（30 天自动删除）"
curl -fsS -u "$AUTH" -X PUT "${ES_URL}/_ilm/policy/bycd-logs-policy" \
  -H "Content-Type: application/json" \
  --data-binary @elasticsearch/ilm-policy.json >/dev/null
echo "OK"

echo "创建索引模板：bycd-logs-*"
curl -fsS -u "$AUTH" -X PUT "${ES_URL}/_index_template/bycd-logs-template" \
  -H "Content-Type: application/json" \
  --data-binary @elasticsearch/index-template.json >/dev/null
echo "OK"

echo "等待 Kibana 启动：${KIBANA_URL}"
kibana_ready=0
for i in $(seq 1 45); do
  if curl -fsS -u "$AUTH" "${KIBANA_URL}/api/status" >/dev/null 2>&1; then
    kibana_ready=1
    break
  fi
  sleep 2
done
if [ "$kibana_ready" -eq 1 ]; then
  echo "创建 Kibana Data View：bycd-logs-*"
  curl -sS -u "$AUTH" -X POST "${KIBANA_URL}/api/data_views/data_view" \
    -H "kbn-xsrf: true" \
    -H "Content-Type: application/json" \
    -d '{"data_view":{"title":"bycd-logs-*","timeFieldName":"@timestamp"}}' >/dev/null || true
  echo "OK（已存在时会忽略）"
else
  echo "Kibana 还没就绪，可以稍后在 Kibana 页面手动创建 Data View：bycd-logs-*，时间字段 @timestamp"
fi

echo "完成。Kibana 地址：${KIBANA_URL}，账号：${ES_USER}，密码：REPLACE_WITH_YOUR_SECRET"
