"""Pruebas de integración de la API REST TerraPuno."""

from io import BytesIO
from pathlib import Path

from fastapi.testclient import TestClient
from PIL import Image
import pytest

from app.main import create_app


@pytest.fixture(scope="module")
def client():
    app = create_app()
    with TestClient(app) as test_client:
        yield test_client


def _make_png_bytes(color=(30, 90, 140), size=(64, 64)) -> bytes:
    buf = BytesIO()
    Image.new("RGB", size, color=color).save(buf, format="PNG")
    return buf.getvalue()


def test_health_endpoint(client: TestClient) -> None:
    res = client.get("/api/v1/health")
    assert res.status_code == 200
    body = res.json()
    assert body["status"] == "ok"
    assert body["model_loaded"] is True


def test_model_info_endpoint(client: TestClient) -> None:
    res = client.get("/api/v1/model/info")
    assert res.status_code == 200
    body = res.json()
    assert body["model_name"] == "E6_residual_ls_l1"
    assert body["input_size"] == [64, 64]
    assert body["input_channels"] == 3
    assert len(body["classes"]) == 10
    assert len(body["classes_es"]) == 10
    assert body["validation_metrics"]["val_accuracy"] is not None
    assert body["validation_metrics"]["val_f1_macro"] is not None


def test_predict_valid_png(client: TestClient) -> None:
    img_bytes = _make_png_bytes(color=(25, 110, 45), size=(128, 128))
    res = client.post(
        "/api/v1/predict",
        files={"file": ("muestra.png", img_bytes, "image/png")},
    )
    assert res.status_code == 200
    body = res.json()
    probs = body["probabilities"]
    assert len(probs) == 10
    assert abs(sum(probs.values()) - 1.0) < 1e-4
    top_class = max(probs, key=probs.get)
    assert body["predicted_class"] == top_class
    assert body["confidence"] == pytest.approx(probs[top_class], abs=1e-6)
    assert body["model_version"] == "E6_residual_ls_l1"
    assert body["inference_time_ms"] >= 0.0


def test_predict_real_puno_image_if_available(client: TestClient) -> None:
    puno_sample = Path(
        r"g:\Mi unidad\Proyecto_Final_RN\dataset\imagenes_puno\SeaLake_lago_titicaca_1.png"
    )
    if not puno_sample.exists():
        pytest.skip("Imagen de muestra de Puno no disponible en esta máquina.")

    res = client.post(
        "/api/v1/predict",
        files={"file": (puno_sample.name, puno_sample.read_bytes(), "image/png")},
    )
    assert res.status_code == 200
    body = res.json()
    assert len(body["probabilities"]) == 10
    assert 0.0 <= body["confidence"] <= 1.0


def test_predict_empty_file_returns_400(client: TestClient) -> None:
    res = client.post(
        "/api/v1/predict",
        files={"file": ("vacio.png", b"", "image/png")},
    )
    assert res.status_code == 400
    assert res.json()["detail"]["code"] == "EMPTY_FILE"


def test_predict_invalid_bytes_returns_422(client: TestClient) -> None:
    res = client.post(
        "/api/v1/predict",
        files={"file": ("falso.png", b"not-an-image-at-all", "image/png")},
    )
    assert res.status_code == 422
    assert res.json()["detail"]["code"] == "INVALID_IMAGE"


def test_predict_batch_mixed(client: TestClient) -> None:
    valid_1 = _make_png_bytes((20, 100, 30))
    valid_2 = _make_png_bytes((15, 50, 140))
    res = client.post(
        "/api/v1/predict/batch",
        files=[
            ("files", ("a.png", valid_1, "image/png")),
            ("files", ("b.png", valid_2, "image/png")),
            ("files", ("bad.png", b"corrupt", "image/png")),
        ],
    )
    assert res.status_code == 200
    body = res.json()
    assert body["total"] == 3
    assert body["succeeded"] == 2
    assert body["failed"] == 1
    assert body["results"][0]["result"] is not None
    assert body["results"][2]["error"]["code"] == "INVALID_IMAGE"
