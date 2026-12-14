# TerraPuno — Clasificación de Cobertura Terrestre Sentinel-2

Sistema multiplataforma (**API REST + Web + Android Kotlin**) para clasificar imágenes satelitales RGB en **10 categorías de cobertura terrestre (EuroSAT)** mediante una Red Neuronal Convolucional Residual (`E6_residual_ls_l1`) entrenada desde cero en PyTorch y exportada a **ONNX**.

## Despliegue y Descargas

- **Aplicación Web (Vercel):** https://terrapuno-web.vercel.app
- **API REST (Vercel):** https://terrapuno-api.vercel.app
- **Aplicación Móvil Android (`TerraPuno.apk` v1.0.0):** [Descargar APK](https://github.com/BCa-209/WebApp-RN/releases/download/v1.0.0/TerraPuno.apk) · [Ver Releases](https://github.com/BCa-209/WebApp-RN/releases/tag/v1.0.0)

---

## Estructura del repositorio

```text
WebApp-RN/
├── backend/                  # API REST FastAPI + inferencia ONNX Runtime
│   ├── app/
│   │   ├── api/v1/routes.py  # Endpoints /api/v1/*
│   │   ├── core/             # Configuración y manejo uniforme de errores
│   │   ├── schemas/          # Esquemas Pydantic
│   │   ├── services/         # Preprocesamiento RGB 64×64 NCHW e inferencia ONNX
│   │   └── main.py           # Aplicación FastAPI, CORS y carga singleton
│   ├── models/               # modelo_eurosat.onnx, clases.json, normalizacion.json, mejor_modelo.json
│   └── tests/test_api.py     # Pruebas de integración con TestClient
├── frontend/                 # Cliente Web responsivo (HTML5 + CSS3 + ES Modules)
│   ├── examples/             # 7 muestras reales Sentinel-2 de Puno para pruebas rápidas
│   └── js/                   # config.js, classes.js, examples.js, api.js, ui.js, app.js
├── mobile/                   # Aplicación Android (Kotlin + Jetpack Compose + MVVM)
│   └── app/src/main/         # Retrofit/OkHttp, Coil, Photo Picker, assets/examples/
└── docs/                     # Arquitectura, contrato API, requerimientos y ejemplos
```

---

## Modelo e Inferencia (`E6_residual_ls_l1`)

La inferencia se ejecuta de forma centralizada en el backend usando `onnxruntime`:

- **Arquitectura:** `CNNResidual` + Global Average Pooling (`308,650` parámetros, Label Smoothing `0.1`, regularización L1 `1e-5`).
- **Métricas de validación:** Exactitud `97.53 %` · F1 Macro `0.9746`.
- **Entrada esperada:** Tensor `float32` en formato `NCHW` `(1, 3, 64, 64)` RGB normalizado con:
  - Media: `[0.3439, 0.3800, 0.4076]`
  - Desviación estándar: `[0.2024, 0.1367, 0.1154]`
- **Clases soportadas (10):** `AnnualCrop` (Cultivo anual), `Forest` (Bosque), `HerbaceousVegetation` (Vegetación herbácea), `Highway` (Autopista), `Industrial` (Zona industrial), `Pasture` (Pastizal), `PermanentCrop` (Cultivo permanente), `Residential` (Zona residencial), `River` (Río) y `SeaLake` (Mar o lago).

---

## Endpoints de la API (`/api/v1`)

| Método | Endpoint | Descripción |
|---|---|---|
| `GET` | `/api/v1/health` | Estado del servicio y verificación de carga del modelo ONNX |
| `GET` | `/api/v1/model/info` | Metadatos del modelo, tensores, clases y métricas de validación |
| `POST` | `/api/v1/predict` | Clasifica una imagen (`multipart/form-data`, campo `file`) |
| `POST` | `/api/v1/predict/batch` | Clasifica un lote de imágenes (`multipart/form-data`, campo `files`) |

---

## Funcionalidades de los clientes

- **Web (`frontend/`) y Android (`mobile/`):**
  - Selección de imágenes desde el dispositivo (arrastrar/soltar o selector en web; Android Photo Picker con lectura segura por `ContentResolver` en móvil).
  - Selector de **7 imágenes de referencia reales Sentinel-2 de Puno** (`AnnualCrop`, `Forest`, `HerbaceousVegetation`, `Highway`, `Residential`, `River`, `SeaLake`).
  - Validación local de formato (`PNG`, `JPEG`, `WEBP`, `BMP`, `TIFF`) y tamaño (`<= 10 MB`), vista previa, indicador de carga y prevención de envíos duplicados.
  - Visualización de la clase predicha, confianza, tiempo de inferencia, versión del modelo y distribución ordenada de probabilidades para las 10 clases.
  - Consulta de metadatos del modelo, estado de la API y sección fija **Más información**.

---

## Ejecución local y pruebas

### 1. Backend y API REST (`backend/`)

```powershell
cd backend
pip install -r requirements-dev.txt
python -m uvicorn app.main:app --host 127.0.0.1 --port 8000 --reload
```

Ejecutar pruebas automatizadas:

```powershell
cd backend
python -m pytest -v
```

### 2. Frontend Web (`frontend/`)

```powershell
cd frontend
python -m http.server 5500
```

Abrir `http://127.0.0.1:5500`. Para apuntar a una API local en lugar de producción, se puede definir `localStorage.setItem("terrapuno_api_base_url", "http://127.0.0.1:8000/api/v1")` en el navegador.

### 3. Aplicación Móvil Android (`mobile/`)

```powershell
cd mobile
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
```

---

## Autores e Información Institucional

- **Institución:** Universidad Nacional del Altiplano – Puno.
- **Escuela Profesional:** Ingeniería de Sistemas.
- **Autores:**
  - **Brayan Luis Calderon Calderon** — `brayancalderon.20014@gmail.com` · [GitHub](https://github.com/BCa-209)
  - **Joel Edwars Mallea Bustinza** — `joeledwarsmalleabustinza@gmail.com`
- **Repositorio:** https://github.com/BCa-209/WebApp-RN
