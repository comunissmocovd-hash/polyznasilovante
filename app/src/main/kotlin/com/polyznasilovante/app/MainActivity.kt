package com.polyznasilovante.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.polyznasilovante.app.navigation.PolyNavHost
import com.polyznasilovante.app.ui.theme.PolyAppTheme
import dagger.hilt.android.AndroidEntryPoint

/** Hub de configuración. También se abre desde el engranaje del teclado y desde los ajustes del sistema. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { PolyAppTheme { PolyNavHost() } }
    }
}
