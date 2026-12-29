$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

$esUrl = if ($env:ES_URL) { $env:ES_URL } else { "http://127.0.0.1:9200" }
$esUser = if ($env:ES_USER) { $env:ES_USER } else { "elastic" }
$esPassword = if ($env:ES_PASSWORD) { $env:ES_PASSWORD } else { "Bycd@Elk2026!" }
$kibanaUrl = if ($env:KIBANA_URL) { $env:KIBANA_URL } else { "http://127.0.0.1:5601" }
$auth = "Basic " + [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes("${esUser}:${esPassword}"))
$headers = @{ Authorization = $auth }

Write-Host "等待 Elasticsearch 启动：$esUrl"
$ready = $false
for ($i = 0; $i -lt 60; $i++) {
  try {
    Invoke-RestMethod -Uri "$esUrl/_cluster/health" -Headers $headers -TimeoutSec 3 | Out-Null
    $ready = $true
    break
  } catch {
    Start-Sleep -Seconds 2
  }
}
if (-not $ready) {
  Write-Host "Elasticsearch 在 120 秒内没有就绪，请先检查 docker compose 日志"
  exit 1
}

Write-Host "创建 ILM 保留策略：bycd-logs-policy（30 天自动删除）"
Invoke-RestMethod -Uri "$esUrl/_ilm/policy/bycd-logs-policy" -Method Put -Headers $headers `
  -ContentType "application/json" -InFile "elasticsearch/ilm-policy.json" | Out-Null
Write-Host "OK"

Write-Host "创建索引模板：bycd-logs-*"
Invoke-RestMethod -Uri "$esUrl/_index_template/bycd-logs-template" -Method Put -Headers $headers `
  -ContentType "application/json" -InFile "elasticsearch/index-template.json" | Out-Null
Write-Host "OK"

Write-Host "等待 Kibana 启动：$kibanaUrl"
$kibanaReady = $false
for ($i = 0; $i -lt 45; $i++) {
  try {
    Invoke-RestMethod -Uri "$kibanaUrl/api/status" -Headers $headers -TimeoutSec 3 | Out-Null
    $kibanaReady = $true
    break
  } catch {
    Start-Sleep -Seconds 2
  }
}
if ($kibanaReady) {
  Write-Host "创建 Kibana Data View：bycd-logs-*"
  $body = '{"data_view":{"title":"bycd-logs-*","timeFieldName":"@timestamp"}}'
  $kibanaHeaders = @{ Authorization = $auth; "kbn-xsrf" = "true" }
  try {
    Invoke-RestMethod -Uri "$kibanaUrl/api/data_views/data_view" -Method Post -Headers $kibanaHeaders `
      -ContentType "application/json" -Body $body | Out-Null
    Write-Host "OK"
  } catch {
    Write-Host "Data View 可能已存在，可稍后在 Kibana 页面确认"
  }
} else {
  Write-Host "Kibana 还没就绪，可以稍后在 Kibana 页面手动创建 Data View：bycd-logs-*，时间字段 @timestamp"
}

Write-Host "完成。Kibana 地址：$kibanaUrl，账号：$esUser，密码：$esPassword"
