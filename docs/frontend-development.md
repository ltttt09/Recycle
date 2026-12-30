# 前端开发规范

> 适用对象：管理端 `frontend/`（RuoYi-Vue3）与小程序端 `miniprogram/`（微信小程序原生）。  
> 基线：RuoYi-Vue3 3.9.3、Vue 3.5.46、Element Plus 2.14.4、Vite 6.4.6、TypeScript 5.9.3、pnpm 10.17.1。  
> 维护人：C（前端/小程序/测试）；评审人：A 或非作者成员。

## 1. 总原则

1. 管理端基于 RuoYi-Vue3 原结构开发，不引入新的前端框架或 UI 库；小程序端使用微信小程序原生，不套用 RuoYi-App。
2. 新业务按业务域建平行目录，不往 `views/system`、`api/system` 塞新业务。
3. 路由优先由后台菜单动态生成；页面、菜单、组件路径必须一一对应。
4. 所有接口统一走 `src/utils/request.ts`（小程序走 `utils/request.js`），页面不直接调用 axios，不拼接 `VITE_APP_BASE_API`。
5. 默认不新建 Pinia store；页面状态用组件内 `ref`，跨页面共享状态才建 store 并说明理由。
6. 共享文件（`request.ts`、`permission.ts`、`store/modules/permission.ts`、全局样式）只做最小追加，不改核心逻辑。

## 2. 管理端目录规范

```text
frontend/src/
├─ api/<业务域>/
│  ├─ index.ts          接口函数
│  └─ types.ts          请求/响应类型（或放 src/types/<业务域>/）
├─ types/
│  ├─ <业务域>.ts       业务类型
│  └─ api/              现有系统接口类型
├─ views/<业务域>/
│  └─ <功能>/
│     ├─ index.vue      页面入口
│     └─ components/    页面私有组件
├─ locales/             多语言资源（规划，见 docs/theme-and-i18n.md）
├─ assets/styles/       全局样式与主题变量
└─ utils/               统一请求、权限、字典等工具
```

- 目录名使用小写短横线或业务语义单词；同一业务域在 `api`、`types`、`views`、菜单 `path`、`component` 中保持同一前缀。
- 页面入口统一 `index.vue`；页面私有组件放页面 `components/`，不把业务组件塞进全局 `src/components`。
- API 层 `index.ts` 只做请求封装和类型标注，不写业务判断；类型文件显式声明，避免 `any`。
- 不新建 `src/views/recycle` 以外的业务域目录，除非在 `docs/modules-and-branches.md` 评审通过。

## 3. 路由与菜单

- 后台菜单目录 `path=<业务域>`、`component` 为空；菜单 `path=<功能>`、`component=<业务域>/<功能>/index`；文件放 `src/views/<业务域>/<功能>/index.vue`。
- 最终路由 `/<业务域>/<功能>`；路由名默认取 `routeName` 或 `path` 首字母大写，避免重复。
- `component` 不能带 `views/` 前缀、不能带 `.vue`、不能带前导斜杠；`loadView` 用 `views/` 后的相对路径精确匹配，大小写敏感。
- 菜单 `visible=1` 只是侧边栏隐藏，路由仍存在；停用菜单 `status=1` 不返回路由和权限。隐藏页面用 `visible=1`，不要用停用代替。
- 不手写动态路由绕过菜单权限；固定路由才放 `router/index.ts`，并确认权限过滤。
- 路由/菜单变更后重新登录或刷新页面，让 `permissionStore` 重新生成路由。

## 4. 权限控制

- 按钮权限用 `v-hasPermi="['business:batch:add']"` 或 `v-hasRole`；条件渲染用 `checkPermi([...])`/`checkRole([...])` 配合 `v-if`。
- 权限字符必须与后端 `@PreAuthorize`、菜单 SQL 的 `perms` 三处一致；命名 `business:<功能>:<动作>`。
- `v-hasPermi` 只在 `mounted` 执行一次，不是响应式的；权限变化后刷新页面或重新登录；需要响应式用 `v-if="checkPermi(...)"`。
- 路由级权限控制页面访问，按钮权限控制操作入口，接口级权限才是最终防线；前端隐藏不能替代后端校验。
- 字段、操作列、导出/下载按钮按权限控制；敏感字段展示由后端脱敏或不下发，前端不自行拼接“安全数据”。

## 5. 接口请求

- 所有请求通过 `import request from '@/utils/request'`；不直接 `import axios`，不拼接 `import.meta.env.VITE_APP_BASE_API`。
- API 函数签名和返回类型明确，例如：
  ```ts
  export function listBatch(query: BatchQuery): Promise<TableDataInfo<Batch>> {
    return request({ url: '/business/batch/list', method: 'get', params: query })
  }
  ```
- 统一响应 `code`/`msg`/`data` 或 `rows`/`total`；401/403 由 `request.ts` 拦截器处理，页面不重复跳登录。
- 防重复提交使用现有 `@RepeatSubmit`/请求封装能力；提交按钮加 loading/disabled，避免重复点击。
- 长耗时接口（AI 识别、导出）在单次请求传 `timeout` 覆盖默认 10 秒；重试在 API 层封装，只重试幂等请求和网络/超时/5xx，不重试 401/403/400/业务错误。
- 流式接口用独立封装（`fetch` + `ReadableStream` 或 SSE），带 `Authorization: Bearer <token>`、`AbortController` 取消和错误处理；不改 `request.ts` 全局拦截器。
- 不在前端保存模型密钥、数据库密码等敏感配置；`VITE_*` 只放公开配置。

## 6. 组件与交互

