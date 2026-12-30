# 开发规范（再生资源回收智能识别与行情计价）

> 本文件是项目唯一强制规范，基于经理提供的通用模板并结合本项目实际裁剪：后端 RuoYi-Vue 3.9.3 + `ruoyi-business` + MyBatis-Plus 3.5.19，管理端 RuoYi-Vue3 3.9.3，小程序原生，AI 服务 Python FastAPI。  
> 与《基于若依框架二次开发的学习与说明》冲突时，先说明冲突并按基线文档和评审结论处理。维护人：项目负责人（A）和技术负责人（B）。

## 1. 后端模块规范

1. **新业务一律放在 `backend/ruoyi-business/`**，不直接修改若依原有模块（`ruoyi-admin`、`ruoyi-framework`、`ruoyi-system`、`ruoyi-common`、`ruoyi-quartz`、`ruoyi-generator`）的 Java 代码和资源；若依原有模块只做缺陷修复和版本升级。
2. 每个业务域在 `ruoyi-business` 内拥有 `controller` / `service` / `service/impl` / `mapper` / `dao` / `domain` / `domain/vo` / `config`，包名 `com.ruoyi.business.<业务域>`；公共工具、常量、注解优先复用 `ruoyi-common`，不重复造轮子。
3. `ruoyi-admin` 只作为后台管理系统 Web 入口；根 `pom.xml` 的 `modules` 和 `ruoyi-admin/pom.xml` 的依赖只做最小追加；需要新增 Maven 子模块（如 `ruoyi-ai`）时，先修改 `docs/modules-and-branches.md` 并评审。
4. 多端接口：当前管理端与小程序端统一使用后端 `/business/**` 业务前缀；如后续需要按端拆分（如 `/app/v1/**`、`/pc/v1/**`），先评审并在 Controller 按端分包，不同端的鉴权、入参、出参独立演进。
5. 依赖方向：`ruoyi-business` → `ruoyi-framework` → `ruoyi-system` → `ruoyi-common`；禁止反向依赖，禁止业务模块依赖 `ruoyi-admin`，禁止重复 `@ComponentScan` / `@MapperScan` 或覆盖 `DataSource` / `SqlSessionFactory` / `SecurityFilterChain` 等基础 Bean。
6. 认证与登录复用若依现有 `SysLoginService`、`TokenService`、`JwtAuthenticationTokenFilter` 和 JWT/Redis 会话体系；当前不新建独立认证模块，不另写一套登录/令牌逻辑。

## 2. 实体与表规范

1. **所有业务实体继承 `BaseEntity`**（若依实体基类），不使用 `BaseDO` / `TenantDO`；每张业务表必须包含公共字段：`create_by`（创建人）、`create_time`、`update_by`、`update_time`、`remark`、`del_flag`（逻辑删除标记，字符型，默认 `'0'`）。
2. **主键策略**：当前业务表主键采用 `bigint` 数据库自增，业务代码不手工赋值；暂不引入雪花 ID（见 `docs/adr/0001-snowflake-id.md`）。如后续需要离线生成 ID、多实例合并或分库分表，再评审引入雪花并更新 ADR。
3. **审计字段**：`BaseEntity` 只提供字段，不自动填充；新增/修改时由 Controller 或 Service 设置 `createBy`、`updateBy`，时间由 Mapper XML 的 `sysdate()` 或 Service 设置；如使用 MyBatis-Plus `MetaObjectHandler` 自动填充，必须保证字段策略与全局配置一致，无登录上下文时使用明确系统账号，禁止业务 SQL 手工拼接审计字段。
4. **逻辑删除**：业务表 `del_flag` 必须为 `CHAR(1)`，`'0'` 未删除、`'1'` 已删除，禁止 `INT` / `TINYINT`。实体 `delFlag` 加 `@TableLogic`，全局配置在 `ruoyi-business` 的 `MybatisPlusConfig`（删除值 `1`、未删除值 `0`）。查询/更新自动追加 `del_flag='0'`；删除接口只做逻辑删除，禁止业务代码物理删除；自定义 XML、关联查询、统计、导出、下拉框必须显式加 `del_flag='0'`。
5. DO 类必须加 `@TableName(value = "表名", excludeProperty = { "searchValue", "params" })`，排除 `BaseEntity` 中非数据库字段；字段与表列一一对应，状态/类型字段配套字典。
6. 数据库字符集统一 `utf8mb4`、排序规则 `utf8mb4_general_ci`；建表使用 `innodb`、显式指定字符集、字段带中文 comment；连接串带 `characterEncoding=utf8`。
7. 唯一索引必须兼容逻辑删除：使用生成列（未删除时等于业务键、删除时为 `NULL`）或联合唯一索引并处理多次删除冲突；不能因已删除数据占用唯一键导致业务无法重建。

