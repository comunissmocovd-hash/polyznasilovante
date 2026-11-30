package com.polyznasilovante.app.feature.home

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.automirrored.outlined.ShortText
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.polyznasilovante.app.ui.components.NavRow
import com.polyznasilovante.app.ui.components.SectionHeader

private data class ImeStatus(val enabled: Boolean, val selected: Boolean)

private fun readImeStatus(context: Context): ImeStatus {
    val imm = context.getSystemService(InputMethodManager::class.java)
    val ours = context.packageName
    val enabled = imm?.enabledInputMethodList.orEmpty().any { it.packageName == ours }
    val current = Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD).orEmpty()
    return ImeStatus(enabled = enabled, selected = current.startsWith("$ours/"))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onAppearance: () -> Unit,
    onThemes: () -> Unit,
    onTabs: () -> Unit,
    onLayouts: () -> Unit,
    onWriting: () -> Unit,
    onPrivacy: () -> Unit,
    onMacros: () -> Unit,
    onExplorer: () -> Unit,
    onBackup: () -> Unit,
    onAbout: () -> Unit,
) {
    val context = LocalContext.current
    var status by remember { mutableStateOf(readImeStatus(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { status = readImeStatus(context) }

    Scaffold(topBar = { TopAppBar(title = { Text("Polyznasilovante") }) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState()),
        ) {
            if (!status.enabled || !status.selected) {
                Card(Modifier.fillMaxWidth().padding(16.dp)) {
                    StepRow(status.enabled, "1. Activar el teclado", "Ajustes del sistema → Teclados")
                    StepRow(status.selected, "2. Elegirlo como teclado actual", "Selector de teclados")
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Abrir ajustes de teclados") }
                        OutlinedButton(
                            onClick = { context.getSystemService(InputMethodManager::class.java)?.showInputMethodPicker() },
                            enabled = status.enabled,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Elegir teclado") }
                    }
                }
            }

            SectionHeader("Personalizar")
            NavRow("Apariencia y tacto", "Tamaño, modo flotante o a una mano, vibración, gestos", Icons.Outlined.Tune, onAppearance)
            NavRow("Temas", "Colores, fondo con imagen, forma de las teclas", Icons.Outlined.Palette, onThemes)
            NavRow("Pestañas y alfabetos", "Orden, visibilidad y alfabetos del Políglota", Icons.Outlined.Tab, onTabs)
            NavRow("Distribuciones", "Mover teclas, cambiar variantes y anchos", Icons.Outlined.Keyboard, onLayouts)

            SectionHeader("Escribir")
            NavRow("Escritura", "Diacríticos, NFC, hangul, mayúsculas, emoji", Icons.Outlined.EditNote, onWriting)
            NavRow("Macros de texto", "Atajos que se expanden con espacio (;sh → ʃ)", Icons.AutoMirrored.Outlined.ShortText, onMacros)
            NavRow("Explorador Unicode", "Busca cualquier carácter por nombre o código y cópialo", Icons.Outlined.Translate, onExplorer)

            SectionHeader("Datos")
            NavRow("Privacidad y memoria", "Memoria por app, portapapeles, recientes", Icons.Outlined.Shield, onPrivacy)
            NavRow("Copia de seguridad", "Exportar e importar toda la configuración", Icons.Outlined.Backup, onBackup)
            NavRow("Acerca de", "Versión, fuentes y licencias", Icons.Outlined.Info, onAbout)

            SectionHeader("Área de prueba")
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TestField("Texto (mayúscula automática)", KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                TestField("Búsqueda (intro = buscar)", KeyboardOptions(imeAction = ImeAction.Search))
                TestField("Correo electrónico", KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next))
                TestField("Número (abre 123)", KeyboardOptions(keyboardType = KeyboardType.Number))
                TestField("Contraseña (sin memoria ni historial)", KeyboardOptions(keyboardType = KeyboardType.Password), password = true)
            }
            androidx.compose.foundation.layout.Spacer(Modifier.padding(bottom = 24.dp))
        }
    }
}

@Composable
private fun StepRow(done: Boolean, title: String, body: String) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(body) },
        leadingContent = {
            Icon(
                if (done) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                contentDescription = if (done) "Hecho" else "Pendiente",
                tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            )
        },
    )
}

@Composable
private fun TestField(label: String, options: KeyboardOptions, password: Boolean = false) {
    var value by remember { mutableStateOf("") }
    OutlinedTextField(
        value = value,
        onValueChange = { value = it },
        label = { Text(label) },
        keyboardOptions = options,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        modifier = Modifier.fillMaxWidth(),
    )
}
