# Requerimientos de la Aplicación Móvil Android (Kotlin) — TerraPuno

## 1. Propósito

Desarrollar una aplicación Android con Kotlin que permita seleccionar una imagen satelital RGB desde el dispositivo, enviarla a la API REST de TerraPuno y visualizar la clasificación de cobertura terrestre.

La aplicación móvil será un cliente de la API. La inferencia ONNX se ejecutará en el backend, no en el dispositivo.

## 2. Alcance

Incluye selección de imágenes, vista previa, comunicación HTTP con la API y presentación de resultados.

No incluye inferencia local, entrenamiento, segmentación semántica, descarga automática de Sentinel-2 ni generación de mapas cartográficos.

## 3. Requerimientos funcionales

### RF-AND-01. Pantalla principal
La aplicación deberá mostrar el nombre TerraPuno, una descripción breve y el acceso a la función de clasificación.

### RF-AND-02. Selección de imagen
El usuario deberá poder seleccionar una imagen desde el almacenamiento del dispositivo mediante el selector de contenido de Android (Photo Picker o mecanismo equivalente).

### RF-AND-03. Lectura de imagen
La aplicación deberá poder obtener y procesar el URI de contenido seleccionado sin asumir que siempre existe una ruta de archivo física.

### RF-AND-04. Validación local
La aplicación deberá comprobar que se seleccionó una imagen, que el formato sea admitido y que el tamaño esté dentro del límite configurado. El backend realizará su propia validación.

### RF-AND-05. Vista previa
La aplicación deberá mostrar la imagen seleccionada antes de enviarla y permitir cambiarla.

### RF-AND-06. Solicitud de clasificación
La aplicación deberá enviar la imagen al endpoint `POST /api/v1/predict` mediante una solicitud multipart/form-data, usando el campo `file`.

### RF-AND-07. Estado de procesamiento
Durante la comunicación con el backend, la aplicación deberá mostrar un indicador de progreso y evitar solicitudes duplicadas.

### RF-AND-08. Resultado de clasificación
La aplicación deberá mostrar:
- Clase de cobertura terrestre predicha.
- Confianza de la predicción.
- Imagen analizada.
- Versión del modelo, si la API la devuelve.

### RF-AND-09. Probabilidades por clase
La aplicación deberá mostrar las probabilidades de las diez clases, preferentemente mediante barras o una lista ordenada de mayor a menor.

### RF-AND-10. Información del modelo
La aplicación deberá permitir consultar los metadatos disponibles del modelo mediante `GET /api/v1/model/info`.

### RF-AND-11. Estado del servicio
La aplicación podrá consultar `GET /api/v1/health` para informar si el backend está disponible.

### RF-AND-12. Manejo de errores
La aplicación deberá informar de manera comprensible los problemas de selección, lectura, conexión, tiempo de espera, respuestas HTTP de error y servicio no disponible.

### RF-AND-13. Nueva clasificación
El usuario deberá poder descartar el resultado actual y seleccionar otra imagen.

## 4. Requerimientos no funcionales

- **Plataforma:** Android, desarrollado con Kotlin.
- **Interfaz:** Jetpack Compose.
- **Arquitectura:** separar presentación, lógica de negocio y acceso a datos (por ejemplo, MVVM).
- **Red:** utilizar un cliente HTTP como Retrofit/OkHttp o una alternativa equivalente.
- **Asincronía:** realizar solicitudes de red fuera del hilo principal, utilizando coroutines.
- **Estados de UI:** representar estados de espera, carga, éxito y error.
- **Adaptabilidad:** soportar diferentes tamaños de pantalla.
- **Mantenibilidad:** centralizar URL base, modelos de respuesta y servicio de API.
- **Seguridad:** utilizar HTTPS en producción y no incluir credenciales privadas en la aplicación.
- **Consistencia:** respetar los nombres, índices y probabilidades entregados por la API.

## 5. Integración con la API

La URL base deberá configurarse por entorno. En desarrollo, el emulador Android no debe utilizar `localhost` para referirse al equipo anfitrión; deberá configurarse la dirección accesible del backend según el entorno de ejecución.

Endpoints requeridos:
- `GET /api/v1/health`
- `GET /api/v1/model/info`
- `POST /api/v1/predict`

La solicitud de clasificación deberá enviar el archivo como multipart/form-data en el campo `file`. La implementación deberá adaptar el URI seleccionado a un cuerpo de solicitud que pueda transmitir Retrofit/OkHttp, sin depender de una ruta física inexistente.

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

- La aplicación inicia y muestra la pantalla principal.
- El usuario puede seleccionar una imagen del dispositivo y ver su vista previa.
- La aplicación envía la imagen al backend sin bloquear la interfaz.
- Se muestra el estado de procesamiento.
- Se presentan la clase predicha, confianza y probabilidades de las diez clases.
- La información del modelo y el estado del servicio se consultan desde la API.
- Los errores de red y de archivo se comunican claramente.
- La aplicación permite realizar una nueva clasificación.
