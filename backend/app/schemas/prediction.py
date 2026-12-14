"""Esquemas Pydantic para el contrato REST de TerraPuno."""

from typing import Dict, List, Optional
from pydantic import BaseModel, Field


class ErrorDetail(BaseModel):
    code: str
    message: str


class ErrorResponse(BaseModel):
    detail: ErrorDetail


class HealthResponse(BaseModel):
    status: str = Field(..., examples=["ok"])
    model_loaded: bool


class ValidationMetrics(BaseModel):
    val_accuracy: Optional[float] = Field(default=None, description="Exactitud en validación")
    val_f1_macro: Optional[float] = Field(default=None, description="F1 macro en validación")
    note: str = Field(
        default="Métricas obtenidas sobre el conjunto de validación (no prueba final).",
    )


class ModelInfoResponse(BaseModel):
    model_name: str
    architecture: str
    input_size: List[int]
    input_channels: int
    input_tensor_name: str
    output_tensor_name: str
    classes: List[str]
    classes_es: List[str]
    validation_metrics: ValidationMetrics


class PredictionResponse(BaseModel):
    predicted_class: str
    predicted_class_es: str
    class_index: int
    confidence: float
    probabilities: Dict[str, float]
    inference_time_ms: float
    model_version: str


class BatchPredictionItem(BaseModel):
    filename: str
    result: Optional[PredictionResponse] = None
    error: Optional[ErrorDetail] = None


class BatchPredictionResponse(BaseModel):
    total: int
    succeeded: int
    failed: int
    results: List[BatchPredictionItem]
