package com.polyznasilovante.core.model

import com.polyznasilovante.core.model.script.Script
import com.polyznasilovante.core.model.settings.KeyboardSettings
import com.polyznasilovante.core.model.settings.TabEditing
import com.polyznasilovante.core.model.tab.KeyboardTab
import com.polyznasilovante.core.model.theme.Argb
import com.polyznasilovante.core.model.theme.BuiltInThemes
import com.polyznasilovante.core.model.theme.ColorRole
import com.polyznasilovante.core.model.theme.Hsv
import com.polyznasilovante.core.model.theme.duplicate
import com.polyznasilovante.core.model.theme.fixContrast
import com.polyznasilovante.core.model.theme.get
import com.polyznasilovante.core.model.theme.toArgb
import com.polyznasilovante.core.model.theme.toHsv
import com.polyznasilovante.core.model.theme.with
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalizationTest {

    @Test
    fun everyColorRoleCanBeReadAndWritten() {
        val colors = BuiltInThemes.Paper.colors
        for (role in ColorRole.entries) {
            val changed = colors.with(role, Argb(0xFF123456))
            assertEquals(role.name, Argb(0xFF123456), changed.get(role))
            // Solo cambia ese rol.
            assertEquals(ColorRole.entries.count { changed.get(it) != colors.get(it) }, 1)
        }
    }

    @Test
    fun fixContrastRepairsUnreadableLabels() {
        val bad = BuiltInThemes.Midnight.copy(colors = BuiltInThemes.Midnight.colors.with(ColorRole.LABEL, Argb(0xFF1C2136)))
        assertTrue(bad.contrastWarnings().isNotEmpty())
        assertTrue(bad.fixContrast().contrastWarnings().isEmpty())
    }

    @Test
    fun duplicateIsEditable() {
        val copy = BuiltInThemes.Dynamic.duplicate()
        assertFalse(copy.isBuiltIn)
        assertFalse(copy.useDynamicColor)
        assertEquals("", copy.id)
    }

    @Test
    fun hsvRoundTrip() {
        for (hex in listOf(0xFF000000, 0xFFFFFFFF, 0xFFE0B54A, 0xFF7AA2F7, 0xFF8B2E1F, 0x80336699)) {
            val color = Argb(hex)
            val back = color.toHsv().toArgb()
            assertTrue("${color.toHex()} → ${back.toHex()}", kotlin.math.abs(back.red - color.red) <= 1 && kotlin.math.abs(back.green - color.green) <= 1 && kotlin.math.abs(back.blue - color.blue) <= 1 && back.alpha == color.alpha)
        }
        assertEquals("#FFFF0000", Hsv(0f, 1f, 1f).toArgb().toHex())
    }

    @Test
    fun tabEditingKeepsAtLeastOneLettersTab() {
        var s = KeyboardSettings()
        s = TabEditing.move(s, KeyboardTab.EMOJI, -100)
        assertEquals(KeyboardTab.EMOJI, s.tabOrder.first())
        for (tab in KeyboardTab.entries) s = TabEditing.setVisible(s, tab, false)
        assertTrue(s.visibleTabs.any { it.isLetters })
        s = TabEditing.setVisible(s, KeyboardTab.GREEK, true)
        assertTrue(KeyboardTab.GREEK in s.visibleTabs)
        assertEquals(KeyboardSettings().tabOrder, TabEditing.resetTabs(s).tabOrder)
    }

    @Test
    fun polyglotMembersKeepCanonicalOrderAndNeverEmpty() {
        var s = KeyboardSettings(polyglotScripts = listOf(Script.GREEK))
        s = TabEditing.setPolyglotMember(s, Script.LATIN, true)
        assertEquals(listOf(Script.LATIN, Script.GREEK), s.polyglotScripts)
        s = TabEditing.setPolyglotMember(s, Script.LATIN, false)
        s = TabEditing.setPolyglotMember(s, Script.GREEK, false)
        assertEquals(listOf(Script.GREEK), s.polyglotScripts)
        assertEquals(listOf(Script.GREEK), TabEditing.setPolyglotMember(s, Script.ARABIC, true).polyglotScripts)
    }

    @Test
    fun floatingSettingsAreClamped() {
        val s = KeyboardSettings(floatingWidthPercent = 10, floatingOffsetX = Float.NaN, floatingBottomDp = 9999).sanitized()
        assertEquals(50, s.floatingWidthPercent)
        assertEquals(0.5f, s.floatingOffsetX)
        assertEquals(KeyboardSettings.FLOATING_MAX_BOTTOM_DP, s.floatingBottomDp)
    }
}
