# 实训项目工作区

项目：再生资源回收智能识别与行情计价

## 基线文档

- `docs/9.基于若依框架二次开发的学习与说明.docx`
- 学习笔记：`docs/若依二次开发学习笔记.md`
- 开发前准备与验收记录：`docs/development-setup.md`
- 答辩题参考答案：`docs/若依框架学习答辩随机提问题目-参考答案.md`

后续所有开发以该文档为基线：后端使用 RuoYi-Vue（Spring Boot 4.x + JDK 17+），管理端前端使用 RuoYi-Vue3（Vue3 + Element Plus + Vite + TypeScript），App/小程序端从零开始，不套用现有框架。

## 工作区约定

- 所有产出的代码文件统一存放在 `D:\实训项目` 下。
- 根据研发阶段主动创建目录并整理，不把代码散落在桌面或其他路径。
- 目录规划：
  - `docs/`：基线文档、学习笔记、架构/接口/部署文档
  - `backend/`：RuoYi-Vue 后端及新增业务模块 `ruoyi-business`
  - `frontend/`：RuoYi-Vue3 管理端前端
  - `miniprogram/`：微信小程序端（原生框架）
  - `ai/`：Python + FastAPI AI 能力层
  - `scripts/`：构建、部署、数据初始化脚本
  - `tests/`：接口测试、端到端测试与验收材料

## 当前状态

- 开发前准备已完成，详见 `docs/development-setup.md`。
- 后端 RuoYi-Vue 3.9.3 已接入 `ruoyi-business` 模块与 MyBatis-Plus 3.5.19，逻辑删除与若依原有登录、菜单、分页验证通过。
- 管理端 RuoYi-Vue3 3.9.3 已安装依赖、创建 `recycle` 业务域目录，`pnpm build:prod`、开发服务器、登录与用户管理页面验证通过。
- MySQL `ry-vue` 数据库已按 UTF-8 初始化，Redis 已启动，后端（8080）、前端（80）、AI 服务（8000）可联调。
- 小程序端原生骨架与 AI 服务 FastAPI 骨架已初始化，`tests/smoke/health-check.ps1` 冒烟检查通过。