- 优先使用 Element Plus 现有组件和若依封装组件（`Pagination`、`RightToolbar`、`DictTag`、`FileUpload`、`ImageUpload` 等），不重复造轮子。
- 样式使用 `scoped`；不覆盖全局样式；颜色、间距、圆角、字号使用 `docs/theme-and-i18n.md` 的 token/CSS 变量，不硬编码。
- 页面必须覆盖加载、空态、错误、禁用、提交中、无权限等状态；表格/表单在窄屏下可用，长文本截断并保留提示。
- 表格列宽、操作列按钮数量控制；导出/批量操作放工具栏，危险操作二次确认。
- 表单校验使用 Element Plus rules + 后端校验；错误提示定位到字段，不吞掉接口错误。
- 可访问性：使用语义标签、按钮可键盘聚焦、图标按钮有 `aria-label`/提示；状态不能只靠颜色表达。
- 不写无信息量的装饰文字、Emoji 和夸张动效；高频操作不加动画，动效只用于反馈。

## 7. 状态管理

- 页面数据、加载状态、表单状态用组件内 `ref`/`reactive`；不把页面级数据塞进 Pinia。
- 跨页面共享状态（如用户信息、字典、主题、语言）才建 store；新建 store 需在 PR 说明理由。
- 用户信息、权限、路由使用现有 `userStore`、`permissionStore`，不复制一套权限逻辑。
- 字典使用现有 `useDict`/字典缓存，不在页面硬编码字典项；字典类型统一业务前缀。

## 8. 小程序端规范

```text
miniprogram/
├─ app.js / app.json / app.wxss
├─ pages/<业务域>/<功能>/
│  ├─ index.js / index.json / index.wxml / index.wxss
├─ utils/
│  ├─ config.js          后端 BASE_URL
│  ├─ request.js         统一请求、token、错误处理
│  └─ i18n.js            多语言工具（规划）
├─ locales/              多语言资源（规划）
└─ styles/               主题变量（规划）
```

- 页面按 `pages/<业务域>/<功能>/` 组织，页面私有组件放页面目录；不把业务页面堆在根目录。
- 所有请求走 `utils/request.js`；token 存储、401 跳登录、错误提示统一处理；页面不直接 `wx.request`。
- 本地 `BASE_URL` 为 `http://localhost:8080`；真机需局域网地址或已备案 HTTPS 域名，并在微信公众平台配置合法域名。
- 主题变量和组件样式复用 `docs/theme-and-i18n.md` 的 token；不硬编码颜色/字号。
- 页面必须处理相机/相册授权失败、上传失败、网络异常、空数据、加载中；拍照/上传前校验权限和文件大小。
- 小程序发布前完成体验版验证；不把 `appid`、密钥等敏感信息写入文档。

## 9. 主题与多语言

- 主题颜色、字体、圆角、间距、暗黑模式、图表配色按 [theme-and-i18n.md](theme-and-i18n.md) 执行；不新增游离色值。
- 新业务页面文案使用 i18n key，不硬编码中文/英文字符串；默认 `zh-CN`，`en-US` 增量补齐，缺失回退 `zh-CN`。
- 菜单标题、字典标签、错误码、校验消息的 key 命名和文件结构见 `theme-and-i18n.md`；用户输入/业务数据不翻译。
- 英文文案可能更长，布局要能容纳；按钮、表头、标签不因翻译溢出遮挡。

## 10. 构建与质量

- 安装依赖：`pnpm install`（CI 可用 `--frozen-lockfile`）。
- 开发：`pnpm dev`；生产构建：`pnpm build:prod`；预览：`pnpm preview`。
- 提交前执行 `pnpm build:prod`；如类型检查可用，执行 `pnpm exec vue-tsc --noEmit`；修复新增类型错误。
- 不提交 `node_modules`、`dist`、`.vite`、本地日志、`.env` 实际值；`pnpm-lock.yaml` 必须提交。
- 页面/接口变更同步更新类型、字典、菜单 SQL 和接口文档；AI 长耗时/流式接口单独测试超时、取消和错误提示。
- 测试：关键页面走冒烟/端到端；权限测试覆盖无权限按钮隐藏与直接调接口 403；数据范围/逻辑删除由后端测试覆盖。

## 11. 评审检查清单

- [ ] 新业务在 `views/<业务域>`、`api/<业务域>`、`types/` 下，未改 `views/system`/`api/system`。
- [ ] 菜单目录/菜单/组件路径与 `views` 文件路径一致；`component` 无 `views/`、`.vue`、前导斜杠。
- [ ] 按钮权限字符与后端 `@PreAuthorize`、菜单 SQL 一致；使用 `v-hasPermi` 或 `checkPermi`。
- [ ] 请求走 `request.ts`，未直接调 axios、未拼接 `VITE_APP_BASE_API`；未改全局拦截器核心逻辑。
- [ ] 页面覆盖加载/空态/错误/禁用/提交中；表单校验、防重复提交、错误提示完整。
- [ ] 样式 scoped，颜色/间距/字号使用 token；未覆盖全局样式；暗黑模式可用。
- [ ] 新文案使用 i18n key；默认 zh-CN，en-US 补齐或标记待补；布局能容纳英文。
- [ ] `pnpm build:prod` 通过；无新增类型错误；未提交 `node_modules`/`dist`/密钥。

## 12. 禁止事项

1. 在 `views/system`、`api/system` 里写新业务；新建第二套权限/请求封装。
2. 修改 `request.ts`、`permission.ts`、`store/modules/permission.ts` 核心逻辑而不评审。
3. 页面直接调用 axios、拼接 `VITE_APP_BASE_API`、把密钥放进 `VITE_*`。
4. 只在前端隐藏按钮而后端不校验接口；用管理员账号代替普通用户验收。
5. 硬编码颜色/字号/文案、覆盖全局样式、引入未评审的 UI 框架。
6. 小程序端套用 RuoYi-App 或引入未经评审的第三方框架。
