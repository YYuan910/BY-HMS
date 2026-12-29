# 贝圆成丹预约挂号平台（BY-HMS）

面向居民、医生、医院管理员和平台管理员的预约挂号项目。后端采用 Java 17 与 Spring Cloud，管理端采用 Vue 3，居民端采用 uni-app。

## 功能

- 居民管理就诊人，按医院、科室和医生查询出诊时段，预约、退号并查看报告与评价。
- 医生维护排班，提交停诊和替诊申请。
- 医院管理员维护本院科室和医生，复核排班，审批停诊并管理预约。
- 平台管理员处理入驻审核、黑名单、参数、权限及统计。

## 工程结构

| 路径 | 内容 |
| --- | --- |
| BeiYuanChengDanMAS/ | Maven 多模块后端 |
| 前端源码/BYCDMAS_admin/ | 医院、医生及平台管理界面 |
| 前端源码/BYCDMAS_user/ | uni-app 居民端 |
| bycd_all.sql | 新安装使用的 8 库 35 表结构 |
| BeiYuanChengDanMAS/config/sql/seed-reference.sql | 角色、权限、字典等参考数据 |
| BeiYuanChengDanMAS/config/nacos/BYCD_GROUP/ | 可阅读的 Nacos 配置 |
| docs/configuration.md | 配置、初始化及验证步骤 |

## 服务

前端请求由网关转发，业务服务通过 Nacos 发现彼此。MySQL 保存业务数据，Redis 支撑会话与幂等，MinIO 提供文件存储。

| 模块 | 端口 | 职责 |
| --- | --- | --- |
| bycd-gateway9527 | 9527 | 网关 |
| bycd-auth8010 | 8010 | 认证与账号 |
| bycd-provider-user8001 | 8001 | 居民与就诊人 |
| bycd-provider-hospital8002 | 8002 | 医院、科室、排班与报告 |
| bycd-provider-doctor8003 | 8003 | 医生资料 |
| bycd-provider-appointment8004 | 8004 | 预约与违约 |
| bycd-provider-review8005 | 8005 | 评价 |
| bycd-provider-message8006 | 8006 | 消息 |
| bycd-provider-platform8007 | 8007 | 平台管理 |
| bycd-provider-file8008 | 8008 | 文件 |

bycd-api-commons 为公共依赖模块。

## 本地启动

1. 安装 JDK 17、Maven 3.9、MySQL 8.0、Redis、Nacos 3.x、MinIO，以及管理端构建所需的 Node.js 22.14+ 与 npm。居民端通过 HBuilderX 导入。依赖版本以 pom.xml 和 package-lock.json 为准。
2. 启动基础服务。在 MySQL 客户端导入根目录 bycd_all.sql，再导入 seed-reference.sql。两份 bycd_all.sql 内容相同，选择一份导入即可。参考数据脚本用于新安装，执行失败应停止并回滚事务。
3. 在 Nacos 创建 ID 为 dev 的命名空间，将 config/nacos-import.zip 导入该命名空间，分组为 BYCD_GROUP。
4. 参照根目录 .env.example，在 Java 启动进程或 IDE 的运行配置中设置变量。详细说明见配置文档。文件中的空值需要自行填写。
5. 在后端目录执行 mvn clean package。通过 IDE 启动各模块 Main 类，或运行各模块 target 下的可执行 JAR。启动顺序建议先认证和业务服务，再启动网关。
6. 按配置文档使用 bootstrap profile 创建首个平台管理员，然后以普通 profile 重启认证服务。
7. 在管理端目录执行 npm ci、npm run dev，访问 http://localhost:5174。
8. 使用初始化时设置的手机号与密码登录。医院管理员通过入驻审核开通，医生账号由管理端创建。居民通过居民端注册。

## 构建检查

后端在 BeiYuanChengDanMAS 目录执行 mvn verify。管理端在 前端源码/BYCDMAS_admin 目录执行 npm ci 和 npm run build。GitHub Actions 对推送和 Pull Request 执行这两项构建。它们不覆盖真实服务联调。

## 演示与接口

首次启动为空业务库，需要自行创建医院、科室、医生和排班后才能演示预约。界面截图后续可放入 docs/images，并在此引用。提交截图前处理个人数据。

管理端开发服务器代理 /api 到本机网关，并去除该前缀。生产静态站点需配置相同的反向代理。居民端网关地址在 utils/request.js 的 BASE_URL 中设置，真机访问需要可达的局域网地址。

接口以各服务 Controller 和 OpenAPI 文档为准。Knife4j 是否可用取决于对应服务的配置。

## 已知限制

- 首次登录强制改密尚未实现，医生初始密码由创建者设置。
- 短信发送器目前直接调用阿里云，配置中的 mock 字段尚无实现。注册、短信登录和找回密码需要真实短信凭据；实名认证需要对应供应商凭据。
- 预约配置包含 RocketMQ 和链路追踪地址，应按实际启用的集成配置依赖并验证。
- 本仓库尚未附带界面截图，也未完成整套空环境联调验证。

## 贡献与授权

本项目采用 [PolyForm Noncommercial 1.0.0](LICENSE) 许可。

允许在许可证规定的非商业用途范围内使用、修改和分发。
商业用途需要另行取得相关权利人的授权。
分发时应遵守许可证中的许可文本与版权声明保留要求。

第三方依赖、代码和素材遵循各自的许可证。
