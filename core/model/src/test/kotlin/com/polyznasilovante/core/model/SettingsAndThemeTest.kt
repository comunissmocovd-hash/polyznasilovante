package com.polyznasilovante.core.model

import com.polyznasilovante.core.model.emoji.EmojiCategory
import com.polyznasilovante.core.model.emoji.EmojiEntry
import com.polyznasilovante.core.model.emoji.SkinTone
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.result.outcomeOf
import com.polyznasilovante.core.model.result.sequence
import com.polyznasilovante.core.model.script.Script
import com.polyznasilovante.core.model.serialization.PolyJson
import com.polyznasilovante.core.model.settings.KeyboardSettings
import com.polyznasilovante.core.model.state.UiState
import com.polyznasilovante.core.model.state.toUiState
import com.polyznasilovante.core.model.tab.KeyboardTab
import com.polyznasilovante.core.model.theme.Argb
import com.polyznasilovante.core.model.theme.BuiltInThemes
import com.polyznasilovante.core.model.theme.KeyboardTheme
import com.polyznasilovante.core.model.theme.contrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsAndThemeTest {

    @Test
    fun sanitizeClampsAndCompletesTabs() {
        val messy = KeyboardSettings(
            keyHeightPortraitDp = 500,
            keyGapDp = -3f,
            longPressDelayMs = 1,
            tabOrder = listOf(KeyboardTab.EMOJI, KeyboardTab.EMOJI),
            hiddenTabs = KeyboardTab.entries.toSet(),
            polyglotScripts = listOf(Script.ARABIC),
            themeId = " ",
        ).sanitized()

        assertEquals(KeyboardSettings.KEY_HEIGHT_RANGE.last, messy.keyHeightPortraitDp)
        assertEquals(0f, messy.keyGapDp)
        assertEquals(150, messy.longPressDelayMs)
        assertEquals(KeyboardTab.entries.size, messy.tabOrder.size)
        assertEquals(KeyboardTab.EMOJI, messy.tabOrder.first())
        assertTrue(messy.visibleTabs.any { it.isLetters })
        assertEquals(Script.polyglotMembers, messy.polyglotScripts)
        assertEquals(KeyboardSettings.DEFAULT_THEME_ID, messy.themeId)
    }

    @Test
    fun perAppMemoryIsToggleableAndSurvivesSerialization() {
        val off = KeyboardSettings(perAppMemoryEnabled = false)
        val json = (PolyJson.encode(KeyboardSettings.serializer(), off) as Outcome.Success).value
        val back = (PolyJson.decode(KeyboardSettings.serializer(), json, "settings") as Outcome.Success).value
        assertFalse(back.perAppMemoryEnabled)
        assertTrue(KeyboardSettings().perAppMemoryEnabled)
    }

    @Test
    fun oldSettingsJsonUsesDefaultsForMissingAndUnknownValues() {
        val legacy = """{"keyGapDp": 6.0, "diacriticMode": "DOES_NOT_EXIST", "removedOption": true}"""
        val parsed = (PolyJson.decode(KeyboardSettings.serializer(), legacy, "settings") as Outcome.Success).value
        assertEquals(6f, parsed.keyGapDp)
        assertEquals(KeyboardSettings().diacriticMode, parsed.diacriticMode)
    }

    @Test
    fun argbParsing() {
        assertEquals(0xFF112233L, Argb.parseOrNull("#112233")?.packed)
        assertEquals(0x80112233L, Argb.parseOrNull("80112233")?.packed)
        assertNull(Argb.parseOrNull("#12345"))
        assertNull(Argb.parseOrNull("-12345"))
        assertNull(Argb.parseOrNull("#GGGGGG"))
        assertEquals("#FF112233", Argb(0xFF112233L).toHex())
        assertEquals(0x33, Argb(0xFF112233L).withAlpha(0x33).alpha)
    }

    @Test
    fun builtInThemesRoundTripAndAreReadable() {
        assertEquals(BuiltInThemes.all.size, BuiltInThemes.all.map { it.id }.toSet().size)
        for (theme in BuiltInThemes.all) {
            val json = (PolyJson.encode(KeyboardTheme.serializer(), theme, pretty = true) as Outcome.Success).value
            val back = (PolyJson.decode(KeyboardTheme.serializer(), json, theme.id) as Outcome.Success).value
            assertEquals(theme, back)
            assertTrue("${theme.id}: ${theme.contrastWarnings()}", theme.contrastWarnings().isEmpty())
        }
        assertEquals(21.0, contrastRatio(Argb(0xFF000000), Argb(0xFFFFFFFF)), 0.01)
    }

    @Test
    fun themeWithBadColorIsParseError() {
        val json = """{"id":"x","name":"x","colors":{"background":"nope"}}"""
        val result = PolyJson.decode(KeyboardTheme.serializer(), json, "tema.json")
        assertTrue((result as Outcome.Failure).error is AppError.Parse)
    }

    @Test
    fun emojiSkinTones() {
        val wave = EmojiEntry(
            value = "👋", name = "waving hand", category = EmojiCategory.PEOPLE, version = 0.6f,
            skinVariants = listOf("👋🏻", "👋🏼", "👋🏽", "👋🏾", "👋🏿"),
        )
        assertEquals("👋🏽", wave.withTone(SkinTone.MEDIUM))
        assertEquals("👋", wave.withTone(SkinTone.NONE))
        val meteor = EmojiEntry(value = "☄", name = "x", category = EmojiCategory.TRAVEL, version = 18f)
        assertEquals("☄", meteor.withTone(SkinTone.DARK))
    }

    @Test
    fun outcomeAndUiStateHelpers() {
        val failing = outcomeOf<Int> { error("boom") }
        assertTrue((failing as Outcome.Failure).error is AppError.Unexpected)
        assertEquals(UiState.Empty, Outcome.Success(emptyList<Int>()).toUiState())
        assertEquals(UiState.Success(listOf(1)), Outcome.Success(listOf(1)).toUiState())
        assertTrue(failing.toUiState() is UiState.Error)
        val nothing: String? = null
        assertEquals(UiState.Empty, nothing.toUiState())
        val all = listOf(Outcome.Success(1), Outcome.Failure(AppError.Io("x")), Outcome.Success(3)).sequence()
        assertEquals(AppError.Io("x"), (all as Outcome.Failure).error)
    }
}
