"""Punto de entrada de la aplicación FastAPI para TerraPuno."""

from contextlib import asynccontextmanager
import logging

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.api.v1.routes import router as api_v1_router
from app.core.config import get_settings
from app.services.inference import OnnxInferenceService


logger = logging.getLogger("terrapuno.api")


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Carga el modelo ONNX una sola vez al iniciar la API."""
    settings = get_settings()
    service = OnnxInferenceService(settings)
    try:
        service.load()
        logger.info("Modelo ONNX cargado correctamente desde %s", settings.model_path)
    except Exception:
        logger.exception("No se pudo cargar el modelo ONNX al iniciar la API")
    app.state.inference_service = service
    yield


def create_app() -> FastAPI:
    """Construye y configura la instancia principal de FastAPI."""
    settings = get_settings()

    app = FastAPI(
        title=settings.app_name,
        version=settings.app_version,
        description=(
            "API REST para clasificación de cobertura terrestre en imágenes "
            "satelitales Sentinel-2 RGB mediante modelo CNN exportado a ONNX."
        ),
        openapi_url=f"{settings.api_v1_prefix}/openapi.json",
        docs_url="/docs",
        redoc_url="/redoc",
        lifespan=lifespan,
    )

    app.add_middleware(
        CORSMiddleware,
        allow_origins=settings.cors_origins,
        allow_origin_regex=r"https://.*\.vercel\.app",
        allow_credentials=False,
        allow_methods=["GET", "POST", "OPTIONS"],
        allow_headers=["*"],
    )

    app.include_router(api_v1_router, prefix=settings.api_v1_prefix)
    return app


app = create_app()