## 3. 数据权限规范（当前不启用多租户）

1. 当前项目为单租户/单平台部署，不启用 `tenant_id` 多租户，不继承 `TenantDO`；不同站点、部门的数据隔离使用若依的部门/角色数据范围实现。
2. 查询方法按需加 `@DataScope(deptAlias = "d", userAlias = "u")`；Mapper XML 必须实际使用 `${params.dataScope}`，并给数据范围条件加括号，避免 `OR` 优先级导致越权；数据范围由切面生成，禁止前端直接传值。
3. 数据范围覆盖：全部、自定义（`sys_role_dept`）、本部门、本部门及以下、仅本人；管理员（`userId=1` / `roleId=1`）跳过数据范围；没有匹配权限时拼 `dept_id = 0` 表示无数据。
4. 列表、详情、统计、导出、下拉框、关联查询都视为查询入口，必须做数据范围过滤；按 ID 修改/删除/详情还要在 Service 层校验数据归属，校验不通过按“数据不存在”处理。
5. 如未来需要 SaaS 多租户，先新增 ADR 并评审，不在当前业务表里预留未使用的 `tenant_id`。

## 4. 命名规范

| 对象 | 规则 | 示例 |
| :-- | :-- | :-- |
| Maven 模块 | 新业务统一 `ruoyi-business`；新模块用 `ruoyi-` 前缀小写 | `ruoyi-business` |
| 包名 | `com.ruoyi.business.<业务域>` | `com.ruoyi.business.batch` |
| 表名 | `recycle_` 前缀小写下划线 | `recycle_batch`、`recycle_recognition` |
| 实体 | 大驼峰，继承 `BaseEntity` | `RecycleBatch` |
| Mapper XML | 与 Mapper 同名，放 `resources/mapper/business/` 下 | `RecycleBatchMapper.xml` |
| 接口路径 | `/business/<业务域>` | `/business/batch` |
| 权限字符 | `business:<功能>:<动作>` | `business:batch:list` |
| 前端业务域 | `src/views/<业务域>`、`src/api/<业务域>` | `recycle/batch` |
| 字典类型 | `recycle_` 前缀 | `recycle_batch_status` |

- 类名、Mapper、Bean 名加业务前缀，避免和若依通用类重名（如 `UserService`、`TokenService`）。
- 命名使用有业务含义的完整单词，禁止 `a`、`tmp`、`data1` 这类命名；数据库表/字段小写下划线，Java 类大驼峰、方法/变量小驼峰、常量全大写下划线。

## 5. 接口规范

