# Requerimientos del Frontend Web — TerraPuno

## 1. Propósito

Desarrollar una aplicación web que permita al usuario cargar una imagen satelital RGB, enviarla a la API REST y visualizar la clasificación de cobertura terrestre generada por el modelo ONNX en el backend.

## 2. Alcance

El frontend será un cliente de la API. No ejecutará el modelo ONNX ni realizará el preprocesamiento científico de inferencia.

Incluye selección de imagen, vista previa, envío a la API y visualización de resultados. No incluye entrenamiento del modelo, segmentación, descarga automática de Sentinel-2 ni generación de mapas de cobertura.

## 3. Requerimientos funcionales

### RF-WEB-01. Pantalla principal
El sistema deberá mostrar el nombre TerraPuno, una descripción breve del propósito de la herramienta y el acceso a la función de clasificación.

### RF-WEB-02. Selección de imagen
El usuario deberá poder seleccionar una imagen desde su equipo mediante un selector de archivos.

### RF-WEB-03. Carga mediante arrastrar y soltar
La interfaz podrá permitir arrastrar y soltar una imagen en el área de carga.

### RF-WEB-04. Validación en cliente
Antes del envío, la interfaz deberá comprobar que se seleccionó un archivo, que su tipo sea admitido y que su tamaño no supere el límite configurado. La validación del cliente no reemplaza la validación del backend.

### RF-WEB-05. Vista previa
El sistema deberá mostrar una vista previa de la imagen seleccionada y permitir reemplazarla antes de clasificar.

### RF-WEB-06. Solicitud de clasificación
Al confirmar la acción, el frontend deberá enviar el archivo al endpoint `POST /api/v1/predict` mediante `multipart/form-data`, utilizando el campo `file`.

### RF-WEB-07. Estado de procesamiento
Mientras espera la respuesta, la interfaz deberá mostrar un indicador de carga y evitar envíos repetidos accidentales.

### RF-WEB-08. Resultado principal
Al recibir una respuesta válida, deberá mostrar:
- Clase de cobertura terrestre predicha.
- Confianza de la predicción.
- Imagen analizada.

### RF-WEB-09. Distribución de probabilidades
La interfaz deberá presentar las probabilidades de las diez clases mediante una gráfica o lista ordenada. Los valores deberán corresponder exactamente a la respuesta de la API.

### RF-WEB-10. Información del modelo
El usuario deberá poder consultar los metadatos disponibles del modelo, incluyendo su nombre/versión, tamaño de entrada y clases reconocidas.

### RF-WEB-11. Manejo de errores
La interfaz deberá mostrar mensajes comprensibles ante archivos no válidos, errores de conexión, respuestas HTTP de error o indisponibilidad del servicio.

### RF-WEB-12. Nueva clasificación
El usuario deberá poder limpiar la selección actual y comenzar una nueva clasificación.

## 4. Requerimientos no funcionales

- **Diseño adaptable:** la interfaz deberá funcionar en pantallas de escritorio, tabletas y móviles.
- **Usabilidad:** el flujo de selección, vista previa y clasificación deberá ser claro.
- **Rendimiento:** evitar renderizados y cargas innecesarias de imágenes.
- **Accesibilidad:** controles con etiquetas claras, contraste adecuado y navegación por teclado.
- **Mantenibilidad:** separar componentes visuales, servicios HTTP, tipos de datos y configuración.
- **Consistencia:** presentar los mismos nombres de clases y resultados que la API.
- **Seguridad:** no almacenar secretos del backend en el código del navegador.

## 5. Integración con la API

El frontend deberá utilizar una URL base configurable por entorno.

Endpoints requeridos:
- `GET /api/v1/health`
- `GET /api/v1/model/info`
- `POST /api/v1/predict`

La petición de clasificación deberá enviar `file` como parte de `FormData`. El navegador deberá establecer el encabezado multipart correspondiente; no se deberá fijar manualmente un boundary.

## 6. Clases mostradas

| Etiqueta API | Nombre mostrado |
|---|---|
| AnnualCrop | Cultivo anual |
| Forest | Bosque |
| HerbaceousVegetation | Vegetación herbácea |
| Highway | Autopista |
| Industrial | Zona industrial |
| Pasture | Pastizal |
| PermanentCrop | Cultivo permanente |
| Residential | Zona residencial |
| River | Río |
| SeaLake | Mar o lago |

## 7. Criterios de aceptación

- El usuario puede seleccionar una imagen válida y visualizarla.
- La interfaz puede enviar la imagen a la API.
- Se muestra un estado de carga durante la solicitud.
- Se visualizan la clase principal, confianza y probabilidades de las diez clases.
- La información del modelo se obtiene desde la API.
- Los errores de validación y conexión se presentan de forma comprensible.
- La interfaz es utilizable en escritorio y móvil.
