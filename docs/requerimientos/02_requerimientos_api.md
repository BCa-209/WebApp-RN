# Requerimientos de la API REST — TerraPuno

## 1. Propósito

Definir el contrato HTTP que utilizarán el frontend web y la aplicación móvil Kotlin para comunicarse con el backend de clasificación satelital.

La API será el único punto de acceso a la inferencia ONNX. Los clientes enviarán imágenes y recibirán resultados estructurados en JSON.

## 2. Convenciones generales

- Prefijo de versión: `/api/v1`.
- Formato de respuesta: `application/json`.
- Envío de imágenes: `multipart/form-data`.
- Transporte: HTTP en desarrollo y HTTPS en despliegue.
- Los nombres de campos y propiedades deberán mantenerse consistentes entre web, Android y backend.
- Los errores deberán utilizar códigos HTTP y un cuerpo JSON uniforme.

## 3. Endpoints

### RF-API-01. Estado del servicio

**GET** `/api/v1/health`

Permite comprobar que la API está activa y que el modelo está disponible.

Respuesta ilustrativa:

```json
{
  "status": "ok",
  "model_loaded": true
}
```

### RF-API-02. Información del modelo

**GET** `/api/v1/model/info`

Devuelve los metadatos que los clientes pueden mostrar: nombre/versión, tamaño de entrada, cantidad de clases, etiquetas y métricas disponibles.

Respuesta ilustrativa:

```json
{
  "model_name": "E6_residual_ls_l1",
  "input_size": [64, 64],
  "input_channels": 3,
  "classes": [
    "AnnualCrop",
    "Forest",
    "HerbaceousVegetation",
    "Highway",
    "Industrial",
    "Pasture",
    "PermanentCrop",
    "Residential",
    "River",
    "SeaLake"
  ]
}
```

### RF-API-03. Clasificación de una imagen

**POST** `/api/v1/predict`

- Content-Type: `multipart/form-data`.
- Campo requerido: `file`.
- Entrada: una imagen RGB compatible.

Respuesta ilustrativa:

```json
{
  "predicted_class": "Forest",
  "class_index": 1,
  "confidence": 0.91,
  "probabilities": {
    "AnnualCrop": 0.01,
    "Forest": 0.91,
    "HerbaceousVegetation": 0.02,
    "Highway": 0.01,
    "Industrial": 0.01,
    "Pasture": 0.01,
    "PermanentCrop": 0.01,
    "Residential": 0.01,
    "River": 0.005,
    "SeaLake": 0.005
  },
  "inference_time_ms": 34.2,
  "model_version": "E6_residual_ls_l1"
}
```

Los valores son ilustrativos. La API deberá devolver las diez clases aunque la interfaz destaque la clase principal.

### RF-API-04. Clasificación por lotes (opcional)

**POST** `/api/v1/predict/batch`

Permitirá enviar múltiples archivos y recibirá una lista de resultados. Se implementará solo si el alcance del MVP lo requiere.

## 4. Catálogo de clases

| Índice | Etiqueta | Nombre en interfaz |
|---:|---|---|
| 0 | AnnualCrop | Cultivo anual |
| 1 | Forest | Bosque |
| 2 | HerbaceousVegetation | Vegetación herbácea |
| 3 | Highway | Autopista |
| 4 | Industrial | Zona industrial |
| 5 | Pasture | Pastizal |
| 6 | PermanentCrop | Cultivo permanente |
| 7 | Residential | Zona residencial |
| 8 | River | Río |
| 9 | SeaLake | Mar o lago |

La API deberá conservar este orden, porque corresponde a los índices de salida del modelo.

## 5. Errores y respuestas

La API deberá contemplar, como mínimo:

| Código HTTP | Situación |
|---:|---|
| 400 | Solicitud incompleta o archivo vacío |
| 413 | Archivo supera el tamaño permitido |
| 415 | Formato de archivo no admitido |
| 422 | Imagen no válida o imposible de procesar |
| 500 | Error interno durante el procesamiento |
| 503 | Modelo no disponible |

Cuerpo de error propuesto:

```json
{
  "detail": {
    "code": "INVALID_IMAGE",
    "message": "No se pudo procesar el archivo enviado."
  }
}
```

## 6. Requerimientos no funcionales

- **Compatibilidad:** las respuestas deberán poder consumirse desde navegador y Android.
- **Estabilidad del contrato:** no cambiar nombres de campos sin versionar o documentar el cambio.
- **Validación:** validar archivos en el servidor aunque el cliente ya los haya validado.
- **Documentación:** mantener OpenAPI/Swagger actualizado.
- **Seguridad:** utilizar HTTPS en producción y establecer límites de tamaño.
- **CORS:** permitir únicamente los orígenes web configurados para el entorno.
- **Trazabilidad:** incluir la versión del modelo en los resultados.

## 7. Criterios de aceptación

- Los endpoints responden según los métodos y rutas definidos.
- Los clientes pueden consultar estado y metadatos.
- Una imagen válida produce una respuesta con clase, confianza y diez probabilidades.
- Los errores se expresan con códigos HTTP y estructura JSON coherente.
- La documentación OpenAPI permite probar los endpoints.