1. 统一返回：普通接口用 `AjaxResult`（`code` / `msg` / `data`），分页列表用 `TableDataInfo`（`code` / `msg` / `rows` / `total`）；前端按 `code` 判断业务结果，不只看 HTTP 状态码。
2. 出参使用 VO，入参使用 DTO/VO，禁止直接透传实体；DTO/VO 放 `domain/vo` 或独立 `dto` 包，字段校验使用 Jakarta Validation（`@NotBlank`、`@Size`、`@Pattern` 等），Controller 参数加 `@Validated`。
3. 接口前缀统一 `/business/**`；权限字符统一 `business:<功能>:<动作>`，菜单 SQL、后端 `@PreAuthorize("@ss.hasPermi('...')")`、前端 `v-hasPermi` 三处一致；写操作加 `@Log`。
4. 只有确实不需要登录的公开接口才用 `@Anonymous`，并精确到方法；禁止把 `@Anonymous` 标在整类上，禁止把业务路径加入 `permitAll()`；登录/令牌/当前用户复用 `SecurityUtils`、`TokenService`。
5. **接口文档注解**：新业务 Controller 加 `@Tag(name)` 与 `@Operation(summary)`；出入参 DTO/VO 字段加 `@Schema(description = "中文说明")`（项目已引入 springdoc）；已有若依控制器不强制回改。
6. 契约先行：前后端联调接口先在 Swagger/接口文档或 Apifox 中定义并双方确认；接口变更同步更新文档并通知对接方；破坏性变更升版本或保留兼容字段。
7. 分页参数、排序、时间范围遵循若依 `PageDomain` / `BaseEntity.params` 约定；`pageSize` 上限 100；导出、详情、统计、下拉框接口同样加权限和数据范围。
8. 外部调用与 AI 接口必须设置超时、重试上限、降级/取消策略；AI 由后端代理调用，前端不直连 AI 服务；流式接口支持中断，写操作带幂等键。

## 6. 错误码规范

1. 认证失败返回 `401`（未登录/会话失效），鉴权失败返回 `403`（已登录但无权限），不要混用；`AuthenticationEntryPointImpl` 和 `GlobalExceptionHandler` 的现有语义保持一致。
2. 业务错误统一抛 `ServiceException`，可带业务码和消息，由 `GlobalExceptionHandler` 转成 `AjaxResult`；禁止裸 `RuntimeException` 抛业务错误，禁止把 SQL/堆栈返回前端。
3. 如需自定义业务码，从 `10000` 起分段，避开 HTTP 状态码；同一含义全系统唯一，新增分段先更新下表并同步前端映射：

| 分段 | 归属 | 示例 |
| :-- | :-- | :-- |
| 0/200 | 成功 | 200 |
| 401/403 | 认证/鉴权 | 401 未登录、403 无权限 |
| 10000-10999 | 通用/参数 | 10001 参数校验失败 |
| 11000-11999 | 认证/用户 | 11001 验证码错误 |
| 12000-12999 | 回收业务（批次/识别/复核） | 待业务设计分配 |
| 13000-13999 | 行情/计价 | 待业务设计分配 |

4. 前端优先按 `code` 映射本地化提示，找不到再显示后端 `msg`；后端文案变化不影响前端多语言（见 `docs/theme-and-i18n.md`）。

## 7. 幂等、锁与缓存 Key

1. 防重复提交：写接口加若依 `@RepeatSubmit`（基于 Redis）；提交按钮前端加 loading/disabled。
2. 如需要跨实例互斥（防重复任务、防并发更新），在 `ruoyi-business` 内基于 Redis 实现锁并评审，锁必须设置租约/过期时间，禁止无 TTL 的锁；锁应在事务外获取和释放。
3. Redis Key 统一格式 `业务前缀:子标识:键`，全小写冒号分层，例如 `login_tokens:<uuid>`、`sys_config:<key>`、`recycle:batch:<id>`；每个 key 必须设置 TTL（会话、验证码、缓存等），禁止无 TTL 裸 key；新增前缀登记用途。
4. 缓存读写：读多写少数据才进缓存；更新统一“先写数据库，成功后删除缓存”，禁止先删缓存后写库；空结果短 TTL 防穿透、热点 key 逻辑过期/互斥重建防击穿、TTL 加随机抖动防雪崩；数据库是唯一可信源，禁止用 Redis 保存不可丢失的业务数据。

## 8. 前端与数据库强制规范

