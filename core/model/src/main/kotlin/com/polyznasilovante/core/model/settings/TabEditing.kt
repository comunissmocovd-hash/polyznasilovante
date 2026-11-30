package com.polyznasilovante.core.model.settings

import com.polyznasilovante.core.model.script.Script
import com.polyznasilovante.core.model.tab.KeyboardTab

/** Operaciones del editor de pestañas. Siempre devuelven ajustes saneados. */
object TabEditing {

    /** Mueve [tab] una posición (−1 arriba/izquierda, +1 abajo/derecha). */
    fun move(settings: KeyboardSettings, tab: KeyboardTab, delta: Int): KeyboardSettings {
        val order = settings.sanitized().tabOrder.toMutableList()
        val from = order.indexOf(tab)
        if (from < 0) return settings.sanitized()
        val to = (from + delta).coerceIn(0, order.lastIndex)
        order.add(to, order.removeAt(from))
        return settings.copy(tabOrder = order).sanitized()
    }

    /** Muestra u oculta una pestaña. Nunca deja el teclado sin pestañas de letras. */
    fun setVisible(settings: KeyboardSettings, tab: KeyboardTab, visible: Boolean): KeyboardSettings {
        val hidden = if (visible) settings.hiddenTabs - tab else settings.hiddenTabs + tab
        val wouldHaveLetters = settings.tabOrder.filterNot { it in hidden }.any { it.isLetters }
        return if (!wouldHaveLetters) settings.sanitized() else settings.copy(hiddenTabs = hidden).sanitized()
    }

    /** Activa o quita un alfabeto del modo Políglota (siempre queda al menos uno). */
    fun setPolyglotMember(settings: KeyboardSettings, script: Script, member: Boolean): KeyboardSettings {
        if (!script.inPolyglot) return settings.sanitized()
        val current = settings.polyglotScripts
        val next = if (member) {
            Script.polyglotMembers.filter { it in current || it == script }
        } else {
            current - script
        }
        return if (next.isEmpty()) settings.sanitized() else settings.copy(polyglotScripts = next).sanitized()
    }

    fun resetTabs(settings: KeyboardSettings): KeyboardSettings =
        settings.copy(tabOrder = KeyboardTab.entries.toList(), hiddenTabs = emptySet(), polyglotScripts = Script.polyglotMembers)
}
