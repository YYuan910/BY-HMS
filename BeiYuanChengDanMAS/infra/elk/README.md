# ELK 日志系统

本目录提供项目使用的 ELK 日志方案配置，默认架构：

```
Spring Boot 服务 -> JSON 日志文件 -> Filebeat -> Elasticsearch -> Kibana
```

可选的完整 ELK（增加 Logstash）：

```
Spring Boot 服务 -> JSON 日志文件 -> Filebeat -> Logstash -> Elasticsearch -> Kibana
```

## 一、日志输出

所有服务的 `application.yml` 已增加统一日志配置，运行后会写 JSON 日志到：

```
<工作目录>/logs/apps/<服务名>/<服务名>.log
```

在 IDEA 中运行服务时，工作目录是 Maven 项目根目录，日志路径为：

```
C:\Users\54073\Desktop\BeiYuanChengDanMAS\BeiYuanChengDanMAS\logs\apps\...
```

可通过环境变量覆盖：

| 变量 | 默认值 | 说明 |
| --- | --- | --- |
| `LOG_HOME` | `./logs` | 日志根目录 |
| `BYCD_ENV` | `dev` | 写入 JSON 的 env 字段 |
| `LOG_MAX_HISTORY` | `7` | 日志保留天数 |
| `LOG_TOTAL_SIZE` | `1GB` | 日志总大小上限 |

日志内容包括：

- `@timestamp`、`level`、`message`、`stack_trace`
- `service`、`env`、`application`、`logger_name`、`thread_name`
- `requestId`、`userId`、`userType`、`method`、`path`（请求上下文）
- 网关访问日志额外包含：`event=GW_ACCESS`、`status`、`costMs`、`route`、`signal`

网关 `X-Request-Id` 会透传到下游服务，下游服务通过公共过滤器放入 MDC，因此用同一个 `requestId` 可以把一次请求在网关、认证、用户、预约、平台等服务里的日志串起来。

## 二、环境准备

### 方式一：Docker Desktop（推荐）

1. 安装 Docker Desktop for Windows，并启用 WSL2 后端。
2. 启动 Docker Desktop，确认：

```bash
docker version
docker compose version
```

3. 先启动一次后端服务，确认项目下已经生成 `logs/apps/` 目录。

### 方式二：本机直接安装

如果不方便安装 Docker，也可以在本机下载并运行：

- Elasticsearch 8.15.0
- Kibana 8.15.0
- Filebeat 8.15.0

并执行 `bash init-elk.sh` 或 `init-elk.ps1` 初始化 ILM、索引模板和 Kibana Data View。

## 三、启动 Elasticsearch + Kibana + Filebeat

进入本目录：

```bash
cd BeiYuanChengDanMAS/infra/elk
```

`docker-compose.yml` 默认使用开发密码 `Bycd@Elk2026!`，如需修改，可以在命令行设置环境变量：

```bash
# Git Bash
export ES_PASSWORD="你的密码"

# PowerShell
$env:ES_PASSWORD="你的密码"
```

启动：

```bash
docker compose up -d elasticsearch kibana
```

等待 Elasticsearch 和 Kibana 启动后，执行初始化脚本：

```bash
# Git Bash / WSL
bash init-elk.sh

# PowerShell
.\init-elk.ps1
```

脚本会：

- 创建 ILM 策略 `bycd-logs-policy`，日志索引 30 天后自动删除
- 创建索引模板 `bycd-logs-template`
- 在 Kibana 中创建 Data View `bycd-logs-*`

然后启动 Filebeat：

```bash
docker compose up -d filebeat
```

查看状态：

```bash
docker compose ps
docker compose logs -f filebeat
```

Kibana 地址：

```
http://localhost:5601
```

账号：`elastic`，密码：`Bycd@Elk2026!`（或你设置的 `ES_PASSWORD`）

## 四、服务器部署

服务器部署时，在服务器上安装 Docker，克隆/上传项目后：

```bash
cd BeiYuanChengDanMAS/infra/elk
export ES_PASSWORD="生产环境强密码"
docker compose up -d elasticsearch kibana
bash init-elk.sh
docker compose up -d filebeat
```

服务日志目录默认为项目下的 `logs/apps`。如果服务由 systemd/supervisor 启动且工作目录不同，请设置环境变量：

```bash
export LOG_HOME=/var/log/bycd
```

或者把 `docker-compose.yml` 中 Filebeat 的挂载路径改成实际日志目录。

安全注意：