### 8.1 前端组件优先

1. 管理端优先使用 Element Plus 和若依已有封装组件（`Pagination`、`RightToolbar`、`DictTag`、`FileUpload`、`ImageUpload` 等），不引入未评审的 UI 框架；小程序端使用微信小程序原生组件，不套用 RuoYi-App。
2. 跨页面复用 ≥2 次的 UI/逻辑抽为公共组件；只内部使用的放页面 `components/`；组件命名大驼峰，props/事件写清用途。
3. 联调禁止 mock：开发即对接真实接口；接口未就绪时先按契约定义，页面只做空状态占位；所有请求走 `src/utils/request.ts`（小程序走 `utils/request.js`），页面不直接调 axios、不拼接 `VITE_APP_BASE_API`。
4. 新业务按业务域放 `src/views/<业务域>`、`src/api/<业务域>`、`src/types/`；路由由后台菜单动态生成；菜单目录 `path`、菜单 `path`、`component` 和 `views` 文件路径一一对应；组件路径不带 `views/` 前缀、不带 `.vue`、不带前导斜杠。
5. 按钮权限用 `v-hasPermi` / `checkPermi`，与后端 `@PreAuthorize`、菜单 `perms` 一致；默认不新建 Pinia store，页面状态用组件内 `ref`；共享文件（`request.ts`、`permission.ts`、`store/modules/permission.ts`、全局样式）只做最小追加。
6. 样式使用 `scoped`，颜色/字号/间距使用 `docs/theme-and-i18n.md` 的 token；新文案使用 i18n key，默认 `zh-CN`、`en-US` 增量补齐；详见 `docs/frontend-development.md`。

### 8.2 数据库字符集

1. 库、表、字段字符集统一 `utf8mb4`，排序规则 `utf8mb4_general_ci`；连接串带 `characterEncoding=utf8`；严禁 latin1、gbk、旧 utf8（3 字节）。
2. 建表必须：引擎 `innodb`、显式 `default charset = utf8mb4 collate = utf8mb4_general_ci`、每个字段带中文 comment。
3. 本地初始化使用 `scripts/init-db.ps1`（`--default-character-set=utf8mb4` 导入 `backend/sql/*.sql`）；Docker 环境如引入，必须在 compose 层固定 `--character-set-server=utf8mb4`。

### 8.3 字典规范

1. 状态/类型类字段统一使用若依数据字典 `sys_dict`，`dict_type` 一律 `recycle_` 前缀（如 `recycle_batch_status`）；前后端通过 `getDicts` / `useDict` 获取，禁止在代码里硬编码中文展示值。
2. Java 侧逻辑判断可定义枚举，但展示文案仍以字典为准；字典值发布后禁止修改含义，只可新增；字典 SQL 脚本按幂等要求交付。

## 9. Git 规范

1. 分支采用“主干 + 短分支”：`main`（可发布、受保护）、`feature/<模块>-<简述>`（功能，≤3 天）、`fix/<模块>-<简述>`（修复）、`docs/<主题>`（文档）、`release/<版本>`（发布前稳定）、`hotfix/<版本>-<简述>`（紧急修复）；不设长期 `develop`。
2. 提交格式：`type(scope): 描述`，type 取 `feat / fix / refactor / docs / test / chore`；scope 可为模块名（`backend`、`frontend`、`ai`、`docs`），如 `feat(backend): 新增回收批次分页查询`；描述写清目的，关联需求号时一并注明。
3. 提交前保证本地编译/构建/测试通过，不提交无用文件（`node_modules`、`target`、`.venv`、`dist`、日志、本地 `.env`、密钥、真实用户数据）。
4. **分支保护与 Review**：`main` 禁止直接推送、禁止强推、禁止删除；合并通过 GitHub Pull Request，至少 1 名非作者 Review，按 `docs/pr-checklist.md` 逐项核对；涉及模块/分支变更需 A 与对应模块负责人确认。
5. 发版节奏：按迭代打 tag `vX.Y.Z`（X 破坏性、Y 功能、Z 修复），附 changelog；hotfix 随时发补丁 tag。
6. PR 描述必须包含：需求/任务号（如有）、改动说明、自测证据（截图/日志/命令输出）、数据库变更说明（SQL 脚本文件名/版本）、文档同步情况。

