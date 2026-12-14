package com.waoos.terrapuno.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.waoos.terrapuno.data.model.EuroSatClassCatalog
import com.waoos.terrapuno.data.model.EuroSatExamplesCatalog
import com.waoos.terrapuno.data.model.ExampleImageItem
import com.waoos.terrapuno.data.model.ModelInfoResponse
import com.waoos.terrapuno.data.model.PredictionResponse
import com.waoos.terrapuno.data.repository.SelectedImageMeta
import java.util.Locale

private val PrimaryTeal = Color(0xFF0F766E)
private val OkGreen = Color(0xFF15803D)
private val WarnAmber = Color(0xFFB45309)
private val ErrorRed = Color(0xFFB91C1C)
private val ErrorBg = Color(0xFFFEF2F2)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TerraPunoScreen(viewModel: TerraPunoViewModel) {
    val state by viewModel.uiState.collectAsState()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onImageSelected(uri)
        }
    }

    val openPicker = {
        if (!state.isClassifying) {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "TerraPuno",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Cobertura terrestre Sentinel-2",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    TextButton(onClick = { viewModel.openModelInfo() }) {
                        Text("Modelo")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ServiceStatusBanner(
                status = state.serviceStatus,
                message = state.serviceMessage,
                onRefresh = { viewModel.refreshHealth() }
            )

            ImageSelectionCard(
                selectedImage = state.selectedImage,
                selectedExampleKey = state.selectedExampleKey,
                isClassifying = state.isClassifying,
                onSelectImage = openPicker,
                onSelectExample = { viewModel.onExampleSelected(it) },
                onClassify = { viewModel.classifySelectedImage() },
                onClear = { viewModel.clearSelection() }
            )

            state.errorMessage?.let { error ->
                ErrorBanner(message = error)
            }

            state.prediction?.let { prediction ->
                PredictionResultCard(
                    prediction = prediction,
                    selectedImage = state.selectedImage
                )
            }

            MoreInfoCard()
        }
    }

    if (state.showModelInfoDialog) {
        ModelInfoDialog(
            isLoading = state.isLoadingModelInfo,
            modelInfo = state.modelInfo,
            error = state.modelInfoError,
            onDismiss = { viewModel.dismissModelInfo() }
        )
    }
}

@Composable
private fun ServiceStatusBanner(
    status: ServiceStatus,
    message: String,
    onRefresh: () -> Unit
) {
    val dotColor = when (status) {
        ServiceStatus.AVAILABLE -> OkGreen
        ServiceStatus.CHECKING -> WarnAmber
        ServiceStatus.UNAVAILABLE -> ErrorRed
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRefresh)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                text = "Actualizar",
                style = MaterialTheme.typography.labelMedium,
                color = PrimaryTeal
            )
        }
    }
}

