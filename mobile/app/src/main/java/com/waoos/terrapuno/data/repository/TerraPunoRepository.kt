package com.waoos.terrapuno.data.repository

import android.content.ContentResolver
import android.content.res.AssetManager
import android.net.Uri
import android.provider.OpenableColumns
import com.google.gson.Gson
import com.waoos.terrapuno.data.model.ApiErrorResponse
import com.waoos.terrapuno.data.model.ExampleImageItem
import com.waoos.terrapuno.data.model.HealthResponse
import com.waoos.terrapuno.data.model.ModelInfoResponse
import com.waoos.terrapuno.data.model.PredictionResponse
import com.waoos.terrapuno.data.remote.TerraPunoApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

data class SelectedImageMeta(
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val assetPath: String? = null
)

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val message: String) : ApiResult<Nothing>()
}

class TerraPunoRepository(
    private val apiService: TerraPunoApiService,
    private val contentResolver: ContentResolver? = null,
    private val assetManager: AssetManager? = null
) {
    companion object {
        const val MAX_FILE_SIZE_BYTES = 10L * 1024L * 1024L
        val ALLOWED_MIME_TYPES = setOf(
            "image/png",
            "image/jpeg",
            "image/jpg",
            "image/webp",
            "image/bmp",
            "image/tiff"
        )
    }

    private val gson = Gson()

    suspend fun checkHealth(): ApiResult<HealthResponse> = withContext(Dispatchers.IO) {
        executeCall { apiService.getHealth() }
    }

    suspend fun getModelInfo(): ApiResult<ModelInfoResponse> = withContext(Dispatchers.IO) {
        executeCall { apiService.getModelInfo() }
    }

    fun inspectAndValidateUri(uri: Uri): Result<SelectedImageMeta> {
        val resolver = contentResolver
            ?: return Result.failure(IllegalStateException("ContentResolver no disponible."))

        val mimeType = resolver.getType(uri)?.lowercase() ?: ""
        if (mimeType.isNotBlank() && mimeType !in ALLOWED_MIME_TYPES) {
            return Result.failure(
                IllegalArgumentException(
                    "Formato no admitido ($mimeType). Selecciona PNG, JPEG, WEBP, BMP o TIFF."
                )
            )
        }

        var displayName = "imagen_satelital.png"
        var sizeBytes = -1L

        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        displayName = cursor.getString(nameIdx) ?: displayName
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        sizeBytes = cursor.getLong(sizeIdx)
                    }
                }
            }

        if (sizeBytes == 0L) {
            return Result.failure(IllegalArgumentException("El archivo seleccionado está vacío."))
        }
        if (sizeBytes > MAX_FILE_SIZE_BYTES) {
            return Result.failure(
                IllegalArgumentException("La imagen supera el límite máximo de 10 MB.")
            )
        }

        return Result.success(
            SelectedImageMeta(
                uri = uri,
                displayName = displayName,
                mimeType = mimeType.ifBlank { "image/png" },
                sizeBytes = sizeBytes
            )
        )
    }

    fun buildExampleSelection(example: ExampleImageItem): Result<SelectedImageMeta> {
        val assets = assetManager
            ?: return Result.failure(IllegalStateException("AssetManager no disponible."))
        return try {
            val size = assets.open(example.assetPath).use { it.available().toLong() }
            Result.success(
                SelectedImageMeta(
                    uri = Uri.parse(example.previewUri),
                    displayName = example.filename,
                    mimeType = "image/png",
                    sizeBytes = size,
                    assetPath = example.assetPath
                )
            )
        } catch (_: IOException) {
            Result.failure(IllegalStateException("No se pudo abrir la imagen de ejemplo."))
        }
    }

    suspend fun predictImage(selected: SelectedImageMeta): ApiResult<PredictionResponse> = withContext(Dispatchers.IO) {
        val bytes = if (selected.assetPath != null) {
            val assets = assetManager
                ?: return@withContext ApiResult.Error("AssetManager no disponible.")
            try {
                assets.open(selected.assetPath).use { it.readBytes() }
            } catch (_: IOException) {
                return@withContext ApiResult.Error("No se pudo leer la imagen de ejemplo.")
            }
        } else {
            val resolver = contentResolver
                ?: return@withContext ApiResult.Error("ContentResolver no disponible.")
            val metaResult = inspectAndValidateUri(selected.uri)
            metaResult.getOrElse { err ->
                return@withContext ApiResult.Error(err.message ?: "No se pudo validar la imagen.")
            }
            try {
                resolver.openInputStream(selected.uri)?.use { stream ->
                    stream.readBytes()
                } ?: return@withContext ApiResult.Error("No se pudo abrir la imagen seleccionada.")
            } catch (_: IOException) {
                return@withContext ApiResult.Error("Error al leer la imagen desde el dispositivo.")
            }
        }

        if (bytes.isEmpty()) {
            return@withContext ApiResult.Error("El archivo seleccionado está vacío.")
        }
        if (bytes.size > MAX_FILE_SIZE_BYTES) {
            return@withContext ApiResult.Error("La imagen supera el límite máximo de 10 MB.")
        }

        val requestBody = bytes.toRequestBody(selected.mimeType.toMediaTypeOrNull())
        val part = MultipartBody.Part.createFormData("file", selected.displayName, requestBody)

        executeCall { apiService.predict(part) }
    }

    private suspend fun <T> executeCall(call: suspend () -> Response<T>): ApiResult<T> {
        return try {
            val response = call()
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    ApiResult.Success(body)
                } else {
                    ApiResult.Error("El servidor devolvió una respuesta vacía.")
                }
            } else {
                ApiResult.Error(parseErrorMessage(response))
            }
        } catch (_: SocketTimeoutException) {
            ApiResult.Error("Tiempo de espera agotado al conectar con la API de TerraPuno.")
        } catch (_: UnknownHostException) {
            ApiResult.Error("No se pudo resolver el servidor de la API. Verifica la conexión.")
        } catch (_: IOException) {
            ApiResult.Error("No hay conexión con el backend. Verifica que la API esté activa.")
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Error inesperado durante la solicitud.")
        }
    }

    private fun parseErrorMessage(response: Response<*>): String {
        val raw = try {
            response.errorBody()?.string()
        } catch (_: Exception) {
            null
        }
        if (!raw.isNullOrBlank()) {
            try {
                val parsed = gson.fromJson(raw, ApiErrorResponse::class.java)
                val msg = parsed?.detail?.message
                if (!msg.isNullOrBlank()) return msg
            } catch (_: Exception) {
                // Ignorar JSON no compatible
            }
        }
        return when (response.code()) {
            400 -> "Solicitud inválida o archivo vacío."
            413 -> "El archivo supera el tamaño máximo permitido."
            415 -> "Formato de imagen no admitido por el servidor."
            422 -> "No se pudo procesar la imagen enviada."
            503 -> "El modelo de inferencia no está disponible en el servidor."
            else -> "Error del servidor (HTTP ${response.code()})."
        }
    }
}