## 10. 代码生成与测试规范

### 10.1 代码生成器

1. 新业务表建好后使用若依代码生成器生成基础代码；生成后必须人工复核并改造：实体继承 `BaseEntity`、`@TableName(excludeProperty=...)`、`del_flag` 加 `@TableLogic`、删除改为逻辑删除、查询/导出补 `del_flag='0'`、权限字符和包名符合本规范。
2. 代码生成器默认模板可能生成物理删除和未过滤删除标记的 SQL，禁止直接提交生成结果；先改模板或在生成后逐项修正，重点检查 Mapper XML 的 delete/select/join、Service 审计字段、Controller 权限/日志注解。
3. 生成后必须复核：包名、模块归属、权限标识、DTO/VO 拆分、菜单 SQL、前端按钮权限。

### 10.2 数据库变更

1. 当前项目未引入 Flyway；若依基线 SQL 在 `backend/sql/`，本地由 `scripts/init-db.ps1` 导入；业务表结构变更使用版本化 SQL 脚本放 `backend/sql/`（按评审确定的命名，如 `V20261230__recycle_batch.sql`），执行前备份、执行后验证。
2. 已执行的 SQL 脚本禁止修改或删除，需要修正时新增版本脚本；脚本必须可重复执行或带版本判断，避免重复建表/重复插入；禁止在业务代码中自动执行 DDL。
3. 如后续引入 Flyway，先新增 ADR 并评审，再迁移基线；不得擅自修改若依基础脚本或删除迁移文件。

### 10.3 测试

1. 核心链路（权限、数据范围、逻辑删除、审计字段、幂等、状态流转）必须有对应单元/接口测试；后端测试放模块 `src/test/java`，JUnit 5 编写；依赖 Redis/MySQL 的测试用 `Assumptions` 做可用性探测，不可用时跳过并说明。
2. 提交前本地跑通后端构建/测试、前端 `pnpm build:prod`、AI `pytest`、冒烟脚本 `tests/smoke/health-check.ps1`；CI 如接入按同样门禁执行。
3. 权限测试必须用普通角色/无权限角色验证 401/403、菜单、按钮、数据范围；不能用管理员账号代替普通用户。

## 11. 事务与数据一致性规范

1. 新业务声明式事务必须 `@Transactional(rollbackFor = Exception.class)`；只读事务可加 `readOnly = true`；注解加在 Service 方法级，禁止类级一刀切；同类自调用不经过代理会失效。
2. 事务内禁止：远程调用（AI/短信/第三方/OSS）、长耗时 IO、线程池异步提交；需异步的先提交事务后触发（可用事务同步回调/事件）。
3. 分布式锁（如使用）必须在事务外获取与释放，避免锁早于事务释放导致并发穿入。
4. 跨库/跨服务一致性优先“本地消息表 + 对账任务”的最终一致方案；禁止擅自引入分布式事务中间件。
5. 审计字段、状态变更和关联表更新必须在同一事务内；失败回滚，不允许半成品数据。

## 12. 数据规范

### 12.1 金额与时间

1. 金额数据库 `decimal(10,2)`，Java 侧统一 `BigDecimal`，禁止 `double` / `float` 参与金额运算；比较用 `compareTo`（位数不同 `equals` 不相等）；单位统一为元。
2. 时间数据库 `datetime`，Java 侧统一 `Date`（与若依既有体系一致，不混用 `LocalDateTime`）；序列化格式 `yyyy-MM-dd HH:mm:ss`，时区 GMT+8；禁止接口传时间戳裸值；区间查询用 `params.beginXxx` / `params.endXxx` 约定。
3. 重量、置信度等数值明确单位和小数位；金额/重量展示与计算使用统一工具，不在前端自行浮点运算。

