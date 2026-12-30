# 项目模块与 GitHub 分支方案（评审稿）

> 文档版本：v1.0（2026-12-30）  
> 状态：待评审  
> 评审对象：17组项目模块划分、GitHub 仓库形态、分支策略、模块负责人和评审门禁。  
> 评审通过后，本文件作为仓库与分支管理的执行依据；变更模块或分支策略需再次评审。

## 1. 仓库形态

- 采用 GitHub **monorepo（单仓库多模块）**：后端、管理端、小程序、AI 服务、文档、脚本、测试放在同一个仓库，便于统一版本、统一评审和一体化交付。
- 仓库名：`Recycle`，地址：`https://github.com/ltttt09/Recycle.git`，默认分支：`main`。
- 默认分支：`main`，保持随时可发布。
- 当前本地状态：已在 `D:\实训项目\project17` 初始化 Git 仓库，`main` 为基线分支（初始提交 `93ea598`，环境模板补充 `f237af4`），规范稿在 `docs/project-norms` 分支；GitHub 远程仓库已创建，`main` 与 `docs/project-norms` 分支已推送，规范稿待评审。
- 上游基线：`backend/` 来自 RuoYi-Vue 3.9.3（commit `e7e155063cfd8d6993625835b5bd3910260cc981`），`frontend/` 来自 RuoYi-Vue3 3.9.3 typescript 分支（commit `91d65691c9f0d9648f1a43088035cd411d19e7c4`）。原独立克隆的 git 元数据已备份到工作区外，上游版本以 `docs/development-setup.md` 记录为准。

## 2. 模块划分

| 模块 | 目录 | 职责 | 负责人 | 配合 | 允许改动 | 禁止改动 |
|---|---|---|---|---|---|---|
| 项目规范与文档 | 根目录规范文件、`docs/` | README、rules、deploy、agents、评审记录、需求/设计/测试/验收文档 | A | B、C | 规范、设计、报告、评审记录 | 业务代码、RuoYi 源码 |
| 后端业务 | `backend/ruoyi-business/` | 批次、核验、判定、行情、权限等业务接口与数据访问 | B | C、A | 新模块内 Controller/Service/Mapper/DAO/Domain/VO/Config | RuoYi 自带模块源码；根 POM/admin POM 除最小追加外的改动 |
| 后端基础 | `backend/ruoyi-admin`、`ruoyi-framework`、`ruoyi-system`、`ruoyi-common`、`ruoyi-quartz`、`ruoyi-generator` | 若依基线能力 | 冻结 | — | 不修改 | 任何 Java/资源改动（经专项评审批准的装配除外） |
| AI 服务 | `ai/` | 识别、计价辅助、提示词、模型调用、评估 | B | A、C | `app/`、`tests/`、提示词、评估资产 | 真实密钥、真实用户数据、未登记模型参数 |
| 管理端 | `frontend/` | RuoYi-Vue3 管理端业务页面、接口、类型、主题与多语言 | C | B、A | `src/views/<业务域>/`、`src/api/<业务域>/`、`src/types/`、`src/locales/`（规划） | 改 `views/system`/`api/system` 塞新业务；改 `request.ts`/`permission.ts` 核心逻辑 |
| 小程序端 | `miniprogram/` | 现场采集、拍照/上传、复核结果查看 | C | B、A | `pages/<业务域>/`、`utils/`、`locales/`（规划） | 引入 RuoYi-App 或其他现成框架 |
| 测试与验收 | `tests/` | 接口、端到端、冒烟、验收脚本 | C | B、A | `tests/api`、`tests/e2e`、`tests/smoke` | 删除他人未合并测试、弱化断言 |
| 脚本与部署 | `scripts/`、`deploy/` | 初始化、构建、部署模板、环境变量示例 | C | B、A | 脚本、Nginx/环境模板 | 写入真实密钥、生产数据 |
| 需求与报告 | `docs/reports/` | 需求调研、需求分析等报告 | A | B、C | 报告文档 | 业务代码 |

模块边界原则：

1. 新增业务代码只进 `backend/ruoyi-business/`；不修改 RuoYi 自带模块源码，根 POM 和 `ruoyi-admin/pom.xml` 只做最小装配追加。
2. 管理端新业务按业务域建平行目录，路由优先由后台菜单动态生成；默认不新建 Pinia store。
3. 小程序端使用原生微信小程序；AI 服务由后端代理调用，前端不直连 AI 服务。
4. 新增顶层模块、拆分子模块、引入新服务或改变依赖方向，必须先修改本文件并走评审，不得先建目录后补评审。

## 3. 分支策略

采用“主干 + 短分支”，不设长期 `develop` 分支，避免多分支长期漂移。

| 分支 | 命名 | 来源 | 合入 | 生命周期 | 用途 |
|---|---|---|---|---|---|
| 主分支 | `main` | — | — | 长期 | 可发布基线，受保护 |
| 功能分支 | `feature/<模块>-<简述>` | `main` | `main` | ≤ 3 天 | 新功能/业务模块 |
| 修复分支 | `fix/<模块>-<简述>` | `main` | `main` | ≤ 3 天 | 缺陷修复 |
| 文档分支 | `docs/<主题>` | `main` | `main` | ≤ 3 天 | 规范、设计、评审材料 |
| 发布分支 | `release/<版本>` | `main` | `main` | 发布后删除 | 发布前稳定 |
| 热修复 | `hotfix/<版本>-<简述>` | `main` | `main` | 修复后删除 | 紧急线上修复 |

