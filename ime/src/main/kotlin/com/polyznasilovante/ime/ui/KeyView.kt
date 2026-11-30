package com.polyznasilovante.ime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.polyznasilovante.core.designsystem.LocalKeyboardPalette
import com.polyznasilovante.core.designsystem.LocalKeyFontFamily
import com.polyznasilovante.core.model.layout.ActionKey
import com.polyznasilovante.core.model.layout.CharKey
import com.polyznasilovante.core.model.layout.KeyAction
import com.polyznasilovante.core.model.layout.KeySpec
import com.polyznasilovante.core.model.layout.ShiftState
import com.polyznasilovante.core.model.layout.SpacerKey
import com.polyznasilovante.core.model.layout.resolveHint
import com.polyznasilovante.core.model.layout.resolveLabel
import com.polyznasilovante.core.model.layout.resolvePopup
import com.polyznasilovante.core.model.layout.resolveText
import com.polyznasilovante.core.model.script.Script
import com.polyznasilovante.core.model.settings.KeyboardSettings
import com.polyznasilovante.core.model.theme.KeyShape
import com.polyznasilovante.core.model.theme.KeyboardTheme
import com.polyznasilovante.ime.engine.EnterAction

/** Datos comunes a todas las teclas de una cuadrícula. */
data class KeyContext(
    val shift: ShiftState,
    val script: Script?,
    val settings: KeyboardSettings,
    val theme: KeyboardTheme,
    val enterAction: EnterAction,
    val spaceLabel: String,
)

@Composable
fun KeyView(
    spec: KeySpec,
    context: KeyContext,
    popups: PopupController,
    actions: KeyboardActions,
    feedback: KeyFeedback,
    modifier: Modifier = Modifier,
) {
    when (spec) {
        is SpacerKey -> Spacer(modifier)
        is CharKey -> CharKeyView(spec, context, popups, actions, feedback, modifier)
        is ActionKey -> ActionKeyView(spec, context, popups, actions, feedback, modifier)
    }
}

@Composable
private fun CharKeyView(
    key: CharKey,
    context: KeyContext,
    popups: PopupController,
    actions: KeyboardActions,
    feedback: KeyFeedback,
    modifier: Modifier,
) {
    val label = key.resolveLabel(context.shift, context.script)
    val hint = if (context.settings.showHints) key.resolveHint()?.takeIf { it.isNotBlank() } else null
    var bounds by remember { mutableStateOf(Rect.Zero) }
    var pressed by remember { mutableStateOf(false) }
    val minCell = with(LocalDensity.current) { 40.dp.toPx() }

    val latestKey by rememberUpdatedState(key)
    val latestContext by rememberUpdatedState(context)
    val handler = remember(popups, actions, feedback) {
        object : KeyGestureHandler {
            override fun onDown() {
                pressed = true
                feedback.perform(FeedbackKind.STANDARD, latestContext.settings)
                if (latestContext.settings.showKeyPreview) {
                    popups.showPreview(latestKey.resolveLabel(latestContext.shift, latestContext.script), bounds)
                }
            }

            override fun onTap() = actions.onText(latestKey.resolveText(latestContext.shift, latestContext.script))

            override fun onLongPress(position: Offset) {
                val variants = latestKey.resolvePopup(latestContext.shift, latestContext.script)
                popups.open(variants, bounds, bounds.topLeft + position, minCell)
            }

            override fun onLongDrag(position: Offset) = popups.moveTo(bounds.topLeft + position)

            override fun onLongRelease() {
                val chosen = popups.close()
                actions.onText(chosen ?: latestKey.resolveText(latestContext.shift, latestContext.script))
            }

            override fun onEnd() {
                pressed = false
                popups.hidePreview()
                // Gesto cancelado con la rejilla abierta: se cierra sin escribir.
                if (popups.popup != null) popups.close()
            }
        }
    }

    KeySurface(
        pressed = pressed,
        kind = SurfaceKind.CHAR,
        context = context,
        description = key.text,
        modifier = modifier
            .onGloballyPositioned { bounds = it.boundsInRoot() }
            .keyGestures(context.settings.longPressDelayMs.toLong(), GestureMode.TAP, handler),
    ) {
        val palette = LocalKeyboardPalette.current
        val font = LocalKeyFontFamily.current
        val scale = context.settings.labelScale
        Text(
            text = label,
            color = palette.label,
            fontFamily = font,
            fontSize = (if (label.length > 2) 15 else 21).sp * scale,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.align(Alignment.Center),
        )
        if (hint != null) {
            Text(
                text = hint,
                color = palette.hint,
                fontFamily = font,
                fontSize = 10.sp * scale,
                maxLines = 1,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 2.dp, end = 5.dp),
            )
        }
    }
}

