# 全端主题与多语言设计规范

> 适用对象：管理端 `frontend/`、小程序端 `miniprogram/`、AI 服务返回给前端的提示，以及后端业务消息。  
> 目标：全组使用同一套颜色、字体、间距、圆角、状态和语言切换规则，避免各页面各写一套样式和文案。  
> 维护人：C（前端/小程序）；评审人：A 或非作者成员。

## 1. 设计原则

1. **一套 token 管全端**：颜色、字体、间距、圆角、阴影、状态色统一从 token 取值；页面不写游离色值和魔法数字。
2. **默认亮色，支持暗黑**：管理端默认亮色，保留现有暗黑模式；小程序端先保证亮色可用，暗黑模式按微信系统或应用设置扩展。
3. **语义优先**：颜色按“主色/成功/警告/危险/信息/正文/次要/边框/背景”命名，不按“蓝色/红色”命名。
4. **状态不只用颜色**：成功、警告、错误、禁用同时使用图标、文字或样式，保证色弱用户可识别。
5. **多语言可增量**：默认 `zh-CN`，`en-US` 随业务页面补齐；缺失 key 回退 `zh-CN`，不出现空白或 key 原文。
6. **用户数据不翻译**：业务数据、用户输入、站点名称、品类自定义名称不翻译；菜单、按钮、表头、校验、错误码、字典标签走 i18n。

## 2. 主题 Token

### 2.1 颜色

以下为项目基线 token，管理端通过 CSS 变量/Element Plus 变量使用，小程序端在 `styles/theme.wxss` 定义同名变量：

| Token | 亮色值 | 用途 |
|---|---|---|
| `--color-primary` | `#409EFF` | 主色、主按钮、链接、选中态 |
| `--color-success` | `#67C23A` | 成功、通过、正常 |
| `--color-warning` | `#E6A23C` | 警告、待处理、需复核 |
| `--color-danger` | `#F56C6C` | 错误、驳回、危险操作 |
| `--color-info` | `#909399` | 次要信息、禁用、中性状态 |
| `--color-brand-green` | `#30B08F` | 回收/环保业务强调色、识别通过标记 |
| `--color-cyan` | `#4AB7BD` | 图表辅助色、信息类标签 |
| `--color-yellow` | `#FEC171` | 图表辅助色、提示类标签 |
| `--color-pink` | `#E65D6E` | 图表辅助色、异常类标签 |
| `--text-primary` | `#303133` | 标题、主要正文 |
| `--text-regular` | `#606266` | 常规正文 |
| `--text-secondary` | `#909399` | 辅助说明、占位提示 |
| `--border-color` | `#DCDFE6` | 常规边框、分割线 |
| `--border-color-light` | `#E4E7ED` | 浅边框、表格线 |
| `--bg-page` | `#F5F7FA` | 页面背景 |
| `--bg-card` | `#FFFFFF` | 卡片、弹窗、表格背景 |
| `--sidebar-bg` | `#1A1F2E` | 管理端暗色侧边栏背景 |
| `--sidebar-sub-bg` | `#141824` | 暗色侧边栏子菜单背景 |
| `--sidebar-hover` | `#263445` | 暗色侧边栏悬停 |
| `--sidebar-text` | `#BFCBD9` | 暗色侧边栏文字 |
| `--sidebar-active-text` | `#409EFF` | 暗色侧边栏选中文字 |
| `--sidebar-light-bg` | `#FFFFFF` | 亮色侧边栏背景 |
| `--sidebar-light-hover` | `#F0F1F5` | 亮色侧边栏悬停 |
| `--sidebar-light-text` | `#303133` | 亮色侧边栏文字 |

- 主色由 `settingsStore.theme` 控制，默认 `#409EFF`；管理端已有 `handleThemeStyle` 会同步生成 Element Plus 主色浅色/深色梯度，新页面使用 `var(--el-color-primary)` 或 `var(--color-primary)`，不要直接写 `#409EFF`。
- 图表配色按固定顺序取：主色、品牌绿、青色、黄色、粉色、信息色；同一图表中同一数据系列颜色固定，不随筛选变化。
- 状态色只表达语义，不用于装饰；危险操作按钮使用 danger，确认弹窗明确写出影响。

### 2.2 暗黑模式