### 12.2 分页与批量

1. `pageSize` 上限 100，超过拒绝；数据量超过 1 万的深分页禁止 `LIMIT offset,size`，改游标方案；列表接口必须分页（数据量有界的字典/枚举除外）。
2. 批量插入/更新单批 ≤500；禁止循环内单条写库，必须批量 SQL；批量删除/更新确认逻辑删除和审计字段。

## 13. 安全与缓存规范

### 13.1 越权校验（水平权限）

1. 数据范围只保证部门/角色维度；同一部门内仍需按归属隔离（如批次创建人、站点、商户等）。
2. 凡按 id 修改/删除/详情查询，Service 层必须先校验数据归属（创建人/部门/站点等匹配当前登录人），校验不通过按“数据不存在”处理，禁止透传报错。
3. 管理端跨主体操作走独立接口并记录审计日志；前端隐藏按钮不能替代后端校验。

### 13.2 出参脱敏

1. 手机号/身份证/银行卡/邮箱/姓名等敏感字段出参必须加脱敏注解（若依 `@Sensitive`），由全局序列化器自动打码；禁止手工字符串截断；导出 Excel 同样按脱敏规则处理。
2. 脱敏只影响出参，库内存原文；日志不打印敏感原文。

### 13.3 操作审计

关键写操作（审核、复核、计价、权限变更、删除等）必须加 `@Log` 操作日志，记录操作人、时间、模块、业务类型；AI 调用记录请求标识、模型版本、耗时、状态，不记录敏感原文。

### 13.4 缓存策略

1. 读多写少数据才进缓存；更新统一“先写库，后删缓存”，禁止先删缓存后写库。
2. 防穿透：空结果缓存短 TTL（30-60s）；防击穿：热点 key 逻辑过期或互斥重建；防雪崩：TTL 加随机抖动。
3. 缓存必须可重建（唯一可信源是数据库）；禁用 Redis 做不可丢失的业务数据存储；缓存 key 必须带业务前缀和 TTL。

### 13.5 富文本、文件与 AI 安全

1. 富文本入参服务端做白名单过滤（XSS），前端渲染禁止 `v-html` 直出未过滤内容。
2. 文件上传校验类型、大小、存储路径；当前使用若依本地文件上传（`ruoyi.profile` 目录，`/profile/**` 访问），不引入 x-file-storage（见 `docs/adr/0002-x-file-storage.md`）；下载校验权限和文件归属，防止路径穿越。
3. AI 调用由后端代理，设置超时、重试、熔断/降级；用户输入进入模型前过滤，系统提示词与用户输入隔离，模型输出校验后再展示/落库；工具调用最小权限，写操作二次确认；不把密钥、真实用户数据、未脱敏样本写入提示词或评测数据。

## 14. 性能与发布运维规范

### 14.1 慢 SQL 与索引

1. 接口响应超 500ms 必须排查；慢 SQL 优化必须附 `EXPLAIN` 结果。
2. 联合索引遵循最左前缀；禁止对低基数列（如 status）单独建索引当主力过滤；新增查询条件注意索引命中。
3. 代码中禁止手写 `SELECT *`（代码生成器产物除外，生成后按需裁剪列）；分页/导出/统计 SQL 必须走索引和删除标记过滤。

### 14.2 接口版本

当前统一 `/business/**`；对外或跨端接口如需要版本，采用 `/app/v1/**`、`/merchant/v1/**` 等前缀；破坏性变更（删字段/改语义）升版本，老版本保留至少一个迭代周期并通知调用方。

### 14.3 发布与回滚

