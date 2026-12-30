# 后端开发规范

> 适用模块：`backend/ruoyi-business/`（后续如新建 `ruoyi-ai` 等业务模块同样适用）。  
> 基线：RuoYi-Vue 3.9.3、Spring Boot 4.1.2、JDK 17+、MyBatis-Plus 3.5.19。  
> 维护人：B（后端/AI）；评审人：A 或非作者成员。

## 1. 总原则

1. 不修改 RuoYi 自带模块（`ruoyi-admin`、`ruoyi-framework`、`ruoyi-system`、`ruoyi-common`、`ruoyi-quartz`、`ruoyi-generator`）的 Java 代码和资源。
2. 新增业务代码全部放在 `backend/ruoyi-business/`；根 `pom.xml` 的 `modules` 和 `ruoyi-admin/pom.xml` 的依赖只做最小追加。
3. 依赖方向：`ruoyi-business` → `ruoyi-framework` → `ruoyi-system` → `ruoyi-common`；禁止反向依赖，禁止依赖 `ruoyi-admin`。
4. 复用若依的登录、权限、数据范围、缓存、分页、异常、操作日志能力，不重复造一套。
5. 代码以可读、可测试、可评审为先；不新增无收益的抽象和兼容层。

## 2. 目录与包结构

```text
backend/ruoyi-business/
├─ pom.xml
└─ src/main/
   ├─ java/com/ruoyi/business/
   │  ├─ config/         模块内配置（如 MybatisPlusConfig）
   │  ├─ controller/     控制器，按业务域组织
   │  ├─ service/        服务接口
   │  ├─ service/impl/   服务实现
   │  ├─ mapper/         数据访问接口
   │  ├─ dao/            复杂查询/数据访问封装（按需）
   │  ├─ dao/impl/
   │  ├─ domain/         实体
   │  └─ domain/vo/      请求/响应 VO
   └─ resources/mapper/business/  Mapper XML
```

- 包名统一 `com.ruoyi.business.<业务域>`；控制器、服务、Mapper 按业务域命名，避免和若依通用类重名（如 `UserService`、`TokenService`）。
- 启动类 `RuoYiApplication` 在 `com.ruoyi` 包，默认扫描 `com.ruoyi.**`；`ApplicationConfig` 已配置 `@MapperScan("com.ruoyi.**.mapper")`，不需要重复扫描。
- Mapper XML 放在 `resources/mapper/business/`，匹配 `mybatis.mapperLocations: classpath*:mapper/**/*Mapper.xml`；实体放在 `com.ruoyi.**.domain`，匹配 `typeAliasesPackage`。
- 不新建 `@SpringBootApplication`、不重复 `@ComponentScan`/`@MapperScan`、不覆盖 `DataSource`/`SqlSessionFactory`/`SecurityFilterChain` 等基础 Bean。

## 3. 表与实体规范

### 3.1 业务表

业务表必须包含：

| 字段 | 类型 | 说明 |
|---|---|---|
| `create_by` | `VARCHAR(64)` | 创建人 |
| `create_time` | `DATETIME` | 创建时间 |
| `update_by` | `VARCHAR(64)` | 更新人 |
| `update_time` | `DATETIME` | 更新时间 |
| `remark` | `VARCHAR(500)` | 备注 |
| `del_flag` | `CHAR(1)` | 逻辑删除：`0` 未删除，`1` 已删除；禁止 `INT`/`TINYINT` |

- 表名、字段名使用小写下划线；主键、业务键、索引、唯一约束在表设计文档中说明。
- 需要业务唯一键时，唯一索引要兼容逻辑删除：使用生成列（未删除时等于业务键、删除时为 `NULL`）或联合唯一索引并处理多次删除冲突；不能因为已删除数据占用唯一键导致业务无法重建。
- 状态、类型等枚举字段使用字符型并配套字典，避免魔法数字；字典类型统一业务前缀。

### 3.2 实体

```java
@TableName(value = "business_batch", excludeProperty = { "searchValue", "params" })
public class BusinessBatch extends BaseEntity
{
    private Long batchId;
    // 其他业务字段

    @TableLogic(value = "0", delval = "1")
    private String delFlag;
}
```

- 实体继承 `BaseEntity`，复用 `createBy`、`createTime`、`updateBy`、`updateTime`、`remark`、`searchValue`、`params`。
- `@TableName` 必须排除 `searchValue`、`params` 两个非数据库字段；否则 MyBatis-Plus 会当成表列。
- `delFlag` 加 `@TableLogic`；全局配置在 `MybatisPlusConfig` 中已设置逻辑删除字段 `delFlag`、删除值 `1`、未删除值 `0`，实体注解与全局配置保持一致。
- 请求/响应使用 VO，不直接把实体暴露给前端；VO 放 `domain/vo/`，转换逻辑放 Service 或独立转换器。
- 字段校验使用 Jakarta Validation（`@NotBlank`、`@Size`、`@Pattern` 等），Controller 参数加 `@Validated`。

