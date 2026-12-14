# Contrato de la API REST — TerraPuno (`/api/v1`)

Base URL local por defecto: `http://127.0.0.1:8000/api/v1`  
Documentación interactiva OpenAPI/Swagger: `http://127.0.0.1:8000/docs`

## Endpoints

### `GET /api/v1/health`
Comprueba disponibilidad del servicio y carga del modelo ONNX.

```json
{
  "status": "ok",
  "model_loaded": true
}
```

### `GET /api/v1/model/info`
Devuelve metadatos del modelo, tensores ONNX, clases y métricas de validación.

```json
{
  "model_name": "E6_residual_ls_l1",
  "architecture": "CNNResidual + GAP (E5 + regularización L1 (1e-5))",
  "input_size": [64, 64],
  "input_channels": 3,
  "input_tensor_name": "imagen",
  "output_tensor_name": "logits",
  "classes": [
    "AnnualCrop", "Forest", "HerbaceousVegetation", "Highway", "Industrial",
    "Pasture", "PermanentCrop", "Residential", "River", "SeaLake"
  ],
  "classes_es": [
    "Cultivo anual", "Bosque", "Vegetación herbácea", "Autopista", "Zona industrial",
    "Pastizal", "Cultivo permanente", "Zona residencial", "Río", "Mar o lago"
  ],
  "validation_metrics": {
    "val_accuracy": 0.9753086566925049,
    "val_f1_macro": 0.9745915563695844,
    "note": "Métricas obtenidas sobre el conjunto de validación (no prueba final)."
  }
}
```

### `POST /api/v1/predict`
Recibe `multipart/form-data` con el campo `file` (imagen RGB).

Respuesta `200 OK`:
```json
{
  "predicted_class": "SeaLake",
  "predicted_class_es": "Mar o lago",
  "class_index": 9,
  "confidence": 0.94,
  "probabilities": {
    "AnnualCrop": 0.002,
    "Forest": 0.005,
    "HerbaceousVegetation": 0.004,
    "Highway": 0.003,
    "Industrial": 0.002,
    "Pasture": 0.004,
    "PermanentCrop": 0.002,
    "Residential": 0.003,
    "River": 0.035,
    "SeaLake": 0.94
  },
  "inference_time_ms": 4.82,
  "model_version": "E6_residual_ls_l1"
}
```

### `POST /api/v1/predict/batch`
Recibe `multipart/form-data` con el campo `files` (múltiples imágenes, máximo 10 por defecto) y devuelve resultados independientes por archivo.

## Errores estándar

Todos los errores controlados (`400`, `413`, `415`, `422`, `500`, `503`) devuelven:

```json
{
  "detail": {
    "code": "INVALID_IMAGE",
    "message": "Descripción del error."
  }
}
```
