# PR Review 检查清单

> 粘贴到 GitHub PR 模板中使用；Reviewer 逐项核对，「涉及项」未通过不得合并。  
> 依据：`rules.md`、`docs/backend-development.md`、`docs/frontend-development.md`、`docs/theme-and-i18n.md`。

## 一、规范符合性

- [ ] 新业务在 `backend/ruoyi-business/`，未改动若依原生模块（`ruoyi-admin/framework/system/common/quartz/generator`）源码
- [ ] 根 `pom.xml` 和 `ruoyi-admin/pom.xml` 仅最小追加，未改现有依赖逻辑
- [ ] 实体继承 `BaseEntity`，带 `@TableName(excludeProperty = { "searchValue", "params" })`；`delFlag` 有 `@TableLogic`
- [ ] 业务表有 `del_flag CHAR(1)` 和 `create_by/create_time/update_by/update_time/remark` 五个审计字段
- [ ] 未引入未评审的模块/框架/多租户/Flyway/x-file-storage/独立认证模块
- [ ] 分支命名、来源、目标符合 `docs/modules-and-branches.md`；PR 描述含改动说明和自测证据
- [ ] 代码风格遵循 `.editorconfig`（Java 4 空格、前端/小程序 2 空格、UTF-8、LF）

## 二、安全

- [ ] 业务接口有 `@PreAuthorize("@ss.hasPermi('business:...')")`；权限字符与菜单 SQL、前端 `v-hasPermi` 一致
- [ ] 公开接口用 `@Anonymous` 精确到方法，未把整类放开或把业务路径加入 `permitAll()`
- [ ] 列表、详情、统计、导出、下拉框有 `@DataScope`；Mapper XML 使用 `${params.dataScope}` 并加括号
- [ ] 按 id 的修改/删除/详情在 Service 层校验数据归属，不通过按“数据不存在”处理
- [ ] 手机号/身份证/银行卡/邮箱等出参加 `@Sensitive`；导出同样脱敏
- [ ] 入参校验完整（格式/长度/枚举范围），SQL 使用 `#{}` 参数化，无用户输入拼接；富文本入参过滤（如涉及）
- [ ] 密钥/密码/令牌未出现在代码、日志、PR 描述和文档中；日志不含敏感原文
- [ ] AI 调用由后端代理，有超时/重试/降级；系统提示词与用户输入隔离，工具最小权限

## 三、事务与并发

- [ ] `@Transactional(rollbackFor = Exception.class)`；只读事务 `readOnly = true`；事务在 Service 方法级
- [ ] 事务内无远程调用/长 IO/异步提交；AI/短信/文件等外部调用不放在事务内
- [ ] 如使用分布式锁，锁在事务外获取和释放，锁有租约/过期时间
- [ ] 写接口有 `@RepeatSubmit` 或幂等键；提交按钮有 loading/disabled
- [ ] 关键写操作（审核/复核/计价/权限变更/删除）加 `@Log` 审计

## 四、数据与性能

- [ ] 金额用 `BigDecimal`（数据库 `decimal(10,2)`），比较用 `compareTo`；未用 double/float
- [ ] 时间用 `Date` / `datetime`，格式 `yyyy-MM-dd HH:mm:ss`；区间查询用 `params.beginXxx/endXxx`
- [ ] 列表接口分页且 `pageSize ≤ 100`；无深分页 `LIMIT offset`；批量写单批 ≤ 500，无循环单条写库
- [ ] 无手写 `SELECT *`（生成器产物已裁剪）；新查询语句必要时附 `EXPLAIN`
- [ ] 逻辑删除：自定义 SQL、关联查询、统计、导出、下拉框均显式加 `del_flag='0'`；删除只做逻辑删除
- [ ] 唯一索引兼容逻辑删除（生成列/联合索引），未因已删除数据占用唯一键
- [ ] 缓存符合“先写库后删缓存”，key 带业务前缀和 TTL；未用 Redis 存不可丢失业务数据
- [ ] 数据库字符集 `utf8mb4` / `utf8mb4_general_ci`；建表 `innodb`、字段中文 comment

## 五、接口契约

- [ ] 统一返回 `AjaxResult`（`code/msg/data`）或 `TableDataInfo`（`code/msg/rows/total`）；未直接透传实体
- [ ] 新业务 Controller 有 `@Tag` / `@Operation`，DTO/VO 字段有 `@Schema(description)` 中文说明
- [ ] 接口前缀 `/business/**`；权限字符 `business:<功能>:<动作>`；破坏性变更升版本并通知调用方
- [ ] 错误码语义正确（401 未登录/会话失效、403 无权限；业务错误用 `ServiceException`，未裸抛 RuntimeException）
- [ ] 分页、排序、时间范围参数符合 `PageDomain` / `BaseEntity.params` 约定

## 六、测试与文档

- [ ] 新增逻辑有对应单元/接口测试；后端构建/测试通过
- [ ] 前端 `pnpm build:prod` 通过；页面/路由/菜单组件路径一致；请求走 `request.ts`
- [ ] AI 服务 `pytest` 通过（如涉及）；冒烟脚本通过（如涉及）
- [ ] 权限测试使用普通角色/无权限角色验证 401/403、菜单、按钮、数据范围；未用管理员代替
- [ ] 删除后验证列表/详情/关联/统计/导出不可见，唯一键可重建，审计字段完整
- [ ] 受影响的 README/rules/deploy/agents/接口文档/菜单 SQL 已同步更新
- [ ] PR 描述含需求号（如有）、改动点、自测证据、数据库变更说明（SQL 脚本文件名）
