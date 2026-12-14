# Arquitectura del Sistema — TerraPuno

## 1. Visión general

TerraPuno implementa una arquitectura cliente-servidor donde la inferencia del modelo CNN (`E6_residual_ls_l1`, exportado a ONNX `opset 17`) se centraliza en el backend Python/FastAPI para ser consumida de forma uniforme por el frontend web y la futura aplicación móvil Kotlin.

```text
WebApp-RN/
├── backend/
│   ├── app/
│   │   ├── api/v1/routes.py          # Endpoints REST /api/v1/*
│   │   ├── core/config.py            # Configuración por entorno y rutas de artefactos
│   │   ├── core/errors.py            # Respuestas HTTP controladas {detail: {code, message}}
│   │   ├── schemas/prediction.py     # Modelos Pydantic de entrada/salida
│   │   ├── services/preprocessing.py # Validación de imagen, RGB, 64x64, NCHW y normalización
│   │   ├── services/inference.py     # Sesión singleton ONNX Runtime y softmax
│   │   └── main.py                   # Instancia FastAPI, CORS y lifespan
│   ├── models/
│   │   ├── modelo_eurosat.onnx       # Grafo ONNX (entrada: imagen [N,3,64,64], salida: logits [N,10])
│   │   ├── clases.json               # 10 clases EuroSAT en inglés y español
│   │   ├── normalizacion.json        # Media y desviación estándar de entrenamiento
│   │   └── mejor_modelo.json         # Metadatos y métricas de validación (E6_residual_ls_l1)
│   ├── tests/test_api.py             # Pruebas automatizadas con TestClient
│   └── requirements.txt
├── frontend/
│   ├── index.html                    # Interfaz web responsiva TerraPuno
│   ├── css/styles.css                # Estilos adaptables escritorio/tableta/móvil
│   └── js/
│       ├── config.js                 # URL base configurable por entorno
│       ├── classes.js                # Catálogo oficial de clases (API -> Español)
│       ├── api.js                    # Cliente HTTP (fetch + FormData)
│       ├── ui.js                     # Renderizado de resultados, probabilidades y modal
│       └── app.js                    # Controlador de eventos, validación cliente y estado
└── docs/
    ├── arquitectura.md
    ├── api.md
    └── requerimientos/
```

## 2. Flujo de inferencia

1. El usuario selecciona o arrastra una imagen RGB en `frontend/`.
2. El frontend valida tamaño y tipo MIME básico y envía `POST /api/v1/predict` (`multipart/form-data`, campo `file`).
3. El backend valida contenido no vacío, tamaño máximo (`10 MB` por defecto), formato real decodificado con Pillow (`PNG`, `JPEG`, `WEBP`, `BMP`, `TIFF`) y dimensiones válidas.
4. `preprocessing.py` convierte a `RGB`, redimensiona a `64 × 64` con interpolación bilineal, escala a `[0, 1]` en `float32`, reorganiza a `NCHW` `(1, 3, 64, 64)` y normaliza con:
   - Media: `[0.34390128, 0.37995365, 0.40755072]`
   - Desviación estándar: `[0.20242462, 0.13668294, 0.11540834]`
5. `inference.py` ejecuta la sesión singleton de `onnxruntime.InferenceSession`, aplica `softmax` sobre los `10` logits y devuelve la clase predicha, confianza, mapa completo de probabilidades, tiempo de inferencia y versión del modelo.
