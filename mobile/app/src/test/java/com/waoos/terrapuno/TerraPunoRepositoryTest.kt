package com.waoos.terrapuno

import com.waoos.terrapuno.data.model.EuroSatClassCatalog
import com.waoos.terrapuno.data.model.EuroSatExamplesCatalog
import com.waoos.terrapuno.data.remote.RetrofitClient
import com.waoos.terrapuno.data.repository.ApiResult
import com.waoos.terrapuno.data.repository.TerraPunoRepository
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TerraPunoRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: TerraPunoRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val api = RetrofitClient.createService(server.url("/").toString())
        repository = TerraPunoRepository(apiService = api, contentResolver = null)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun catalogHasTenEuroSatClassesInOrder() {
        assertEquals(10, EuroSatClassCatalog.spanishNames.size)
        assertEquals("Cultivo anual", EuroSatClassCatalog.toSpanish("AnnualCrop"))
        assertEquals("Mar o lago", EuroSatClassCatalog.toSpanish("SeaLake"))
    }

    @Test
    fun examplesCatalogHasSevenSentinelClasses() {
        assertEquals(7, EuroSatExamplesCatalog.items.size)
        val keys = EuroSatExamplesCatalog.items.map { it.classKey }.toSet()
        assertEquals(
            setOf(
                "AnnualCrop",
                "Forest",
                "HerbaceousVegetation",
                "Highway",
                "Residential",
                "River",
                "SeaLake"
            ),
            keys
        )
    }

    @Test
    fun checkHealthParsesLoadedModel() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"status":"ok","model_loaded":true}""")
        )

        val result = repository.checkHealth()
        assertTrue(result is ApiResult.Success)
        val data = (result as ApiResult.Success).data
        assertEquals("ok", data.status)
        assertTrue(data.modelLoaded)
    }

    @Test
    fun getModelInfoParsesMetadata() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "model_name": "E6_residual_ls_l1",
                      "architecture": "CNNResidual + GAP",
                      "input_size": [64, 64],
                      "input_channels": 3,
                      "input_tensor_name": "imagen",
                      "output_tensor_name": "logits",
                      "classes": ["AnnualCrop", "Forest"],
                      "classes_es": ["Cultivo anual", "Bosque"],
                      "validation_metrics": {
                        "val_accuracy": 0.9753,
                        "val_f1_macro": 0.9746,
                        "note": "Validación"
                      }
                    }
                    """.trimIndent()
                )
        )

        val result = repository.getModelInfo()
        assertTrue(result is ApiResult.Success)
        val info = (result as ApiResult.Success).data
        assertEquals("E6_residual_ls_l1", info.modelName)
        assertEquals(listOf(64, 64), info.inputSize)
    }

    @Test
    fun errorBodyDetailMessageIsExtracted() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(422)
                .setBody("""{"detail":{"code":"INVALID_IMAGE","message":"No se pudo decodificar la imagen."}}""")
        )

        val result = repository.getModelInfo()
        assertTrue(result is ApiResult.Error)
        assertEquals("No se pudo decodificar la imagen.", (result as ApiResult.Error).message)
    }
}
