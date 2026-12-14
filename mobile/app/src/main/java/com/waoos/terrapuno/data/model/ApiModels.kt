package com.waoos.terrapuno.data.model

import com.google.gson.annotations.SerializedName

data class HealthResponse(
    val status: String,
    @SerializedName("model_loaded") val modelLoaded: Boolean
)

data class ValidationMetrics(
    @SerializedName("val_accuracy") val valAccuracy: Double?,
    @SerializedName("val_f1_macro") val valF1Macro: Double?,
    val note: String?
)

data class ModelInfoResponse(
    @SerializedName("model_name") val modelName: String,
    val architecture: String,
    @SerializedName("input_size") val inputSize: List<Int>,
    @SerializedName("input_channels") val inputChannels: Int,
    @SerializedName("input_tensor_name") val inputTensorName: String,
    @SerializedName("output_tensor_name") val outputTensorName: String,
    val classes: List<String>,
    @SerializedName("classes_es") val classesEs: List<String>,
    @SerializedName("validation_metrics") val validationMetrics: ValidationMetrics?
)

data class PredictionResponse(
    @SerializedName("predicted_class") val predictedClass: String,
    @SerializedName("predicted_class_es") val predictedClassEs: String?,
    @SerializedName("class_index") val classIndex: Int,
    val confidence: Double,
    val probabilities: Map<String, Double>,
    @SerializedName("inference_time_ms") val inferenceTimeMs: Double,
    @SerializedName("model_version") val modelVersion: String
)

data class ErrorDetail(
    val code: String?,
    val message: String?
)

data class ApiErrorResponse(
    val detail: ErrorDetail?
)

object EuroSatClassCatalog {
    val spanishNames: Map<String, String> = linkedMapOf(
        "AnnualCrop" to "Cultivo anual",
        "Forest" to "Bosque",
        "HerbaceousVegetation" to "Vegetación herbácea",
        "Highway" to "Autopista",
        "Industrial" to "Zona industrial",
        "Pasture" to "Pastizal",
        "PermanentCrop" to "Cultivo permanente",
        "Residential" to "Zona residencial",
        "River" to "Río",
        "SeaLake" to "Mar o lago"
    )

    fun toSpanish(apiLabel: String): String = spanishNames[apiLabel] ?: apiLabel
}

data class ExampleImageItem(
    val classKey: String,
    val titleEs: String,
    val location: String,
    val filename: String
) {
    val assetPath: String get() = "examples/$filename"
    val previewUri: String get() = "file:///android_asset/examples/$filename"
}

object EuroSatExamplesCatalog {
    val items: List<ExampleImageItem> = listOf(
        ExampleImageItem("AnnualCrop", "Cultivo anual", "Chacras de Caracoto", "AnnualCrop_chacras_caracoto.png"),
        ExampleImageItem("Forest", "Bosque", "Bosque de Sandia", "Forest_bosque_sandia_1.png"),
        ExampleImageItem("HerbaceousVegetation", "Vegetación herbácea", "Pampa altoandina", "HerbaceousVegetation_pampa_altoandina_1.png"),
        ExampleImageItem("Highway", "Autopista", "Carretera Puno–Juliaca", "Highway_carretera_puno_juliaca_1.png"),
        ExampleImageItem("Residential", "Zona residencial", "Puno Centro", "Residential_puno_centro.png"),
        ExampleImageItem("River", "Río", "Río Ramis", "River_rio_ramis_1.png"),
        ExampleImageItem("SeaLake", "Mar o lago", "Lago Titicaca", "SeaLake_lago_titicaca_1.png")
    )
}
