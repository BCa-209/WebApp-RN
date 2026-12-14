package com.waoos.terrapuno

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.waoos.terrapuno.ui.TerraPunoScreen
import com.waoos.terrapuno.ui.TerraPunoViewModel
import com.waoos.terrapuno.ui.theme.TerraPunoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TerraPunoTheme {
                val vm: TerraPunoViewModel = viewModel()
                TerraPunoScreen(viewModel = vm)
            }
        }
    }
}