## 4. Controller 规范

- 路径统一业务前缀，例如 `/business/batch`、`/business/recognition`；权限字符统一 `business:<功能>:<动作>`，例如 `business:batch:list`、`business:batch:add`、`business:batch:edit`、`business:batch:remove`、`business:batch:export`。
- 每个接口必须加 `@PreAuthorize("@ss.hasPermi('business:xxx:yyy')")`；写操作加 `@Log(title = "...", businessType = BusinessType.XXX)`。
- 只有确实不需要登录的公开接口才用 `@Anonymous`，并精确到方法；禁止把 `@Anonymous` 标在整个控制器上，禁止把业务路径加入 `permitAll()`。
- Controller 继承 `BaseController`，使用 `success()`、`error()`、`toAjax()`、`getDataTable()`、`startPage()`；分页列表返回 `TableDataInfo`，普通接口返回 `AjaxResult`。
- Controller 不写业务逻辑、不直接调 Mapper；只做参数接收、校验、权限注解、调用 Service、返回统一结果。
- 文件上传/下载使用若依现有工具和配置，校验文件类型、大小、存储路径；不拼接用户输入到路径。
- 接口文档与代码同仓维护；新增/修改接口同步更新接口文档或 Swagger 注解。

### 4.1 接口示例

```java
@PreAuthorize("@ss.hasPermi('business:batch:list')")
@GetMapping("/list")
public TableDataInfo list(BusinessBatch batch)
{
    startPage();
    List<BusinessBatch> list = batchService.selectBatchList(batch);
    return getDataTable(list);
}
```

- 查询条件放在 `BaseEntity` 的 `params` 中时，Mapper XML 使用 `#{params.xxx}`，不要用 `${}` 拼接用户输入。
- 只有数据范围片段使用 `${params.dataScope}`，且由 `DataScopeAspect` 生成，不接受前端直接传值。

## 5. Service 与事务规范

- Service 接口放 `service/`，实现放 `service/impl/`；业务规则、权限外的数据校验、审计字段、事务边界都在 Service。
- 查询方法按需加 `@DataScope(deptAlias = "d", userAlias = "u")`；Mapper XML 中必须实际使用 `${params.dataScope}`，并给数据范围条件加括号，避免 `OR` 优先级导致越权。
- 写方法加 `@Transactional(rollbackFor = Exception.class)`；事务方法必须是 public，且从外部 Bean 调用，避免同类自调用导致事务失效。
- 事务里不做远程调用、文件上传、AI 长耗时请求；需要跨服务/消息时考虑补偿或异步任务。
- 业务异常统一抛 `ServiceException`，可带业务码和消息；不吞掉 `AccessDeniedException`、`AuthenticationException`；不把 SQL 异常直接暴露给前端。
- 审计字段：新增设置 `createBy`、`createTime`，修改设置 `updateBy`、`updateTime`；可从 `SecurityUtils.getUsername()` 取当前用户，定时任务/匿名场景使用明确系统账号。若使用 MyBatis-Plus `MetaObjectHandler`，要保证字段填充策略与全局配置一致。
- 删除只做逻辑删除：调用 MyBatis-Plus 逻辑删除方法或显式更新 `del_flag` 和审计字段；禁止业务代码物理删除。
- 查询、统计、导出、关联查询、下拉框都要过滤 `del_flag='0'`；自定义 SQL 不会自动应用 `@TableLogic`，必须手写条件。

## 6. Mapper 与 SQL 规范

- 简单 CRUD 优先使用 MyBatis-Plus 通用 Mapper；复杂查询放 XML，XML 的 `namespace` 使用 Mapper 接口全限定名。
- 所有查询显式列出字段，禁止 `select *`；分页由 PageHelper 处理，不手写分页 SQL。
- 自定义 SQL 必须显式加 `del_flag='0'`；关联查询对主表和关联表分别加；`LEFT JOIN` 的关联表条件放在 `ON` 或 `WHERE` 并确认不破坏主表数据。
- 禁止字符串拼接用户输入；`${}` 仅允许用于受控的数据范围片段 `${params.dataScope}`，且来源只能是 `DataScopeAspect`。
- 批量操作控制单次数量，避免超大事务；批量删除/更新确认逻辑删除和审计字段；导出 SQL 同样加数据范围和删除标记。
- 统计、汇总、唯一性校验、详情、下拉框都视为查询入口，必须过滤删除标记和数据范围。
- SQL 变更需在 PR 中说明索引、性能影响和回滚方式；新增查询条件注意索引命中。

## 7. 权限与数据范围

