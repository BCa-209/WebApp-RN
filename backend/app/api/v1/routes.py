"""Rutas de la API REST v1 para clasificación de cobertura terrestre TerraPuno."""

from typing import List

from fastapi import APIRouter, Depends, File, Request, UploadFile, status

from app.core.config import Settings, get_settings
from app.core.errors import ApiError, model_unavailable_error
from app.schemas.prediction import (
    BatchPredictionItem,
    BatchPredictionResponse,
    ErrorDetail,
    ErrorResponse,
    HealthResponse,
    ModelInfoResponse,
    PredictionResponse,
)
from app.services.inference import OnnxInferenceService


router = APIRouter(tags=["TerraPuno Inference"])


def get_inference_service(request: Request) -> OnnxInferenceService:
    """Obtiene el servicio singleton de inferencia desde el estado de la aplicación."""
    service: OnnxInferenceService | None = getattr(request.app.state, "inference_service", None)
    if service is None:
        raise model_unavailable_error()
    return service


@router.get(
    "/health",
    response_model=HealthResponse,
    summary="Estado del servicio y del modelo",
)
async def health_check(
    service: OnnxInferenceService = Depends(get_inference_service),
) -> HealthResponse:
    return HealthResponse(
        status="ok" if service.is_loaded else "degraded",
        model_loaded=service.is_loaded,
    )


@router.get(
    "/model/info",
    response_model=ModelInfoResponse,
    responses={503: {"model": ErrorResponse}},
    summary="Metadatos del modelo ONNX",
)
async def model_info(
    service: OnnxInferenceService = Depends(get_inference_service),
) -> ModelInfoResponse:
    if not service.is_loaded:
        raise model_unavailable_error()
    return service.get_model_info()


@router.post(
    "/predict",
    response_model=PredictionResponse,
    responses={
        400: {"model": ErrorResponse},
        413: {"model": ErrorResponse},
        415: {"model": ErrorResponse},
        422: {"model": ErrorResponse},
        500: {"model": ErrorResponse},
        503: {"model": ErrorResponse},
    },
    summary="Clasificar una imagen satelital RGB",
)
async def predict_image(
    file: UploadFile = File(..., description="Imagen satelital RGB (PNG, JPEG, WEBP, BMP o TIFF)"),
    service: OnnxInferenceService = Depends(get_inference_service),
) -> PredictionResponse:
    if not service.is_loaded:
        raise model_unavailable_error()

    raw_bytes = await file.read()
    return service.predict(raw_bytes)


@router.post(
    "/predict/batch",
    response_model=BatchPredictionResponse,
    responses={
        400: {"model": ErrorResponse},
        503: {"model": ErrorResponse},
    },
    summary="Clasificar un lote de imágenes satelitales RGB",
)
async def predict_batch(
    files: List[UploadFile] = File(..., description="Lista de imágenes satelitales RGB"),
    settings: Settings = Depends(get_settings),
    service: OnnxInferenceService = Depends(get_inference_service),
) -> BatchPredictionResponse:
    if not service.is_loaded:
        raise model_unavailable_error()

    if not files:
        raise ApiError(
            status_code=status.HTTP_400_BAD_REQUEST,
            code="EMPTY_BATCH",
            message="Debe enviar al menos una imagen en el campo 'files'.",
        )

    if len(files) > settings.max_batch_files:
        raise ApiError(
            status_code=status.HTTP_400_BAD_REQUEST,
            code="BATCH_LIMIT_EXCEEDED",
            message=f"Se permite un máximo de {settings.max_batch_files} imágenes por lote.",
        )

    items: List[BatchPredictionItem] = []
    succeeded = 0
    failed = 0

    for upload in files:
        filename = upload.filename or "sin_nombre"
        try:
            raw_bytes = await upload.read()
            result = service.predict(raw_bytes)
            items.append(BatchPredictionItem(filename=filename, result=result))
            succeeded += 1
        except ApiError as exc:
            detail = exc.detail if isinstance(exc.detail, dict) else {
                "code": "INVALID_IMAGE",
                "message": str(exc.detail),
            }
            items.append(
                BatchPredictionItem(
                    filename=filename,
                    error=ErrorDetail(
                        code=str(detail.get("code", "ERROR")),
                        message=str(detail.get("message", "Error al procesar el archivo.")),
                    ),
                )
            )
            failed += 1

    return BatchPredictionResponse(
        total=len(files),
        succeeded=succeeded,
        failed=failed,
        results=items,
    )
