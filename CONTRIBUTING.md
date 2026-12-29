# 参与开发

通过 Issue 描述复现步骤、预期与实际结果、运行环境和脱敏后的日志。提交功能建议时说明使用场景。

从默认分支创建功能分支，通过 Pull Request 提交。说明数据库、配置与接口兼容性影响。

后端在 BeiYuanChengDanMAS 目录执行 mvn verify。管理端在 前端源码/BYCDMAS_admin 目录执行 npm ci 和 npm run build。用户端通过 HBuilderX 验证。

结构变化同步两份 bycd_all.sql，并提供已有环境的增量迁移说明。新增配置同步示例和配置文档。

提交前检查个人数据、数据库导出、密钥、日志和截图。维护者可在 GitHub 启用私密漏洞报告，敏感问题通过该渠道反馈。
