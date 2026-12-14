"""Configuración centralizada del backend de inferencia TerraPuno."""

from functools import lru_cache
import json
import os
from pathlib import Path
from typing import List

from pydantic import BaseModel, Field


BACKEND_ROOT = Path(__file__).resolve().parents[2]
MODELS_DIR = BACKEND_ROOT / "models"


def _parse_cors_origins() -> List[str]:
    raw = os.getenv("TERRAPUNO_CORS_ORIGINS")
    if raw:
        return [item.strip() for item in raw.split(",") if item.strip()]
    return [
        "http://localhost:3000",
        "http://127.0.0.1:3000",
        "http://localhost:5173",
        "http://127.0.0.1:5173",
        "http://localhost:5500",
        "http://127.0.0.1:5500",
        "http://localhost:8080",
        "http://127.0.0.1:8080",
        "http://localhost:8000",
        "http://127.0.0.1:8000",
    ]


class Settings(BaseModel):
    """Parámetros de configuración del servicio cargados desde entorno o valores por defecto."""

    app_name: str = os.getenv("TERRAPUNO_APP_NAME", "TerraPuno API")
    app_version: str = os.getenv("TERRAPUNO_APP_VERSION", "1.0.0")
    api_v1_prefix: str = "/api/v1"

    model_path: Path = Path(os.getenv("TERRAPUNO_MODEL_PATH", str(MODELS_DIR / "modelo_eurosat.onnx")))
    classes_path: Path = Path(os.getenv("TERRAPUNO_CLASSES_PATH", str(MODELS_DIR / "clases.json")))
    normalization_path: Path = Path(os.getenv("TERRAPUNO_NORMALIZATION_PATH", str(MODELS_DIR / "normalizacion.json")))
    model_meta_path: Path = Path(os.getenv("TERRAPUNO_MODEL_META_PATH", str(MODELS_DIR / "mejor_modelo.json")))

    max_file_size_bytes: int = Field(
        default_factory=lambda: int(os.getenv("TERRAPUNO_MAX_FILE_SIZE_BYTES", str(10 * 1024 * 1024))),
        ge=1024,
    )
    max_batch_files: int = Field(
        default_factory=lambda: int(os.getenv("TERRAPUNO_MAX_BATCH_FILES", "10")),
        ge=1,
        le=50,
    )
    allowed_image_formats: tuple[str, ...] = ("PNG", "JPEG", "WEBP", "BMP", "TIFF")

    cors_origins: List[str] = Field(default_factory=_parse_cors_origins)


@lru_cache
def get_settings() -> Settings:
    """Devuelve una instancia cacheada de configuración."""
    return Settings()


def load_json_file(path: Path) -> dict:
    """Carga un archivo JSON UTF-8 desde disco."""
    with path.open("r", encoding="utf-8") as fh:
        return json.load(fh)