@Composable
private fun ImageSelectionCard(
    selectedImage: SelectedImageMeta?,
    selectedExampleKey: String?,
    isClassifying: Boolean,
    onSelectImage: () -> Unit,
    onSelectExample: (ExampleImageItem) -> Unit,
    onClassify: () -> Unit,
    onClear: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "1. Imagen satelital RGB",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Selecciona una imagen satelital desde tu dispositivo para clasificarla mediante la API ONNX.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (selectedImage == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                        .clickable(enabled = !isClassifying, onClick = onSelectImage),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Toca para elegir una imagen",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = PrimaryTeal
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "PNG, JPEG, WEBP, BMP o TIFF (máx. 10 MB)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AsyncImage(
                        model = selectedImage.uri,
                        contentDescription = "Vista previa de la imagen seleccionada",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(180.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = selectedImage.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (selectedImage.sizeBytes > 0) {
                        Text(
                            text = formatFileSize(selectedImage.sizeBytes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "O prueba con una imagen de referencia (Sentinel-2 Puno):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EuroSatExamplesCatalog.items, key = { it.classKey }) { example ->
                        FilterChip(
                            selected = selectedExampleKey == example.classKey,
                            enabled = !isClassifying,
                            onClick = { onSelectExample(example) },
                            label = { Text("${example.titleEs} · ${example.location}") }
                        )
                    }
                }
            }

            Button(
                onClick = onClassify,
                enabled = selectedImage != null && !isClassifying,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal)
            ) {
                if (isClassifying) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Clasificando...")
                } else {
                    Text("Clasificar imagen")
                }
            }

            if (selectedImage != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onSelectImage,
                        enabled = !isClassifying,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cambiar imagen")
                    }
                    OutlinedButton(
                        onClick = onClear,
                        enabled = !isClassifying,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Nueva clasificación")
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorBanner(message: String) {
    Surface(
        color = ErrorBg,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ErrorRed.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
    ) {
        Text(
            text = message,
            color = ErrorRed,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
private fun PredictionResultCard(
    prediction: PredictionResponse,
    selectedImage: SelectedImageMeta?
) {
    val spanishTitle = prediction.predictedClassEs
        ?: EuroSatClassCatalog.toSpanish(prediction.predictedClass)
    val sortedProbs = prediction.probabilities.entries.sortedByDescending { it.value }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "2. Resultado de clasificación",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                selectedImage?.let {
                    AsyncImage(
                        model = it.uri,
                        contentDescription = "Imagen analizada",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = spanishTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryTeal
                    )
                    Text(
                        text = "${prediction.predictedClass} (índice ${prediction.classIndex})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = String.format(
                            Locale.US,
                            "Confianza: %.2f %% · %.1f ms · %s",
                            prediction.confidence * 100.0,
                            prediction.inferenceTimeMs,
                            prediction.modelVersion
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Text(
                text = "Distribución de probabilidades (10 clases)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sortedProbs.forEach { (label, prob) ->
                    val isTop = label == prediction.predictedClass
                    val pct = (prob * 100.0).coerceIn(0.0, 100.0)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${EuroSatClassCatalog.toSpanish(label)} ($label)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (isTop) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = String.format(Locale.US, "%.2f%%", pct),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (isTop) FontWeight.Bold else FontWeight.Normal,
                                color = if (isTop) PrimaryTeal else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (prob.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = if (isTop) PrimaryTeal else Color(0xFF64748B),
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelInfoDialog(
    isLoading: Boolean,
    modelInfo: ModelInfoResponse?,
    error: String?,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Información del modelo") },
        text = {
            when {
                isLoading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("Consultando API...")
                    }
                }
                error != null -> {
                    Text(text = error, color = ErrorRed)
                }
                modelInfo != null -> {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Modelo: ${modelInfo.modelName}", fontWeight = FontWeight.SemiBold)
                        Text("Arquitectura: ${modelInfo.architecture}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "Entrada: ${modelInfo.inputSize.joinToString(" × ")} px · ${modelInfo.inputChannels} canales",
                            style = MaterialTheme.typography.bodySmall
                        )
                        modelInfo.validationMetrics?.let { metrics ->
                            val acc = metrics.valAccuracy?.let { String.format(Locale.US, "%.2f %%", it * 100) } ?: "N/D"
                            val f1 = metrics.valF1Macro?.let { String.format(Locale.US, "%.4f", it) } ?: "N/D"
                            Text("Validación: Acc $acc · F1 $f1", style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Clases (${modelInfo.classes.size}):", fontWeight = FontWeight.Medium)
                        modelInfo.classes.forEachIndexed { idx, cls ->
                            Text(
                                text = "$idx. ${EuroSatClassCatalog.toSpanish(cls)} ($cls)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}

@Composable
private fun MoreInfoCard() {
    val uriHandler = LocalUriHandler.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Más información",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = "Autores",
                style = MaterialTheme.typography.labelLarge,
                color = PrimaryTeal,
                fontWeight = FontWeight.SemiBold
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Brayan Luis Calderon Calderon", fontWeight = FontWeight.Medium)
                ClickableLinkText(
                    text = "Correo: brayancalderon.20014@gmail.com",
                    onClick = { uriHandler.openUri("mailto:brayancalderon.20014@gmail.com") }
                )
                ClickableLinkText(
                    text = "GitHub: https://github.com/BCa-209",
                    onClick = { uriHandler.openUri("https://github.com/BCa-209") }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Joel Edwars Mallea Bustinza", fontWeight = FontWeight.Medium)
                ClickableLinkText(
                    text = "Correo: joeledwarsmalleabustinza@gmail.com",
                    onClick = { uriHandler.openUri("mailto:joeledwarsmalleabustinza@gmail.com") }
                )
            }

            HorizontalDivider()

            Text(
                text = "Información institucional",
                style = MaterialTheme.typography.labelLarge,
                color = PrimaryTeal,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Institución: Universidad Nacional del Altiplano – Puno.",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "Escuela Profesional: Ingeniería de Sistemas.",
                style = MaterialTheme.typography.bodySmall
            )

            HorizontalDivider()

            Text(
                text = "Repositorios y documentación",
                style = MaterialTheme.typography.labelLarge,
                color = PrimaryTeal,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Repositorio del proyecto (Web y Mobile):",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
            ClickableLinkText(
                text = "https://github.com/BCa-209/WebApp-RN",
                onClick = { uriHandler.openUri("https://github.com/BCa-209/WebApp-RN") }
            )
            Text(
                text = "Documentación API (Swagger):",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
            ClickableLinkText(
                text = "https://terrapuno-api.vercel.app/docs",
                onClick = { uriHandler.openUri("https://terrapuno-api.vercel.app/docs") }
            )
        }
    }
}

@Composable
private fun ClickableLinkText(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(
            color = PrimaryTeal,
            textDecoration = TextDecoration.Underline
        ),
        modifier = Modifier.clickable(onClick = onClick)
    )
}

private fun formatFileSize(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    }
}
