package com.polyznasilovante.ime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.polyznasilovante.core.designsystem.LocalKeyFontFamily
import com.polyznasilovante.core.designsystem.LocalKeyboardPalette
import com.polyznasilovante.core.model.layout.ActionKey
import com.polyznasilovante.core.model.layout.KeyAction

private val HEADER_HEIGHT = 36.dp

@Composable
fun ClipboardPanel(
    content: PanelContent.Clipboard,
    state: ImeUiState,
    actions: KeyboardActions,
    popups: PopupController,
    feedback: KeyFeedback,
    keyHeight: Dp,
) {
    val palette = LocalKeyboardPalette.current
    val listHeight = (keyHeight * 3 - HEADER_HEIGHT).coerceAtLeast(keyHeight)
    val unpinned = content.items.count { !it.pinned }

    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(HEADER_HEIGHT).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Portapapeles · ${content.items.size}",
                color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (unpinned > 0) {
                Text(
                    "Borrar no fijados",
                    color = palette.accentKey,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .semantics { role = Role.Button }
                        .clickable { actions.onClipClearUnpinned() }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }

        Box(Modifier.fillMaxWidth().height(listHeight)) {
            when {
                content.items.isEmpty() -> EmptyMessage(
                    if (content.historyEnabled) {
                        "Copia algo en cualquier app y aparecerá aquí.\nLo copiado en campos de contraseña no se guarda."
                    } else {
                        "El historial del portapapeles está desactivado.\nActívalo en los ajustes de Polyznasilovante."
                    },
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(content.items, key = { it.id }) { item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.key)
                                .semantics {
                                    contentDescription = "Pegar: ${item.preview(60)}"
                                    role = Role.Button
                                }
                                .clickable {
                                    feedback.perform(FeedbackKind.STANDARD, state.settings)
                                    actions.onClipPaste(item.text)
                                }
                                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                        ) {
                            Text(
                                text = item.preview(160),
                                color = palette.label,
                                fontFamily = LocalKeyFontFamily.current,
                                fontSize = 14.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            SmallIconButton(
                                description = if (item.pinned) "Desfijar" else "Fijar",
                                onClick = { actions.onClipPin(item.id, !item.pinned) },
                            ) {
                                Icon(
                                    if (item.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = null,
                                    tint = if (item.pinned) palette.accentKey else palette.functionLabel,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            SmallIconButton(description = "Eliminar", onClick = { actions.onClipDelete(item.id) }) {
                                Icon(Icons.Outlined.Delete, null, tint = palette.functionLabel, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }

        PanelKeyRow(
            keys = listOf(
                ActionKey(KeyAction.TAB_LETTERS, label = "ABC", width = 1.5f),
                ActionKey(KeyAction.SPACE, width = 5f),
                ActionKey(KeyAction.BACKSPACE, width = 1.5f),
                ActionKey(KeyAction.ENTER, width = 1.5f),
            ),
            state = state, actions = actions, popups = popups, feedback = feedback, keyHeight = keyHeight,
        )
    }
}

@Composable
private fun SmallIconButton(description: String, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .semantics {
                contentDescription = description
                role = Role.Button
            }
            .clickable(onClick = onClick),
    ) { icon() }
}

@Composable
private fun EmptyMessage(text: String) {
    val palette = LocalKeyboardPalette.current
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text, color = palette.hint, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}
