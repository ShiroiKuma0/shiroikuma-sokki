package com.xnotes.settings

import com.xnotes.core.model.Rgba
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The 白い熊 速記 UI page's rules that can be held to by a test rather than by eye (fork). */
class SokkiUiTest {

    @Test
    fun `app language is the first section of the default order`() {
        assertEquals(UiSection.LANGUAGE, UiSection.entries.first())
        assertEquals(UiSection.entries.toList(), UiSection.ordered(emptyList()))
    }

    @Test
    fun `no two neighbouring sections share a colour in the default order`() {
        UiSection.entries.zipWithNext().forEach { (a, b) ->
            assertNotEquals("${a.key} and ${b.key} are neighbours of one colour", a.kind, b.kind)
        }
    }

    @Test
    fun `rose marks one section at most`() {
        assertTrue(UiSection.entries.count { it.kind == SectionKind.FLASH } <= 1)
    }

    @Test
    fun `a stored order is kept and a section it does not name joins it`() {
        val stored = listOf("menus", "export", "gone")
        val ordered = UiSection.ordered(stored)
        assertEquals(UiSection.entries.size, ordered.size)
        // Nothing dragged "App language" anywhere yet, so it takes first place.
        assertEquals(UiSection.LANGUAGE, ordered[0])
        assertEquals(listOf(UiSection.MENUS, UiSection.EXPORT), ordered.subList(1, 3))
        // Dragged somewhere, it stays there.
        assertEquals(UiSection.MENUS, UiSection.ordered(listOf("menus", "language"))[0])
    }

    @Test
    fun `a role follows its default until it is set and survives the round trip`() {
        val ui = SokkiUi()
        assertEquals(ui.accent, ui.role(SokkiRole.BUTTON_FRAME))
        val blue = Rgba(0, 0, 255, 255)
        // An untouched role follows the colour it derives from.
        assertEquals(blue, ui.copy(accent = blue).role(SokkiRole.BUTTON_FRAME))

        val red = Rgba(200, 10, 10, 255)
        val edited = ui.withRole(SokkiRole.BUTTON_FRAME, red)
            .copy(sectionOrder = listOf("menus", "language"), sectionsOpen = setOf("text"))
        val back = SokkiUi.fromJson(edited.toJson())
        assertEquals(red, back.role(SokkiRole.BUTTON_FRAME))
        assertEquals(listOf("menus", "language"), back.sectionOrder)
        assertEquals(setOf("text"), back.sectionsOpen)
        // Set back to its default, the override is dropped rather than pinned.
        assertTrue(edited.withRole(SokkiRole.BUTTON_FRAME, null).roles.isEmpty())
    }

    @Test
    fun `the switch that is off defaults to the opaque dim yellow`() {
        assertEquals(Rgba(0x8C, 0x8C, 0x00, 255), SokkiUi().role(SokkiRole.SWITCH_OFF))
    }

    @Test
    fun `every role has a key of its own and resetting all colours clears them`() {
        assertEquals(SokkiRole.entries.size, SokkiRole.entries.map { it.key }.toSet().size)
        val ui = SokkiUi().withRole(SokkiRole.MENU_LABEL, Rgba(1, 2, 3, 255)).copy(bg = Rgba(9, 9, 9, 255))
        assertEquals(SokkiUi(), ui.withDefaultColours())
    }

    @Test
    fun `a block from before the roles moves to the settled row padding`() {
        val old = SokkiUi(rowPaddingDp = 4).toJson().apply { remove("roles") }
        assertEquals(2, SokkiUi.fromJson(old).rowPaddingDp)
        assertEquals(4, SokkiUi.fromJson(SokkiUi(rowPaddingDp = 4).toJson()).rowPaddingDp)
    }

    @Test
    fun `a surface of upstream reads the app's palette until one of its roles is set`() {
        val ui = SokkiUi()
        val base = ui.applyTo(com.xnotes.ui.theme.Palette.DEFAULT)
        for (chrome in Chrome.entries) assertEquals("$chrome", base, ui.paletteFor(chrome, base))
        val blue = Rgba(0, 0, 255, 255)
        val bars = ui.withRole(SokkiRole.BAR_GROUND, blue).paletteFor(Chrome.BARS, base)
        assertEquals(blue, bars.panel)
        // Only that surface moves: the explorer still stands on the foundation.
        assertEquals(base, ui.withRole(SokkiRole.BAR_GROUND, blue).paletteFor(Chrome.LISTS, base))
        assertEquals(base, SokkiUi(enabled = false).withRole(SokkiRole.BAR_GROUND, blue).paletteFor(Chrome.BARS, base))
    }

    @Test
    fun `every group of roles is listed in one run within its section`() {
        for (section in UiSection.entries) {
            val groups = SokkiRole.of(section).map { it.group }
            val runs = groups.filterIndexed { i, g -> i == 0 || groups[i - 1] != g }
            assertEquals("${section.key}: a group is split", runs.size, runs.toSet().size)
        }
    }
}