- 权限字符：`business:<功能>:<动作>`；菜单 SQL、后端 `@PreAuthorize`、前端 `v-hasPermi` 三处必须一致。
- 超级管理员（`userId=1`/`roleId=1`）拥有 `*:*:*`，数据范围切面跳过；权限测试使用普通角色，不用管理员代替。
- 数据范围：`@DataScope` 按角色拼接全部、自定义、本部门、本部门及以下、仅本人；无匹配权限时拼 `dept_id = 0` 表示无数据。
- 角色/菜单权限变更后，在线用户缓存可能未刷新；涉及权限的变更要按若依现有刷新逻辑处理，测试时重新登录或用新会话验证。
- 不直接信任前端传来的用户 ID、部门 ID、权限字符；以 `SecurityUtils` 当前登录用户和数据库权限为准。

## 8. 异常与日志

- 业务异常抛 `ServiceException`；参数校验异常由 `GlobalExceptionHandler` 处理；不要自定义返回 401 表示业务失败。
- 统一响应：`AjaxResult`（`code`/`msg`/`data`）、`TableDataInfo`（`code`/`msg`/`rows`/`total`）；前端按 `code` 判断。
- 日志包含请求标识、模块、关键参数、耗时、状态；不打印密码、令牌、密钥、完整手机号/身份证号/邮箱。
- 操作日志使用 `@Log` 记录新增、修改、删除、导出、授权等敏感操作；AI 调用记录请求标识、模型版本、耗时、状态，不记录敏感原文。
- 异常日志保留堆栈便于定位，但返回给前端的消息不暴露 SQL、表结构、内部路径。

## 9. 安全要求

- 所有业务接口必须鉴权；公开接口精确使用 `@Anonymous`；禁止用 `permitAll()` 放行大范围路径。
- 查询入口必须做数据范围；写接口必须校验数据归属和状态，防止越权修改他人数据。
- 文件上传校验扩展名、MIME、大小、存储路径；下载校验权限和文件归属，防止路径穿越。
- 防止 SQL 注入、XSS、重复提交、越权、敏感信息泄露；使用若依现有 `@RepeatSubmit`、XSS 过滤、脱敏工具。
- 不把真实密钥、真实用户数据写入代码、测试数据、日志或文档；测试数据使用脱敏/合成数据。
- AI 调用由后端代理，设置超时、重试、熔断/降级；模型输出校验后再落库或展示，不直接执行模型返回的写操作。

## 10. 测试与验收

- 后端构建：`mvn -pl ruoyi-admin -am package -DskipTests` 通过；发布前跑测试。
- 单元/接口测试覆盖：正常查询、分页、参数校验、权限 401/403、数据范围、逻辑删除、审计字段、唯一键冲突、事务回滚。
- 低权限账号直接调用接口验证：无权限返回 403，未登录/会话失效返回 401；管理员不能代替普通用户测试。
- 删除后验证：列表/详情/关联/统计/导出不可见，唯一键可重建，审计字段正确。
- 自定义 SQL、关联查询、导出是逻辑删除和数据范围最容易漏的地方，评审时逐条核对。
- 冒烟脚本：`tests/smoke/health-check.ps1`；接口测试放 `tests/api/`。

## 11. 评审检查清单

- [ ] 只改 `ruoyi-business`，未改 RuoYi 自带模块；根 POM/admin POM 仅最小追加。
- [ ] 包名、类名、Mapper 命名带业务前缀，无同名 Bean/扫描冲突。
- [ ] 实体继承 `BaseEntity`，`@TableName` 排除 `searchValue`/`params`，`delFlag` 有 `@TableLogic`。
- [ ] 表有 `del_flag CHAR(1)` 和五个审计字段；删除为逻辑删除；自定义 SQL/关联/导出过滤 `del_flag='0'`。
- [ ] Controller 有 `@PreAuthorize`/`@Log`；查询有 `@DataScope`，XML 使用 `${params.dataScope}`。
- [ ] 事务加 `rollbackFor = Exception.class`，无同类自调用；异常走 `ServiceException`。
- [ ] 无硬编码密钥/本地路径；日志脱敏；无真实用户数据。
- [ ] 测试覆盖权限、数据范围、逻辑删除、审计、异常；构建通过。

## 12. 禁止事项

1. 修改 RuoYi 自带模块源码或资源；在 `ruoyi-admin` 里写业务 Controller。
2. 在业务代码里物理删除数据，或自定义 SQL 漏 `del_flag='0'`。
3. 控制器直接调 Mapper、跳过 Service 的数据范围和事务。
4. 用 `@Anonymous` 放开整个控制器或业务路径；用管理员账号代替普通用户验收。
5. 把密钥、真实用户数据、完整请求体写进日志/文档/测试数据。
6. 新增同名 Bean、重复 `@MapperScan`/`@ComponentScan`、覆盖基础 Bean。