1. 发布打 tag `vX.Y.Z`（X 破坏性、Y 功能、Z 修复），附 changelog。
2. 回滚 = 重新部署上一版本 jar/前端 `dist`；数据库变更只增不改（新列可空/带默认值，禁止直接删改旧列语义）；当前无 Flyway，SQL 脚本按版本管理，回滚前先备份。
3. 生产/演示环境发布先灰度或观察窗口，观察错误率、核心接口耗时、AI 调用失败率后再全量。

### 14.4 告警与健康检查

生产/预发接入 webhook 告警（钉钉/企业微信/飞书等）：健康检查失败、错误率突增、慢查询量超阈值时推送；本地/测试使用 `tests/smoke/health-check.ps1` 和 `/business/health`、`/health` 检查。阈值按试运行数据设定，不拍脑袋。

### 14.5 多端登录策略

1. 当前沿用若依默认会话策略（每个登录生成独立 UUID，允许多会话）；如需“单端在线/同端互踢/并发登录控制”，在 Redis 侧实现并评审（见 `docs/modules-and-branches.md` 与 JWT 相关规范）。
2. 用户被禁用、删除、强制下线、重置密码等场景，如需立即失效，必须删除 Redis 在线会话；仅改用户状态不会自动踢掉旧会话。

## 15. 团队协作规范

### 15.1 代码风格

1. 全仓库遵循根目录 `.editorconfig`（Java 4 空格、前端/小程序 2 空格、UTF-8、LF）；IDE 需安装 EditorConfig 插件，PR 不允许出现纯格式改动噪音。
2. 函数体超过 50 行或嵌套超过三层应拆分；一个方法只做一件事；Controller 不写业务逻辑，Service 不拼 HTTP 响应。

### 15.2 Code Review

1. Review 依据 `docs/pr-checklist.md` 逐项核对（规范/安全/事务并发/数据性能/接口契约/测试文档六组）。
2. Reviewer 对“涉及项”未通过的 PR 明确打回理由；作者修复后逐条回复处理结果；作者不能自审自批。
3. 本清单随规范演进同步更新；评审记录保留在 GitHub PR 和 `docs/modules-and-branches.md`。

### 15.3 数据库设计评审

建表/改表 PR 必须通过以下自查（Reviewer 复核）：

- [ ] 命名前缀 `recycle_` 小写下划线；公共字段齐全（`create_by/create_time/update_by/update_time/remark/del_flag`）
- [ ] `utf8mb4` + 中文 comment；实体继承 `BaseEntity` + `@TableName` + `@TableLogic`
- [ ] 索引：关联查询字段、组合索引最左前缀；新增查询附 `EXPLAIN`
- [ ] 数据量级预估（年增行数）与归档/清理策略（大表必须给出）
- [ ] 状态/类型字段是否走字典（`recycle_` 前缀）
- [ ] 变更以版本化 SQL 脚本提交到 `backend/sql/`，未改已执行脚本；脚本可重复执行或带版本判断
- [ ] 唯一索引兼容逻辑删除

### 15.4 公共资源与权限申请

1. 测试库、Redis、对象存储、第三方平台账号（短信/小程序/支付等）统一向项目管理员申请登记，禁止个人私自创建后不上报。
2. 密钥只在申请渠道传递，禁止出现在代码、群聊、PR、文档中；泄露立即轮换。
3. 生产环境与数据访问需管理员审批，禁止私自连生产库查数；GitHub 仓库权限由管理员添加成员。

### 15.5 测试数据管理

1. 造数脚本统一放 `backend/sql/testdata/`（如启用）：幂等、虚构内容、统一测试主体；禁止导入/复制生产数据（含截图外发）。
2. 测试账号、测试图片、识别样本使用脱敏/合成数据；AI 评测集单独管理，按 `agents.md` 登记。

### 15.6 性能基线（发布门禁）

1. 上线前核心接口须给出压测结果：P99 ≤ 500ms、错误率 0%；报告链接附在 PR 描述（实训/演示环境按实际硬件记录基线，达不到需说明原因和优化计划）。
2. 新增慢查询（>500ms）不得带入生产；发布后在观察期对照基线核对。