管理端暗黑模式使用 Element Plus 暗黑变量和 `html.dark`，现有 `variables.module.scss` 已定义：

| Token | 暗色值 | 用途 |
|---|---|---|
| `--el-bg-color` | `#141414` | 页面/容器背景 |
| `--el-bg-color-overlay` | `#1D1E1F` | 弹窗、浮层、卡片 |
| `--el-text-color-primary` | `#FFFFFF` | 主文字 |
| `--el-text-color-regular` | `#D0D0D0` | 常规文字 |
| `--el-border-color` | `#434343` | 边框 |
| `--sidebar-bg` | `#141414` | 暗黑侧边栏 |
| `--menu-hover` | `#2D2D2D` | 暗黑菜单悬停 |

- 新页面不得写死亮色背景/文字颜色；必须使用变量，确保切换暗黑模式后对比度达标。
- 暗黑模式下主色会柔化（`softenPrimaryForDark`），不要自行再写一套暗黑主色。
- 小程序端如启用暗黑模式，按微信 `wx.onThemeChange` 或应用设置切换，颜色变量与上表保持语义一致；不启用时默认亮色并在规范中注明。

### 2.3 字体与字号

| Token | 值 | 用途 |
|---|---|---|
| `--font-family` | `-apple-system, BlinkMacSystemFont, "Segoe UI", "PingFang SC", "Microsoft YaHei", sans-serif` | 正文/界面 |
| `--font-family-mono` | `Consolas, "SFMono-Regular", Menlo, monospace` | 编号、代码、金额/重量等需要对齐的数值 |
| `--font-size-xs` | `12px` | 辅助说明、标签、表格次要信息 |
| `--font-size-sm` | `14px` | 正文、表单、表格默认 |
| `--font-size-md` | `16px` | 小标题、卡片标题 |
| `--font-size-lg` | `20px` | 页面标题、弹窗标题 |
| `--font-size-xl` | `24px` | 数据大屏/统计数字（按需） |
| `--line-height-base` | `1.5` | 正文行高 |

- 管理端基础字号 14px；表格、表单、按钮保持一致；不要在同一视图堆叠超过 4 种字号。
- 金额、重量、置信度等数值使用等宽字体或 `font-variant-numeric: tabular-nums`，右对齐；单位与数值之间保留空格。
- 标题字重 600，正文 400；避免全大写英文和过度字距。

### 2.4 间距、圆角、阴影

| Token | 值 | 用途 |
|---|---|---|
| `--space-1` | `4px` | 图标与文字、紧凑间距 |
| `--space-2` | `8px` | 表单控件内部、标签间距 |
| `--space-3` | `12px` | 表单项、卡片内边距 |
| `--space-4` | `16px` | 页面区块间距 |
| `--space-6` | `24px` | 大区块、页面边距 |
| `--space-8` | `32px` | 空态、登录页留白 |
| `--radius-sm` | `4px` | 按钮、输入框、标签 |
| `--radius-md` | `8px` | 卡片、弹窗 |
| `--radius-lg` | `12px` | 大面板、图片容器 |
| `--shadow-card` | `0 2px 8px rgba(0, 0, 0, 0.06)` | 卡片轻阴影 |
| `--shadow-popup` | `0 6px 20px rgba(0, 0, 0, 0.12)` | 弹窗/浮层 |

- 页面边距统一 16px 或 24px；卡片内边距 16px；表格工具栏与表格间距 8px/12px。
- 不使用重阴影、渐变装饰、无意义色块；层级优先用留白、对齐和轻边框表达。

## 3. 组件与状态规范

- 按钮：主操作使用 primary，次要操作使用 default，危险操作使用 danger；同一区域主按钮不超过 1 个。
- 表格：表头使用 `--text-regular`/浅背景；状态列使用 `DictTag` 或统一标签；操作列按钮数量多时收进“更多”下拉；空态给出明确说明和主操作。
- 表单：标签对齐、必填星号、校验错误在字段下方；提交按钮 loading/disabled 防重复提交；取消前如有修改需确认。
- 弹窗：标题写清对象和动作；危险操作二次确认；长内容滚动，不撑破视口。
- 加载/空态/错误：列表加载用 skeleton 或 loading；无数据用空态组件；接口失败给出重试按钮，不只弹 toast。
- 图片/视频：上传前预览和大小校验；识别结果图片可放大；加载失败显示占位，不留破图。
- 响应式：管理端优先适配 1280px 以上，兼顾 1024px；表格横向滚动；操作列固定；小程序适配不同屏宽和安全区。
- 可访问性：正文与背景对比度达标；按钮/图标有可读文本或 `aria-label`；键盘可聚焦；状态不只靠颜色。

