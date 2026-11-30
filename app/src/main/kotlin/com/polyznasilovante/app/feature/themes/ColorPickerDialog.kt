package com.polyznasilovante.app.feature.themes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.polyznasilovante.core.model.theme.Argb
import com.polyznasilovante.core.model.theme.Hsv
import com.polyznasilovante.core.model.theme.contrastRatio
import com.polyznasilovante.core.model.theme.toArgb
import com.polyznasilovante.core.model.theme.toHsv
import kotlin.math.roundToInt

/**
 * Selector HSV + opacidad + código hexadecimal. Muestra el contraste con [against]
 * (el fondo sobre el que irá el color, si aplica).
 */
@Composable
fun ColorPickerDialog(
    title: String,
    initial: Argb,
    against: Argb?,
    onDismiss: () -> Unit,
    onConfirm: (Argb) -> Unit,
) {
    var hsv by remember { mutableStateOf(initial.toHsv()) }
    var hex by remember { mutableStateOf(initial.toHex()) }
    val color = hsv.toArgb()

    fun setHsv(value: Hsv) {
        hsv = value
        hex = value.toArgb().toHex()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(48.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                            .background(Color(color.asInt), RoundedCornerShape(8.dp)),
                    )
                    if (against != null) {
                        Box(
                            Modifier.weight(1f).height(48.dp).background(Color(against.asInt), RoundedCornerShape(8.dp)),
                            contentAlignment = androidx.compose.ui.Alignment.Center,
                        ) {
                            Text("Aa ñ ʃ Ω", color = Color(color.asInt), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
                if (against != null) {
                    val ratio = contrastRatio(color, against)
                    Text(
                        "Contraste ${"%.1f".format(ratio)}:1 " + if (ratio >= 4.5) "· legible" else "· bajo (mínimo 4,5)",
                        color = if (ratio >= 4.5) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Text("Tono ${hsv.hue.roundToInt()}°", style = MaterialTheme.typography.labelMedium)
                Slider(hsv.hue, { setHsv(hsv.copy(hue = it)) }, valueRange = 0f..360f)
                Text("Saturación ${(hsv.saturation * 100).roundToInt()} %", style = MaterialTheme.typography.labelMedium)
                Slider(hsv.saturation, { setHsv(hsv.copy(saturation = it)) })
                Text("Brillo ${(hsv.value * 100).roundToInt()} %", style = MaterialTheme.typography.labelMedium)
                Slider(hsv.value, { setHsv(hsv.copy(value = it)) })
                Text("Opacidad ${(hsv.alpha * 100 / 255)} %", style = MaterialTheme.typography.labelMedium)
                Slider(hsv.alpha.toFloat(), { setHsv(hsv.copy(alpha = it.roundToInt())) }, valueRange = 0f..255f)
                OutlinedTextField(
                    value = hex,
                    onValueChange = { text ->
                        hex = text
                        Argb.parseOrNull(text)?.let { hsv = it.toHsv() }
                    },
                    label = { Text("Código (#AARRGGBB o #RRGGBB)") },
                    isError = Argb.parseOrNull(hex) == null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(color) }) { Text("Aplicar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
