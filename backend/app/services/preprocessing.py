"""Validación y preprocesamiento de imágenes satelitales RGB para EuroSAT ONNX."""

from io import BytesIO
from typing import Sequence

import numpy as np
from PIL import Image, UnidentifiedImageError

from app.core.errors import (
    empty_file_error,
    file_too_large_error,
    invalid_image_error,
    unsupported_format_error,
)


def validate_and_preprocess_image(
    raw_bytes: bytes,
    *,
    img_size: int,
    mean: Sequence[float],
    std: Sequence[float],
    max_file_size_bytes: int,
    allowed_formats: tuple[str, ...],
) -> np.ndarray:
    """Valida los bytes de entrada y devuelve un tensor float32 NCHW `(1, 3, H, W)`."""
    if not raw_bytes:
        raise empty_file_error()

    if len(raw_bytes) > max_file_size_bytes:
        raise file_too_large_error(max_file_size_bytes / (1024 * 1024))

    try:
        with Image.open(BytesIO(raw_bytes)) as img:
            detected_format = (img.format or "").upper()
            if detected_format not in allowed_formats:
                raise unsupported_format_error(detected_format or None)

            img.load()
            width, height = img.size
            if width <= 0 or height <= 0:
                raise invalid_image_error("La imagen tiene dimensiones inválidas.")

            rgb_img = img.convert("RGB")
            if rgb_img.size != (img_size, img_size):
                rgb_img = rgb_img.resize((img_size, img_size), Image.Resampling.BILINEAR)

            arr = np.asarray(rgb_img, dtype=np.float32) / 255.0
    except UnidentifiedImageError as exc:
        raise invalid_image_error(
            "El archivo no corresponde a una imagen válida o está corrupto."
        ) from exc
    except OSError as exc:
        raise invalid_image_error("No se pudo decodificar la imagen enviada.") from exc

    # Convertir HWC -> CHW y normalizar canal por canal con los estadísticos de entrenamiento
    chw = np.transpose(arr, (2, 0, 1))
    mean_arr = np.asarray(mean, dtype=np.float32).reshape(3, 1, 1)
    std_arr = np.asarray(std, dtype=np.float32).reshape(3, 1, 1)
    normalized = (chw - mean_arr) / std_arr

    return np.expand_dims(normalized, axis=0).astype(np.float32, copy=False)