## 4. 管理端主题接入

- 现有实现：`src/assets/styles/variables.module.scss` 定义亮色/暗色变量；`src/settings.ts` 定义侧边栏主题、导航模式、标签页等；`src/store/modules/settings.ts` 持久化 `layout-setting`；`src/utils/theme.ts` 处理主色梯度。
- 新页面使用 `var(--el-color-primary)`、`var(--el-text-color-primary)`、`var(--el-border-color)` 等 Element Plus 变量，或本规范新增的语义变量；不得在页面写死颜色。
- 全局样式只做最小追加；页面样式 `scoped`；不覆盖 Element Plus 组件全局样式。
- 主题切换/暗黑模式由 `settingsStore` 管理，不在页面重复实现；新页面完成后在亮色/暗黑两种模式下各检查一次。

## 5. 小程序端主题接入

- 规划目录：`miniprogram/styles/theme.wxss` 定义与第 2 节同名的 CSS 变量，`miniprogram/app.wxss` 引入；页面样式使用 `var(--color-primary)` 等变量。
- 小程序基础库支持 CSS 变量；如低版本兼容需要，提供回退色值，但不得在页面散落硬编码。
- 导航栏/背景色通过 `app.json` 或页面 `json` 配置，与 token 保持一致；暗黑模式如启用，使用微信主题能力并测试。
- 组件状态、表单、空态、错误提示与第 3 节一致；小程序页面不使用管理端 Element Plus 组件。

## 6. 多语言（i18n）规范

### 6.1 语言与默认值

| 语言 | 代码 | 状态 | 说明 |
|---|---|---|---|
| 简体中文 | `zh-CN` | 默认、必须完整 | 所有页面、菜单、错误提示、校验消息 |
| 英文 | `en-US` | 增量补齐 | 新业务页面必须提供 key；缺失回退 `zh-CN` |

- 默认语言 `zh-CN`；用户切换后持久化：管理端存 `localStorage`/`cookie`，小程序存 `wx.setStorageSync`。
- 首次访问按用户选择或浏览器/系统语言匹配，匹配不到回退 `zh-CN`；不根据 IP 强制切换。
- 语言切换后不刷新页面即可更新当前页面文案；日期、数字、货币格式使用 `Intl` 或对应工具按 locale 格式化。

### 6.2 Key 命名

统一使用小写点分命名，禁止中文 key 和随机 key：

| 类型 | 格式 | 示例 |
|---|---|---|
| 通用 | `common.<语义>` | `common.confirm`、`common.cancel`、`common.search` |
| 页面 | `<业务域>.<页面>.<元素>` | `recycle.batch.title`、`recycle.batch.add` |
| 校验 | `validation.<规则>` | `validation.required`、`validation.maxLength` |
| 错误码 | `error.<业务码>` | `error.401`、`error.403`、`error.business.batchLocked` |
| 菜单 | `menu.<routeName>` | `menu.recycleBatch` |
| 字典 | `dict.<dictType>.<value>` | `dict.recycle_category.plastic` |
| AI/模型提示 | `ai.<场景>.<元素>` | `ai.recognition.lowConfidence` |

- key 只表达语义，不包含具体文案；同一文案多处使用抽到 `common`，不要复制多份。
- 不在代码里拼接句子片段（如 `t('a') + t('b')`）；使用带占位符的完整句子，例如 `"共 {count} 条"`。
- 用户输入、站点名、品类自定义名称、业务数据不翻译；只有系统固定文案走 i18n。

### 6.3 管理端文件结构（规划）

```text
frontend/src/locales/
├─ index.ts              初始化 vue-i18n、默认语言、回退、持久化
├─ zh-CN/
│  ├─ common.ts
│  ├─ validation.ts
│  ├─ menu.ts
│  ├─ error.ts
│  └─ recycle.ts
└─ en-US/
   ├─ common.ts
   ├─ validation.ts
   ├─ menu.ts
   ├─ error.ts
   └─ recycle.ts
```