@Composable
private fun ActionKeyView(
    key: ActionKey,
    context: KeyContext,
    popups: PopupController,
    actions: KeyboardActions,
    feedback: KeyFeedback,
    modifier: Modifier,
) {
    var pressed by remember { mutableStateOf(false) }
    val latestContext by rememberUpdatedState(context)
    val action = key.action
    val mode = when (action) {
        KeyAction.BACKSPACE -> GestureMode.REPEAT
        KeyAction.SPACE -> GestureMode.CURSOR
        else -> GestureMode.TAP
    }
    val feedbackKind = when (action) {
        KeyAction.BACKSPACE -> FeedbackKind.DELETE
        KeyAction.SPACE -> FeedbackKind.SPACE
        KeyAction.ENTER -> FeedbackKind.RETURN
        else -> FeedbackKind.STANDARD
    }

    val handler = remember(action, actions, feedback) {
        object : KeyGestureHandler {
            override fun onDown() {
                pressed = true
                popups.hidePreview()
                feedback.perform(feedbackKind, latestContext.settings)
            }

            override fun onTap() = actions.onAction(action)
            override fun onRepeat() = actions.onAction(action)
            override fun onSwipeLeft() = actions.onDeleteWord()
            override fun onCursor(steps: Int) = actions.onCursorSteps(steps)

            override fun onLongPress(position: Offset) {
                when (action) {
                    KeyAction.SPACE -> actions.onSpaceLongPress()
                    KeyAction.TAB_EMOJI -> actions.onAction(KeyAction.TAB_DIACRITICS)
                    else -> Unit
                }
            }

            override fun onLongRelease() {
                // Mantener pulsada una tecla de función equivale a pulsarla.
                if (action != KeyAction.SPACE && action != KeyAction.TAB_EMOJI) actions.onAction(action)
            }

            override fun onEnd() {
                pressed = false
            }
        }
    }

    val shiftActive = action == KeyAction.SHIFT && context.shift.isActive
    val kind = when {
        action == KeyAction.ENTER || shiftActive -> SurfaceKind.ACCENT
        action == KeyAction.SPACE -> SurfaceKind.CHAR
        else -> SurfaceKind.FUNCTION
    }

    KeySurface(
        pressed = pressed,
        kind = kind,
        context = context,
        description = describe(action, context),
        modifier = modifier.keyGestures(context.settings.longPressDelayMs.toLong(), mode, handler),
    ) {
        val palette = LocalKeyboardPalette.current
        val color = when (kind) {
            SurfaceKind.ACCENT -> palette.accentLabel
            SurfaceKind.CHAR -> palette.hint
            SurfaceKind.FUNCTION -> palette.functionLabel
        }
        val icon = iconFor(action, context.enterAction)
        val text = key.label ?: textFor(action, context)
        Box(Modifier.align(Alignment.Center)) {
            if (icon != null && key.label == null) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
            } else {
                Text(
                    text = text,
                    color = color,
                    fontFamily = LocalKeyFontFamily.current,
                    fontSize = (if (action == KeyAction.SPACE) 13 else 15).sp * context.settings.labelScale,
                    fontWeight = if (action == KeyAction.SHIFT) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}

enum class SurfaceKind { CHAR, FUNCTION, ACCENT }

/** Fondo, forma, sombra y borde de una tecla según el tema. */
@Composable
private fun KeySurface(
    pressed: Boolean,
    kind: SurfaceKind,
    context: KeyContext,
    description: String,
    modifier: Modifier,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val palette = LocalKeyboardPalette.current
    val theme = context.theme
    val gap: Dp = (context.settings.keyGapDp / 2f).dp
    val shape: Shape = when (theme.keyShape) {
        KeyShape.ROUNDED -> RoundedCornerShape(context.settings.keyCornerRadiusDp.dp)
        KeyShape.PILL -> RoundedCornerShape(percent = 50)
        KeyShape.SQUARE, KeyShape.FLAT -> RectangleShape
    }
    val base = when (kind) {
        SurfaceKind.CHAR -> palette.key
        SurfaceKind.FUNCTION -> palette.functionKey
        SurfaceKind.ACCENT -> palette.accentKey
    }
    val fill = if (pressed) palette.keyPressed else base
    val elevation = if (theme.keyShadows && theme.keyShape != KeyShape.FLAT && !pressed) 1.dp else 0.dp

    Box(
        modifier = modifier
            .padding(gap)
            .fillMaxSize()
            .semantics {
                contentDescription = description
                role = Role.Button
            }
            .shadow(elevation, shape, clip = false)
            .clip(shape)
            .background(fill)
            .then(if (theme.keyBorders) Modifier.border(1.dp, palette.border, shape) else Modifier),
        content = content,
    )
}

private fun iconFor(action: KeyAction, enter: EnterAction): ImageVector? = when (action) {
    KeyAction.BACKSPACE -> Icons.AutoMirrored.Outlined.Backspace
    KeyAction.ENTER -> when (enter) {
        EnterAction.NEWLINE -> Icons.AutoMirrored.Filled.KeyboardReturn
        EnterAction.SEARCH -> Icons.Filled.Search
        EnterAction.SEND -> Icons.AutoMirrored.Filled.Send
        EnterAction.GO, EnterAction.NEXT -> Icons.AutoMirrored.Filled.ArrowForward
        EnterAction.PREVIOUS -> Icons.AutoMirrored.Filled.ArrowBack
        EnterAction.DONE -> Icons.Filled.Done
    }
    KeyAction.SWITCH_IME -> Icons.Filled.Language
    KeyAction.OPEN_SETTINGS -> Icons.Filled.Settings
    KeyAction.HIDE_KEYBOARD -> Icons.Filled.KeyboardHide
    else -> null
}

private fun textFor(action: KeyAction, context: KeyContext): String = when (action) {
    KeyAction.SHIFT -> if (context.shift == ShiftState.LOCKED) "⇪" else "⇧"
    KeyAction.SPACE -> context.spaceLabel
    KeyAction.TAB_LETTERS -> "ABC"
    KeyAction.TAB_NUMBERS -> "?123"
    KeyAction.TAB_SYMBOLS -> "∑€"
    KeyAction.TAB_EMOJI -> "☺"
    KeyAction.TAB_DIACRITICS -> "◌́"
    KeyAction.TAB_CLIPBOARD -> "📋"
    KeyAction.CURSOR_LEFT -> "◀"
    KeyAction.CURSOR_RIGHT -> "▶"
    KeyAction.NEXT_SCRIPT -> "⊕"
    KeyAction.DEAD_KEY_TOGGLE -> "◌̂"
    KeyAction.ZERO_WIDTH_JOINER -> "ZWJ"
    KeyAction.ZERO_WIDTH_NON_JOINER -> "ZWNJ"
    else -> ""
}

private fun describe(action: KeyAction, context: KeyContext): String = when (action) {
    KeyAction.SHIFT -> when (context.shift) {
        ShiftState.OFF -> "Mayúsculas"
        ShiftState.ONCE -> "Mayúsculas activadas"
        ShiftState.LOCKED -> "Bloqueo de mayúsculas"
    }
    KeyAction.BACKSPACE -> "Borrar"
    KeyAction.ENTER -> "Intro"
    KeyAction.SPACE -> "Espacio"
    KeyAction.TAB_LETTERS -> "Letras"
    KeyAction.TAB_NUMBERS -> "Números"
    KeyAction.TAB_EMOJI -> "Emoji"
    KeyAction.SWITCH_IME -> "Cambiar de teclado"
    KeyAction.NEXT_SCRIPT -> "Siguiente alfabeto"
    KeyAction.DEAD_KEY_TOGGLE -> "Cambiar modo de diacríticos"
    KeyAction.TAB_DIACRITICS -> "Diacríticos"
    else -> action.name.lowercase().replace('_', ' ')
}