模块分支示例：

| 负责人 | 分支示例 | 说明 |
|---|---|---|
| B | `feature/backend-batch`、`feature/backend-recognition`、`feature/ai-recognition`、`fix/backend-data-scope` | 后端业务、AI 识别、后端修复 |
| C | `feature/frontend-recycle-batch`、`feature/miniprogram-capture`、`fix/frontend-route`、`docs/deploy` | 管理端、小程序、测试/部署 |
| A | `docs/project-norms`、`docs/requirements`、`docs/review` | 规范、需求、评审记录 |

分支规则：

1. 功能分支从最新 `main` 拉出；开发期间每天同步 `main`，减少合并冲突。
2. 分支生命周期不超过 3 天；任务大时拆成多个小分支，按“可运行、可评审”粒度提交。
3. 一个分支只做一件事；不把后端、前端、小程序、AI 多个不相关功能塞进同一个 PR。
4. 合并后删除远端分支；不删除他人未合并分支，不重写他人提交历史。
5. `main` 禁止直接推送、禁止强推、禁止删除；只通过 GitHub Pull Request 合入。

## 4. 评审与门禁

### 4.1 评审角色

| 角色 | 成员 | 职责 |
|---|---|---|
| 项目负责人 | A | 需求范围、文档与验收、评审组织、模块/分支变更确认 |
| 技术负责人/后端 AI | B | 后端、数据库、接口、权限、AI 方案与评审 |
| 前端/小程序/测试 | C | 管理端、小程序、测试、部署与评审 |
| 非作者评审人 | 任一非作者成员 | 合并请求至少 1 名非作者评审通过 |

### 4.2 评审流程

1. 作者从 `main` 拉分支，完成自测后提交 GitHub Pull Request。
2. 至少 1 名非作者评审；涉及模块边界、数据库、权限、公共接口、部署或 AI 模型/提示词的改动，需 A 与对应模块负责人共同确认。
3. 评审意见全部关闭后合并；作者不能自审自批，禁止绕过评审。
4. 合并后删除分支；在 `docs/modules-and-branches.md` 的评审记录表登记模块/分支类评审结论。
5. 当前评审方式：`git diff main...docs/project-norms` 查看规范稿，或在 GitHub 打开 PR：`https://github.com/ltttt09/Recycle/pull/new/docs/project-norms`；评审通过后合并到 `main`。

### 4.3 评审检查清单

- [ ] 模块归属正确，未修改 RuoYi 自带模块源码，根 POM/admin POM 仅最小追加。
- [ ] 分支命名、来源、目标符合第 3 节；分支生命周期不超过 3 天。
- [ ] 新增接口有 `@PreAuthorize`、`@Log`，查询入口有数据范围；前端权限字符与后端、菜单 SQL 一致。
- [ ] 表结构有 `del_flag CHAR(1)` 和五个审计字段；删除为逻辑删除；自定义 SQL/关联/导出过滤 `del_flag='0'`。
- [ ] 前端页面/路由/菜单组件路径一致；请求走 `request.ts`；未改核心拦截器。
- [ ] 配置无硬编码密钥/本地路径；日志脱敏；无真实用户数据。
- [ ] 构建、测试、冒烟通过；文档和 `agents.md` 已同步。
- [ ] 改动范围可用 `git diff --stat` 解释，无无关文件。

## 5. 评审记录

| 版本 | 日期 | 评审内容 | 评审人 | 结论 | 备注 |
|---|---|---|---|---|---|
| v1.0 | 2026-12-30 | 项目模块、GitHub 仓库形态、分支策略、模块负责人 | A、B、C | 待评审 | 已推送 GitHub，PR 待评审；通过后合并到 `main` |

> 评审通过时，将“待评审”改为“通过”，补充评审日期、评审人和意见；未通过则记录修改项并升版本号重新评审。

## 6. GitHub 落地步骤

评审通过后按以下顺序执行：

1. 使用已创建的 GitHub 仓库 `Recycle`（`https://github.com/ltttt09/Recycle.git`），默认分支 `main`。
2. 本地检查：`git status` 干净、无密钥、无 `node_modules`/`target`/`.venv`；确认 `.gitignore` 生效。
3. 远端 `origin` 已添加并推送 `main` 与 `docs/project-norms` 分支；评审通过后合并到 `main`。
4. 开启 `main` 保护：禁止直接推送、禁止强推、禁止删除，PR 至少 1 人评审通过。
5. 添加 A/B/C 为开发者，配置模块负责人；开启 PR 评审。
6. 可选：配置 GitHub Actions 或本地脚本执行后端构建、前端构建、AI 测试、冒烟检查。
7. 首次推送后在本文档记录远端地址、保护规则和评审记录；后续模块/分支变更按第 4 节执行。

## 7. 待评审确认项

请评审人重点确认以下事项：

1. 仓库形态采用 monorepo，仓库名 `Recycle`，默认分支 `main`。
2. 模块划分与负责人：A 规范/文档/需求；B 后端/AI；C 管理端/小程序/测试/部署。
3. 分支策略采用“主干 + 短分支”，不设长期 `develop`；功能分支生命周期不超过 3 天。
4. `main` 保护规则和 PR 至少 1 名非作者评审。
5. 当前规范稿在 `docs/project-norms` 分支，待评审通过后合并到 `main`。
