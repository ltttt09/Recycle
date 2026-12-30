# PR Review 检查清单

> 粘贴到 Git 平台（Gitee/GitHub/GitLab）的 PR 模板中；Reviewer 逐项打勾，「涉及项」未通过不得合并。

## 一、规范符合性

- [ ] 新业务在独立 `ruoyi-*` 模块，未改动若依原生模块逻辑
- [ ] 实体继承项目实体基类（BaseDO/租户基类），带 `@TableName`；含 `tenant_id` 的表继承租户基类
- [ ] 多端 controller 分 `app`/`pc` 包，接口前缀 `/app/v1`、`/merchant/v1`（按项目约定）
- [ ] 业务错误抛 `BizException`（错误码分段），未裸抛 RuntimeException
- [ ] 数据库变更走 Flyway 新脚本（未改已发布脚本），脚本幂等

## 二、安全

- [ ] 按 id 的修改/删除/详情在 Service 层校验了数据归属
- [ ] 手机号/身份证/银行卡/邮箱等出参加了 `@Sensitive`
- [ ] 入参校验完整（格式/长度/枚举范围），无 SQL 拼接（`#{}` 参数化）
- [ ] 富文本入参白名单过滤（如涉及时）
- [ ] 密钥/密码未出现在代码、日志与 PR 描述中

## 三、事务与并发

- [ ] `@Transactional(rollbackFor = Exception.class)`；只读事务 `readOnly = true`
- [ ] 事务内无远程调用/长 IO/异步提交
- [ ] 分布式锁在事务外获取与释放
- [ ] 下单/支付等幂等要求强的接口加了 `@RepeatSubmit` 或幂等键
- [ ] 关键写操作加了 `@Log` 审计

## 四、数据与性能

- [ ] 金额用 BigDecimal，比较用 compareTo
- [ ] 列表接口分页且 pageSize ≤ 100；无深分页 LIMIT offset
- [ ] 批量写单批 ≤ 500，无循环单条写库
- [ ] 无手写 `SELECT *`；新查询语句附 EXPLAIN（必要时）
- [ ] 缓存使用符合「先写库后删缓存」，key 带业务前缀且有 TTL

## 五、接口契约

- [ ] Controller 有 `@Tag/@Operation`，出入参 DTO/VO 字段有 `@Schema(description)` 中文说明
- [ ] 破坏性接口变更已升版本，契约文档同步更新并通知对接方
- [ ] 统一返回 `R<T>` / `TableDataInfo`，错误码使用正确分段

## 六、测试与文档

- [ ] 新增逻辑有对应单测（核心链路必测），`mvn -B clean test` 通过
- [ ] 前端 `npm run build:prod` 通过
- [ ] README/rules/deploy 中受影响的说明已同步更新
- [ ] PR 描述含需求号、改动点、自测证据
