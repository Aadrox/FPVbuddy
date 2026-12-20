package com.dronecompanion

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dronecompanion.data.LocaleHelper
import com.dronecompanion.ui.MainScreen

class MainActivity : ComponentActivity() {

    /** Aplica el idioma elegido en la app (si es "automático", se usa el del móvil). */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                val vm: AppViewModel = viewModel()
                MainScreen(vm)
            }
        }
    }
}
