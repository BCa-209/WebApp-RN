"""Excepciones y respuestas de error controladas para la API TerraPuno."""

from fastapi import HTTPException, status


class ApiError(HTTPException):
    """Excepción HTTP con cuerpo JSON uniforme `{detail: {code, message}}`."""

    def __init__(self, status_code: int, code: str, message: str) -> None:
        super().__init__(
            status_code=status_code,
            detail={"code": code, "message": message},
        )


def empty_file_error() -> ApiError:
    return ApiError(
        status_code=status.HTTP_400_BAD_REQUEST,
        code="EMPTY_FILE",
        message="El archivo enviado está vacío o no se proporcionó contenido.",
    )


def file_too_large_error(max_mb: float) -> ApiError:
    return ApiError(
        status_code=status.HTTP_413_REQUEST_ENTITY_TOO_LARGE,
        code="FILE_TOO_LARGE",
        message=f"El archivo supera el tamaño máximo permitido de {max_mb:.1f} MB.",
    )


def unsupported_format_error(fmt: str | None) -> ApiError:
    label = fmt or "desconocido"
    return ApiError(
        status_code=status.HTTP_415_UNSUPPORTED_MEDIA_TYPE,
        code="UNSUPPORTED_MEDIA_TYPE",
        message=(
            f"Formato de imagen no admitido ({label}). "
            "Use PNG, JPEG, WEBP, BMP o TIFF."
        ),
    )


def invalid_image_error(reason: str = "No se pudo decodificar la imagen enviada.") -> ApiError:
    return ApiError(
        status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
        code="INVALID_IMAGE",
        message=reason,
    )


def model_unavailable_error() -> ApiError:
    return ApiError(
        status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
        code="MODEL_UNAVAILABLE",
        message="El modelo de inferencia no está disponible en este momento.",
    )


def inference_error(detail: str = "Error interno durante la inferencia.") -> ApiError:
    return ApiError(
        status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
        code="INFERENCE_ERROR",
        message=detail,
    )
