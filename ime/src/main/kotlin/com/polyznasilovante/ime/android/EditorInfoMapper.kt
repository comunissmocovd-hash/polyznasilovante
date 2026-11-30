package com.polyznasilovante.ime.android

import android.text.InputType
import android.view.inputmethod.EditorInfo
import com.polyznasilovante.ime.engine.EditorContext
import com.polyznasilovante.ime.engine.EnterAction
import com.polyznasilovante.ime.engine.FieldKind

/** Traduce el `EditorInfo` de Android al modelo puro del motor. Acepta `null`. */
fun EditorInfo?.toEditorContext(): EditorContext {
    val info = this ?: return EditorContext.Default
    val type = info.inputType
    val inputClass = type and InputType.TYPE_MASK_CLASS
    val variation = type and InputType.TYPE_MASK_VARIATION

    val kind = when (inputClass) {
        InputType.TYPE_CLASS_NUMBER ->
            if (variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD) FieldKind.PASSWORD else FieldKind.NUMBER
        InputType.TYPE_CLASS_PHONE -> FieldKind.PHONE
        InputType.TYPE_CLASS_DATETIME -> FieldKind.DATETIME
        InputType.TYPE_CLASS_TEXT -> when (variation) {
            InputType.TYPE_TEXT_VARIATION_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
            -> FieldKind.PASSWORD
            InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
            InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS,
            -> FieldKind.EMAIL
            InputType.TYPE_TEXT_VARIATION_URI -> FieldKind.URI
            else -> FieldKind.TEXT
        }
        else -> FieldKind.TEXT
    }

    val options = info.imeOptions
    val actionId = options and EditorInfo.IME_MASK_ACTION
    val noEnterAction = options and EditorInfo.IME_FLAG_NO_ENTER_ACTION != 0
    val enter = if (noEnterAction) {
        EnterAction.NEWLINE
    } else {
        when (actionId) {
            EditorInfo.IME_ACTION_GO -> EnterAction.GO
            EditorInfo.IME_ACTION_SEARCH -> EnterAction.SEARCH
            EditorInfo.IME_ACTION_SEND -> EnterAction.SEND
            EditorInfo.IME_ACTION_NEXT -> EnterAction.NEXT
            EditorInfo.IME_ACTION_PREVIOUS -> EnterAction.PREVIOUS
            EditorInfo.IME_ACTION_DONE -> EnterAction.DONE
            else -> EnterAction.NEWLINE
        }
    }

    return EditorContext(
        packageName = info.packageName?.takeIf { it.isNotBlank() },
        kind = kind,
        enterAction = enter,
        actionId = if (enter == EnterAction.NEWLINE) 0 else actionId,
        multiLine = inputClass == InputType.TYPE_CLASS_TEXT && type and InputType.TYPE_TEXT_FLAG_MULTI_LINE != 0,
        incognito = options and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING != 0,
    )
}
