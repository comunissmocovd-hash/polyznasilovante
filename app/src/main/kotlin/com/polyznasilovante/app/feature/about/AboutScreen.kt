package com.polyznasilovante.app.feature.about

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.polyznasilovante.app.ui.components.SectionHeader
import com.polyznasilovante.core.designsystem.PolyFonts

private fun Context.versionName(): String = runCatching {
    packageManager.getPackageInfo(packageName, 0).versionName
}.getOrNull() ?: "?"

private fun Context.asset(path: String): String? = runCatching {
    assets.open(path).use { it.readBytes().decodeToString() }
}.getOrNull()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var license by remember { mutableStateOf<String?>(null) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Acerca de") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") } },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState())) {
            Text("Polyznasilovante ${context.versionName()}", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(16.dp))
            Text(
                "Teclado multilingüe: latín y AFI, griego, cirílico, mjedruli, árabe, hebreo y hangul jamo; " +
                    "diacríticos combinantes, modo Políglota, símbolos y Emoji 18.0. " +
                    if (PolyFonts.bundledEmojiActive) "Emoji en color incluidos." else "Emoji mediante EmojiCompat (Android < 13).",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            SectionHeader("Datos y fuentes de terceros")
            Text(
                "• Fuentes Noto (Google Fonts), SIL Open Font License 1.1, recortadas a los caracteres del teclado.\n" +
                    "• Noto Color Emoji 2.055 (Emoji 18.0), SIL Open Font License 1.1.\n" +
                    "• Unicode Emoji 18.0, Unicode Character Database y anotaciones en español de CLDR, © Unicode, Inc. (Unicode License v3).",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            TextButton(onClick = { license = context.asset("licenses/OFL-Noto.txt") ?: "No se encontró la licencia." }, modifier = Modifier.padding(horizontal = 8.dp)) {
                Text("Ver licencia OFL")
            }
            license?.let {
                Text(it, fontFamily = FontFamily.Monospace, fontSize = 11.sp, modifier = Modifier.padding(16.dp))
            }
        }
    }
}
