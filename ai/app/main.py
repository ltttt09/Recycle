from fastapi import FastAPI

from app.api.health import router as health_router

app = FastAPI(title="再生资源回收 AI 服务", version="0.1.0")
app.include_router(health_router)
