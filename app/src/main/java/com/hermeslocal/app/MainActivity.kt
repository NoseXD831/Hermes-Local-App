package com.hermeslocal.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.hermeslocal.app.ui.nav.HermesNavHost
import com.hermeslocal.app.ui.theme.HermesLocalTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as HermesLocalApp

        setContent {
            HermesLocalTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    HermesApp(app)
                }
            }
        }
    }
}

@Composable
private fun HermesApp(app: HermesLocalApp) {
    HermesNavHost(app)
}
