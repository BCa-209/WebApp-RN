# TerraPuno — Clasificación de Cobertura Terrestre Sentinel-2

Aplicación web y API REST para clasificar imágenes satelitales RGB en 10 categorías de cobertura terrestre (EuroSAT) utilizando el modelo CNN `E6_residual_ls_l1` exportado a ONNX.

## Ejecución local

### 1. Backend y API REST (`backend/`)

```powershell
cd backend
python -m uvicorn app.main:app --host 127.0.0.1 --port 8000 --reload
```

- Swagger / OpenAPI: `http://127.0.0.1:8000/docs`
- Healthcheck: `http://127.0.0.1:8000/api/v1/health`

### 2. Pruebas automatizadas

```powershell
cd backend
python -m pytest -v
```

### 3. Frontend Web (`frontend/`)

```powershell
cd frontend
python -m http.server 5500
```

Abrir en el navegador: `http://127.0.0.1:5500`