- 当前 RuoYi-Vue3 基线未安装 `vue-i18n`；在首个业务页面开发前由 C 提交单独 PR 接入，按上述结构新增文件，不改现有 `request.ts`/`permission.ts` 核心逻辑。
- Element Plus 语言包与当前 locale 同步切换；`main.ts` 中 Element Plus 的 `locale` 从语言状态读取，不能固定 `zh-cn`。
- 菜单标题：后端 `meta.title` 作为默认值；前端优先 `t('menu.<routeName>')`，key 不存在时回退后端标题。菜单 SQL 的标题仍写中文默认值，英文在 locale 文件补齐。
- 字典标签：优先 `t('dict.<dictType>.<value>')`，缺失回退字典表 `label`；不要在前端硬编码字典项。
- 后端错误：接口返回 `code` 和 `msg`；前端优先按 `error.<code>` 显示本地化文案，找不到再显示 `msg`。这样后端文案变化不影响前端多语言。
- 日期/金额/重量：使用 `Intl.DateTimeFormat`/`Intl.NumberFormat` 或统一格式化工具；金额单位、小数位按业务规则，不因语言改变精度。

### 6.4 小程序端文件结构（规划）

```text
miniprogram/
├─ locales/
│  ├─ zh-CN.js
│  └─ en-US.js
├─ utils/i18n.js         语言读取、切换、t(key, params)、回退
└─ pages/...
```

- 页面使用 `t('recycle.batch.title')` 或 WXML 绑定 `{{t('...')}}`；不在 WXML 中硬编码中文。
- 语言存 `wx.setStorageSync('lang', 'zh-CN')`；切换后调用页面 `setData` 或重新渲染；导航栏标题用 `wx.setNavigationBarTitle` 更新。
- 小程序系统权限、相机、上传失败等提示同样走 i18n；错误码与后端保持一致。

### 6.5 后端消息与 AI 提示

- 后端现有 `I18nConfig` 使用 `lang` 参数和 `SessionLocaleResolver`，`spring.messages.basename=i18n/messages`，默认 `zh-CN`；不修改 `ruoyi-framework` 的 i18n 配置。
- 新业务错误优先返回稳定业务码，由前端映射多语言；如果必须后端返回多语言，在 `ruoyi-business` 内提供独立 `MessageSource`（规划 basename `i18n/business`）并解析 `Accept-Language`/`lang`，不改自带模块资源。
- AI 服务返回的提示使用错误码/结构化字段，由前端或后端映射文案；模型生成的自然语言内容不保证多语言，界面固定提示走 i18n。
- 日志不因多语言改变字段名；错误码、请求标识保持英文/数字，便于检索。

## 7. 验收与评审清单

- [ ] 页面颜色、字体、间距、圆角来自 token/CSS 变量，无硬编码色值（图表配置除外，需使用统一配色数组）。
- [ ] 亮色和暗黑模式均检查，文字/背景对比度可读，状态不只靠颜色。
- [ ] 管理端页面使用 Element Plus/若依组件，样式 scoped，未覆盖全局样式。
- [ ] 新文案使用 i18n key；`zh-CN` 完整，`en-US` 补齐或标记待补；无硬编码中文/英文。
- [ ] 语言切换后当前页面、菜单、Element Plus 组件、日期/数字格式同步；缺失 key 回退 `zh-CN`。
- [ ] 菜单/字典/错误码 key 命名符合第 6.2 节；用户数据不翻译。
- [ ] 小程序主题变量、i18n 工具和页面文案一致；真机/不同屏宽检查通过。
- [ ] 未在业务 PR 中顺手改全局 i18n/主题核心逻辑而不评审。

## 8. 实施顺序

1. 先按本规范确定 token 和 key 命名，不急于一次性迁移若依原有页面。
2. 新业务页面开发时同步使用 token 和 i18n key；老页面在改动时顺手迁移，不做全量重写。
3. 首个业务页面开发前完成管理端 `vue-i18n` 接入和小程序 `utils/i18n.js` 骨架，单独 PR 评审。
4. 每轮演示前检查亮色/暗黑和 `zh-CN`/`en-US` 两种语言的主链路。