- Elasticsearch 9200、Kibana 5601 只绑定在 `127.0.0.1`，不要直接暴露到公网
- 远程访问 Kibana 时，前面加 Nginx + HTTPS + 访问控制
- 生产环境务必修改 `ES_PASSWORD`
- 不要把包含密码的 `.env` 提交到 git

## 五、可选：启用 Logstash

不使用 Logstash 时，Filebeat 直接写 Elasticsearch，结构最简单，够当前项目使用。

需要 Logstash 时：

```bash
cd BeiYuanChengDanMAS/infra/elk
docker compose -f docker-compose.yml -f docker-compose-logstash.yml up -d
```

此时 Filebeat 走 Logstash 5044 端口，再写入 Elasticsearch。Logstash 配置在 `logstash/pipeline/logstash.conf`。

## 六、Windows 本机运行 Filebeat（不使用 Docker 跑 Filebeat）

如果 Elasticsearch/Kibana 已经启动，只把 Filebeat 装在 Windows 本机，可以使用：

```powershell
# 设置环境变量
$env:ES_PASSWORD="Bycd@Elk2026!"

# 进入 filebeat 安装目录后执行
filebeat.exe -e -c "C:\Users\54073\Desktop\BeiYuanChengDanMAS\BeiYuanChengDanMAS\infra\elk\filebeat\filebeat-windows.yml"
```

如果项目路径不同，修改 `filebeat-windows.yml` 中的 `paths`。

## 七、Kibana 使用

### 1. Data View

`init-elk.sh` / `init-elk.ps1` 会尝试自动创建 Data View：

```
bycd-logs-*
```

时间字段：`@timestamp`

如果脚本没有自动创建，可以在 Kibana 中：

```
Stack Management -> Data Views -> Create data view
```

填写 `bycd-logs-*`，时间字段选 `@timestamp`。

### 2. 常用查询

查看所有日志：

```
service: *
```

查看所有错误：

```
level: ERROR
```

查看某个服务：

```
service: "bycd-provider-platform"
```

按 requestId 查完整链路：

```
requestId: "你的请求ID"
```

查看网关 5xx / 503：

```
service: "bycd-gateway" AND status: "5*"
```

查看网关慢请求：

```
event: "GW_ACCESS" AND costMs > 1000
```

查看登录相关错误：

```
service: "bycd-auth" AND (level: ERROR OR message: "登录失败")
```

查看黑名单操作日志：

```
service: "bycd-provider-platform" AND message: "黑名单"
```

### 3. 建议的看板

按 `service` 分组的日志量趋势、ERROR 数量趋势、网关状态码分布、慢请求 Top 20、requestId 链路排查。

### 4. 告警

可以在 Kibana 的 Stack Management -> Rules 中配置：

- 5 分钟内某个服务 ERROR 超过 20 条
- 网关 5xx 比例超过 5%
- 某个服务 10 分钟没有日志
- Elasticsearch 磁盘使用率超过 80%

## 八、验证步骤

1. 重启任意服务，确认生成文件：

```bash
ls logs/apps/
tail -n 1 logs/apps/bycd-provider-platform/bycd-provider-platform.log
```

每行应为合法 JSON，包含 `service`、`env`、`level`、`@timestamp`。

2. 调用一次接口，在 Kibana 搜索：

```
service: "bycd-provider-platform"
```

3. 用同一个 `requestId` 查询网关和下游服务日志，确认可以串联。

4. 在 Kibana 中查看 `bycd-logs-*` 索引数据。

## 九、常见问题

### Filebeat 采集不到日志

- 确认 `logs/apps/<service>/<service>.log` 存在
- `docker compose logs filebeat` 查看报错
- Windows Docker Desktop 需要允许访问项目磁盘目录
- 如果服务工作目录不是项目根目录，设置 `LOG_HOME` 为绝对路径

### Elasticsearch 启动失败

- 本机内存不足时，把 `docker-compose.yml` 中 `ES_JAVA_OPTS` 调小，例如 `-Xms512m -Xmx512m`
- Windows 上执行过 `wsl --shutdown` 后重新打开 Docker Desktop

### 中文乱码

所有日志配置和 Filebeat/Logstash 配置均为 UTF-8；Kibana 中如出现乱码，检查控制台编码和日志文件编码，建议统一使用 UTF-8。

### 日志文件太大

调整环境变量 `LOG_MAX_HISTORY`、`LOG_TOTAL_SIZE`，或在 `application.yml` 中调整 `logging.logback.rollingpolicy` 配置。
