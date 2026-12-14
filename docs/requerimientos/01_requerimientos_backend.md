# Requerimientos del Backend — TerraPuno

## 1. Propósito

Implementar el servicio de inferencia que recibe imágenes satelitales RGB, aplica el preprocesamiento compatible con el modelo CNN exportado a ONNX y devuelve la clasificación de cobertura terrestre.

El backend centraliza la inferencia. Los clientes web y Android no ejecutan el modelo localmente; ambos consumen la misma API REST.

## 2. Alcance

Incluye:
- Carga del modelo ONNX al iniciar el servicio.
- Validación y preprocesamiento de imágenes.
- Inferencia mediante ONNX Runtime.
- Conversión de logits a probabilidades mediante softmax.
- Respuesta con clase predicha, confianza y probabilidades por clase.
- Consulta del estado del servicio y de la información del modelo.

No incluye:
- Entrenamiento o reentrenamiento del modelo.
- Segmentación semántica o detección de objetos.
- Descarga automática de imágenes Sentinel-2.
- Generación de mapas cartográficos o análisis temporal.

## 3. Requerimientos funcionales

### RF-BE-01. Carga del modelo
El sistema deberá cargar el archivo `modelo_eurosat.onnx` al iniciar el backend y mantener la sesión de inferencia disponible durante su ejecución.

### RF-BE-02. Configuración del modelo
El sistema deberá leer o mantener configurados los metadatos necesarios: nombre/versión del modelo, dimensiones de entrada, nombre del tensor de entrada, nombre del tensor de salida y orden de clases.

### RF-BE-03. Información del modelo
El sistema deberá exponer la información del modelo, incluyendo:
- Nombre e identificador de versión.
- Arquitectura o descripción disponible.
- Tamaño de entrada esperado.
- Número y nombres de clases.
- Métricas de validación disponibles, identificadas explícitamente como métricas de validación.

### RF-BE-04. Recepción de imágenes
El sistema deberá aceptar una imagen mediante una solicitud HTTP multipart/form-data.

### RF-BE-05. Validación de imágenes
El sistema deberá comprobar:
- Que el archivo exista y no esté vacío.
- Que el formato sea admitido.
- Que la imagen pueda decodificarse correctamente.
- Que sus dimensiones sean válidas.
- Que el tamaño del archivo no supere el límite configurado.

Si la validación falla, deberá devolver un error controlado y descriptivo.

### RF-BE-06. Preprocesamiento
El sistema deberá convertir la imagen a RGB, redimensionarla a 64 × 64 píxeles y convertirla a `float32`.

El tensor deberá organizarse en formato NCHW, con forma `(1, 3, 64, 64)`, y aplicar exactamente la normalización usada durante el entrenamiento/exportación:

- Medias: `[0.3439, 0.3800, 0.4076]`
- Desviaciones estándar: `[0.2024, 0.1367, 0.1154]`

Estos valores deberán contrastarse con los artefactos definitivos del modelo antes de desplegarlo. No deberán duplicarse con valores diferentes en otros componentes.

### RF-BE-07. Inferencia ONNX
El sistema deberá ejecutar el modelo mediante ONNX Runtime utilizando el tensor preprocesado.

La salida esperada será un vector de 10 logits por imagen.

### RF-BE-08. Cálculo de probabilidades
El sistema deberá aplicar softmax a los logits y devolver una probabilidad para cada una de las 10 clases.

### RF-BE-09. Resultado de clasificación
La respuesta deberá incluir:
- Clase predicha.
- Índice de la clase.
- Confianza asociada a la clase predicha.
- Probabilidades de las diez clases.
- Tiempo de inferencia, cuando pueda medirse.
- Identificador o versión del modelo utilizado.

### RF-BE-10. Estado del servicio
El sistema deberá proporcionar un endpoint de salud que permita comprobar que el servicio está disponible y que el modelo se encuentra cargado.

### RF-BE-11. Manejo de errores
El sistema deberá responder con códigos HTTP apropiados y mensajes controlados ante archivos inválidos, errores de inferencia, modelo no disponible o fallos internos.

### RF-BE-12. Clasificación por lotes (opcional)
Como ampliación, el sistema podrá aceptar varias imágenes en una solicitud y devolver un resultado independiente para cada una.

## 4. Requerimientos no funcionales

- **Rendimiento:** cargar el modelo una sola vez y evitar inicializarlo en cada solicitud.
- **Consistencia:** mantener el mismo preprocesamiento y orden de clases en todos los despliegues.
- **Disponibilidad:** exponer un endpoint de salud.
- **Mantenibilidad:** separar rutas, validación, preprocesamiento e inferencia en módulos.
- **Seguridad:** limitar tamaño y tipos de archivo; no confiar en la extensión del archivo como única validación.
- **Trazabilidad:** identificar la versión del modelo usada en cada resultado.
- **Documentación:** publicar el contrato de la API mediante OpenAPI/Swagger.

## 5. Contrato REST propuesto

Base: `/api/v1`

| Método | Endpoint | Propósito |
|---|---|---|
| GET | `/health` | Estado del servicio y del modelo |
| GET | `/model/info` | Metadatos del modelo |
| POST | `/predict` | Clasificar una imagen |
| POST | `/predict/batch` | Clasificar varias imágenes (opcional) |

### Ejemplo de respuesta de `/predict`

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

Los valores del ejemplo son ilustrativos, no resultados reales.

## 6. Orden de clases

| Índice | Etiqueta del modelo | Nombre mostrado |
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

## 7. Criterios de aceptación

- El backend inicia y carga el modelo ONNX correctamente.
- `/health` informa el estado del servicio y del modelo.
- `/model/info` devuelve los metadatos configurados.
- `/predict` acepta una imagen válida y ejecuta la inferencia.
- La salida contiene diez probabilidades entre 0 y 1 cuya suma es aproximadamente 1.
- La clase predicha corresponde al índice con mayor probabilidad.
- Los archivos inválidos producen errores controlados.
- La documentación OpenAPI describe los endpoints y sus respuestas.
