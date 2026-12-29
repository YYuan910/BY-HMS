# 配置与首次初始化

## 环境变量

根目录 .env.example 是变量清单。IDE 与 java 命令不会自动读取它，请在运行配置或当前终端中设置。Nacos 配置中的占位符由读取配置的 Java 进程解析。所有业务进程使用一致的数据库、Redis 和加密配置。

| 变量 | 用途 |
| --- | --- |
| NACOS_SERVER_ADDR | Nacos 地址，默认 127.0.0.1:8848 |
| MYSQL_HOST / MYSQL_PORT | 数据库地址，默认本机 3306 |
| MYSQL_USER / MYSQL_PASSWORD | 自行创建并授权 8 个业务库的账号与密码 |
| REDIS_HOST / REDIS_PORT / REDIS_PASSWORD | Redis 地址与密码；无密码时明确设置空值 |
| BYCD_ID_CARD_KEY | 用户服务的 Base64 编码 AES 密钥，使用安全随机的 16、24 或 32 字节 |
| MINIO_ENDPOINT | 文件服务访问 MinIO 的地址 |
| MINIO_PUBLIC_ENDPOINT / MINIO_PUBLIC_BASE | 浏览器及手机可访问的签名端点和桶地址前缀 |
| MINIO_ACCESS_KEY / MINIO_SECRET_KEY / MINIO_BUCKET | 文件服务凭据和桶 |
| BYCD_ACCESS_KEY_ID / BYCD_ACCESS_KEY_SECRET | 真实短信服务凭据 |
| SMS_SIGN_NAME / SMS_TEMPLATE_CODE | 真实短信签名与模板 |
| REALNAME_API_KEY | 实名认证供应商凭据，执行真实认证前配置 |
| BYCD_BOOTSTRAP_PHONE / BYCD_BOOTSTRAP_PASSWORD | 首次管理员的手机号与密码，仅初始化时设置 |

MinIO 的访问端点与公开地址需要对应同一个存储服务，桶与访问策略按业务用途配置。公网部署前评估资质、报告等文件的访问控制。

如 Nacos 启用鉴权，在 Java 环境补充对应 Spring Cloud Nacos 用户名与密码配置。Nacos namespace 使用实际命名空间 ID，配置分组 BYCD_GROUP，服务发现分组默认 BYCD_LOCAL，同一部署中的服务保持一致。

可阅读 YAML 与 ZIP 导入包须同步更新。数据库与 Redis 已使用独立变量。应用默认关闭 SQL stdout 日志，避免参数出现在日志中。

## 数据库

使用 MySQL 客户端连接目标实例，在客户端依次执行下列命令（从仓库根目录启动客户端）。

    SOURCE bycd_all.sql;
    SOURCE BeiYuanChengDanMAS/config/sql/seed-reference.sql;

结构脚本用于新安装。参考数据来自最终交付脚本中 ID 小于 9000 的角色、权限、科室字典和评价标签，排除了测试记录及账号、预约和个人资料。参考数据脚本应只执行一次。遇到错误应停止，执行 ROLLBACK，确认原因后再初始化。

结构 SQL 在根目录与后端目录各保留一份，两份应一致。已有环境升级使用增量迁移，不重复导入参考数据。

## 首个平台管理员

先导入参考数据，确保 SUPER_ADMIN 角色存在。仅在新环境中启动一个认证服务实例执行初始化。

在 IDE 中为认证服务设置 BYCD_BOOTSTRAP_PHONE 和 BYCD_BOOTSTRAP_PASSWORD（12-20 位，自行生成的唯一密码），同时设置数据库与 Redis 变量，在程序参数中添加 --spring.profiles.active=dev,bootstrap。也可给认证 JAR 传入同样参数。

初始化在单个数据库事务中写入账号、管理员档案及角色关联，密码通过现有 BCryptPasswordEncoder 保存。检测到已有平台管理员或手机号冲突时会失败，数据写入会回滚。现有平台管理员不会被覆盖。

看到 Administrator initialized 日志后，停止认证服务，删除 bootstrap profile 和两项初始化变量，以普通 dev profile 重启。请避免将密码写进命令行、截图或版本库。

## 验证

1. 确认 Nacos 中注册的服务健康，认证和网关启动无数据源或 Redis 错误。
2. 打开管理端，使用初始化账号登录并确认平台菜单。
3. 提交医院入驻，审核后验证医院管理员权限。
4. 创建医生时填写 8-20 位初始密码，通过安全渠道告知本人。
5. 配置并审核排班，通过居民端验证预约、退号及余号变化。

## 常见问题

- Nacos optional 导入失败可能使业务配置缺失，应查看启动时配置拉取日志。
- 用户服务缺少 BYCD_ID_CARD_KEY 会影响启动，切换密钥前应规划既有密文迁移。
- 登录成功但菜单为空，应检查参考数据导入和管理员角色关联。
- 手机无法显示文件，检查 MinIO 公开端点与 BASE_URL 是否为手机可访问地址。
- 真实短信与实名认证依赖供应商账号、模板和网络。目前短信发送器尚未实现 mock，配置中的 mock 字段不提供模拟能力。
- 部署后接口 404，应检查静态站点 /api 转发及路径前缀处理。
