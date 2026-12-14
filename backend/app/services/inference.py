"""Servicio singleton de inferencia ONNX Runtime para TerraPuno."""

import time
from typing import Dict, List

import numpy as np
import onnxruntime as ort

from app.core.config import Settings, load_json_file
from app.core.errors import inference_error, model_unavailable_error
from app.schemas.prediction import (
    ModelInfoResponse,
    PredictionResponse,
    ValidationMetrics,
)
from app.services.preprocessing import validate_and_preprocess_image


def _softmax(logits: np.ndarray) -> np.ndarray:
    """Calcula softmax numéricamente estable sobre un vector 1D de logits."""
    shifted = logits - np.max(logits)
    exps = np.exp(shifted)
    return exps / np.sum(exps)


class OnnxInferenceService:
    """Encapsula la sesión ONNX Runtime, metadatos y ejecución de inferencia."""

    def __init__(self, settings: Settings) -> None:
        self._settings = settings
        self._session: ort.InferenceSession | None = None
        self._input_name: str = "imagen"
        self._output_name: str = "logits"

        self._classes: List[str] = []
        self._classes_es: List[str] = []
        self._mean: List[float] = []
        self._std: List[float] = []
        self._img_size: int = 64
        self._model_name: str = "E6_residual_ls_l1"
        self._architecture: str = "CNNResidual + Global Average Pooling"
        self._val_acc: float | None = None
        self._val_f1: float | None = None

    @property
    def is_loaded(self) -> bool:
        return self._session is not None

    def load(self) -> None:
        """Carga metadatos JSON y el grafo ONNX en memoria una sola vez."""
        classes_data = load_json_file(self._settings.classes_path)
        norm_data = load_json_file(self._settings.normalization_path)
        meta_data = load_json_file(self._settings.model_meta_path)

        self._classes = list(classes_data["clases"])
        self._classes_es = list(classes_data["clases_es"])
        self._mean = [float(v) for v in norm_data["media"]]
        self._std = [float(v) for v in norm_data["desv"]]
        self._img_size = int(norm_data.get("img", 64))

        self._model_name = str(meta_data.get("id", "E6_residual_ls_l1"))
        cfg = meta_data.get("config", {})
        if isinstance(cfg, dict) and cfg.get("descripcion"):
            self._architecture = f"CNNResidual + GAP ({cfg['descripcion']})"
        self._val_acc = meta_data.get("val_acc")
        self._val_f1 = meta_data.get("val_f1")

        if not self._settings.model_path.exists():
            raise FileNotFoundError(
                f"No se encontró el modelo ONNX en {self._settings.model_path}"
            )

        session = ort.InferenceSession(
            str(self._settings.model_path),
            providers=["CPUExecutionProvider"],
        )
        self._input_name = session.get_inputs()[0].name
        self._output_name = session.get_outputs()[0].name
        self._session = session

    def get_model_info(self) -> ModelInfoResponse:
        """Devuelve los metadatos públicos del modelo cargado."""
        return ModelInfoResponse(
            model_name=self._model_name,
            architecture=self._architecture,
            input_size=[self._img_size, self._img_size],
            input_channels=3,
            input_tensor_name=self._input_name,
            output_tensor_name=self._output_name,
            classes=self._classes,
            classes_es=self._classes_es,
            validation_metrics=ValidationMetrics(
                val_accuracy=self._val_acc,
                val_f1_macro=self._val_f1,
            ),
        )

    def predict(self, raw_bytes: bytes) -> PredictionResponse:
        """Preprocesa la imagen, ejecuta inferencia ONNX y devuelve probabilidades."""
        if self._session is None:
            raise model_unavailable_error()

        tensor = validate_and_preprocess_image(
            raw_bytes,
            img_size=self._img_size,
            mean=self._mean,
            std=self._std,
            max_file_size_bytes=self._settings.max_file_size_bytes,
            allowed_formats=self._settings.allowed_image_formats,
        )

        try:
            start = time.perf_counter()
            outputs = self._session.run(
                [self._output_name],
                {self._input_name: tensor},
            )
            elapsed_ms = (time.perf_counter() - start) * 1000.0
        except Exception as exc:
            raise inference_error(f"Fallo al ejecutar ONNX Runtime: {exc}") from exc

        logits = np.asarray(outputs[0], dtype=np.float32)[0]
        probs = _softmax(logits)
        class_idx = int(np.argmax(probs))

        prob_map: Dict[str, float] = {
            label: round(float(probs[i]), 6)
            for i, label in enumerate(self._classes)
        }

        return PredictionResponse(
            predicted_class=self._classes[class_idx],
            predicted_class_es=self._classes_es[class_idx],
            class_index=class_idx,
            confidence=round(float(probs[class_idx]), 6),
            probabilities=prob_map,
            inference_time_ms=round(elapsed_ms, 2),
            model_version=self._model_name,
        )
