## 变更类型

- [ ] 新功能 `feat`
- [ ] 缺陷修复 `fix`
- [ ] 文档 `docs`
- [ ] 重构 `refactor`
- [ ] 性能优化 `perf`
- [ ] 其他

## 描述

<!-- 这个 PR 做了什么，为什么要做 -->

## 影响范围

<!-- 涉及哪些模块 / 服务 / 路由？是否改变网关白名单、Nacos 配置、SQL 脚本、compose 默认栈？是否需要迁移或重新生成 .env？ -->

## 自检清单

- [ ] `mvn -B test` 通过
- [ ] `python .github/scripts/public-hygiene.py --self-test` 与扫描通过
- [ ] `python .github/scripts/check-sql-chain.py` 通过（改到 SQL / compose 挂载时）
- [ ] 改到 `docker/` 时已用 `docker compose config -q` 校验默认栈与各 profile
- [ ] 提交信息符合 `type(scope): description` 规范
- [ ] 所有提交已按 DCO 签署（`git commit -s`，含 `Signed-off-by` 行）
- [ ] 没有改动 `jffast-base/`（Base 只读快照，应到 jffast 仓库反馈）
- [ ] 新增配置项 / 新服务 / 新路由已同步 README、`docs/quickstart.md` 与 `docker/.env.example`
- [ ] 未提交 `docker/.env`、密钥、日志、本机私有配置或本机路径