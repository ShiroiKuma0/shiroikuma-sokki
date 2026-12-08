package com.xnotes.settings

import com.xnotes.core.model.Rgba
import com.xnotes.ui.theme.Palette
import org.json.JSONObject

/**
 * The 白い熊 速記 UI theme — every chrome attribute the "白い熊 速記 UI" page exposes, in one
 * settable, persisted, exportable block.
 *
 * The house look is the DEFAULT, not an option layered on one: black surfaces, yellow text, yellow
 * borders. Every field below therefore carries a concrete black-yellow value rather than a null
 * "inherit", which is what makes the whole look editable from the page — a row can always show what
 * it is set to, and [ColorSlot.default] is what its reset returns it to.
 *
 * [enabled] is the one escape hatch: off, the app falls back to upstream's accent-derived or
 * Material You chrome, so the fork's look can be compared against stock without losing the edits.
 */
data class SokkiUi(
    val enabled: Boolean = true,

    // ---- colours -------------------------------------------------------------------------------
    val bg: Rgba = ColorSlot.BG.default,
    val panel: Rgba = ColorSlot.PANEL.default,
    val paper: Rgba = ColorSlot.PAPER.default,
    val paperBorder: Rgba = ColorSlot.PAPER_BORDER.default,
    val accent: Rgba = ColorSlot.ACCENT.default,
    val border: Rgba = ColorSlot.BORDER.default,
    val text: Rgba = ColorSlot.TEXT.default,
    val textDim: Rgba = ColorSlot.TEXT_DIM.default,
    val surface: Rgba = ColorSlot.SURFACE.default,
    val surfaceHi: Rgba = ColorSlot.SURFACE_HI.default,
    val menuBg: Rgba = ColorSlot.MENU_BG.default,

    // ---- typography ----------------------------------------------------------------------------
    /** File name of the chosen font inside the app's font store, or "" for the system default. */
    val fontFile: String = "",
    /** Base UI text size in sp. Rows scale off this, so it moves the whole page together. */
    val fontSizeSp: Int = 15,
    /** 100..900, in the usual hundreds. */
    val fontWeight: Int = 400,

    // ---- shape & metrics -----------------------------------------------------------------------
    /** Border thickness in dp. 0 removes borders entirely. */
    val borderWidthDp: Int = 1,
    /** Corner radius in dp. 0 is fully square. */
    val cornerRadiusDp: Int = 8,
    /** Icon edge length in dp. */
    val iconSizeDp: Int = 22,
    /** Vertical padding inside a settings row in dp — the page's density control. */
    val rowPaddingDp: Int = 2,

    // ---- item roles & the page's own arrangement -----------------------------------------------
    /** Overrides of [SokkiRole] defaults, by role key. A role that is not here follows its default. */
    val roles: Map<String, Rgba> = emptyMap(),
    /** The UI page's sections as dragged, by [UiSection.key]; empty is the default order. */
    val sectionOrder: List<String> = emptyList(),
    /** The sections that are unfolded; every section starts folded. */
    val sectionsOpen: Set<String> = emptySet(),
) {
    /** The colour of an item: its override when one is set, else the default it derives. */
    fun role(r: SokkiRole): Rgba = roles[r.key] ?: r.default(this)

    /** Sets [r], or with null hands it back to its default. */
    fun withRole(r: SokkiRole, value: Rgba?): SokkiUi =
        copy(roles = if (value == null || value == r.default(this)) roles - r.key else roles + (r.key to value))

    /** Every colour back to its default: the foundation slots and all item roles. */
    fun withDefaultColours(): SokkiUi {
        val d = SokkiUi()
        return copy(
            bg = d.bg, panel = d.panel, paper = d.paper, paperBorder = d.paperBorder, accent = d.accent,
            border = d.border, text = d.text, textDim = d.textDim, surface = d.surface,
            surfaceHi = d.surfaceHi, menuBg = d.menuBg, roles = emptyMap(),
        )
    }

    fun color(slot: ColorSlot): Rgba = when (slot) {
        ColorSlot.BG -> bg
        ColorSlot.PANEL -> panel
        ColorSlot.PAPER -> paper
        ColorSlot.PAPER_BORDER -> paperBorder
        ColorSlot.ACCENT -> accent
        ColorSlot.BORDER -> border
        ColorSlot.TEXT -> text
        ColorSlot.TEXT_DIM -> textDim
        ColorSlot.SURFACE -> surface
        ColorSlot.SURFACE_HI -> surfaceHi
        ColorSlot.MENU_BG -> menuBg
    }

    fun withColor(slot: ColorSlot, value: Rgba): SokkiUi = when (slot) {
        ColorSlot.BG -> copy(bg = value)
        ColorSlot.PANEL -> copy(panel = value)
        ColorSlot.PAPER -> copy(paper = value)
        ColorSlot.PAPER_BORDER -> copy(paperBorder = value)
        ColorSlot.ACCENT -> copy(accent = value)
        ColorSlot.BORDER -> copy(border = value)
        ColorSlot.TEXT -> copy(text = value)
        ColorSlot.TEXT_DIM -> copy(textDim = value)
        ColorSlot.SURFACE -> copy(surface = value)
        ColorSlot.SURFACE_HI -> copy(surfaceHi = value)
        ColorSlot.MENU_BG -> copy(menuBg = value)
    }

    /**
     * The chrome this theme describes. [base] is what the app would have rendered without us — its
     * `isDark` flag is kept so the components that branch on it (rounded Material cards, light-mode
     * contrast fixes) keep behaving.
     *
     * Upstream now derives `onAccent`, the selection pair, `disabled` and `danger` from
     * [Palette.materialColors] rather than storing them, so the scheme is re-seeded from OUR accent
     * too: without that the derived roles would keep the stock hue and fight the chrome we have
     * just painted (白い熊 速記 0.8.23 sync).
     */
    fun applyTo(base: Palette): Palette {
        if (!enabled) return base
        return base.copy(
            bg = bg,
            panel = panel,
            paper = paper,
            paperBorder = paperBorder,
            accent = accent,
            border = border,
            text = text,
            textDim = textDim,
            surface = surface,
            surfaceHi = surfaceHi,
            menuBg = menuBg,
            isDark = true,
            // The mixed way: upstream's screens keep reading the scheme, and every entry they
            // read by name is fed from an item role of its own instead of all following the accent.
            materialColors = seeded(this).copy(
                onPrimary = role(SokkiRole.ON_ACCENT),
                primaryContainer = role(SokkiRole.SELECTION_GROUND),
                onPrimaryContainer = role(SokkiRole.SELECTION_INK),
                secondaryContainer = role(SokkiRole.SLIDER_TRACK),
                outline = role(SokkiRole.FIELD_OUTLINE),
                error = role(SokkiRole.BUTTON_DELETE),
                onError = bg,
                inverseSurface = role(SokkiRole.TOAST_GROUND),
                inverseOnSurface = role(SokkiRole.TOAST_TEXT),
                // Upstream's "disabled" is this at 38 %.
                onSurface = text,
                onSurfaceVariant = textDim,
            ),
        )
    }

    /**
     * [base] as one of upstream's surfaces reads it: every field that surface draws from is fed
     * from a role of its own. Untouched, each role follows the foundation slot it derives from, so
     * nothing moves until a role is set on the UI page.
     */
    fun paletteFor(chrome: Chrome, base: Palette): Palette {
        if (!enabled) return base
        fun selection(ground: SokkiRole, ink: SokkiRole) =
            base.materialColors.copy(primaryContainer = role(ground), onPrimaryContainer = role(ink))
        return when (chrome) {
            Chrome.LISTS -> base.copy(
                bg = role(SokkiRole.LIST_GROUND), text = role(SokkiRole.LIST_TEXT), textDim = role(SokkiRole.LIST_SECOND),
                accent = role(SokkiRole.LIST_ICON), border = role(SokkiRole.LIST_DIVIDER), surface = role(SokkiRole.LIST_CARD),
            )
            Chrome.SETTINGS -> base.copy(
                bg = role(SokkiRole.SET_GROUND), text = role(SokkiRole.SET_CAPTION), textDim = role(SokkiRole.SET_NOTE),
                accent = role(SokkiRole.SET_ACCENT), border = role(SokkiRole.SET_FRAME), surface = role(SokkiRole.SET_FIELD),
            )
            Chrome.BARS -> base.copy(
                panel = role(SokkiRole.BAR_GROUND), text = role(SokkiRole.BAR_TEXT), textDim = role(SokkiRole.BAR_ICON),
                accent = role(SokkiRole.BAR_ACCENT), border = role(SokkiRole.BAR_FRAME),
                materialColors = selection(SokkiRole.BAR_ACTIVE_GROUND, SokkiRole.BAR_ACTIVE_INK),
            )
            Chrome.TABS -> base.copy(
                panel = role(SokkiRole.TAB_GROUND), text = role(SokkiRole.TAB_TEXT), textDim = role(SokkiRole.TAB_DIM),
                accent = role(SokkiRole.TAB_ICON), border = role(SokkiRole.TAB_RULE),
                materialColors = selection(SokkiRole.TAB_CURRENT_GROUND, SokkiRole.TAB_CURRENT_INK),
            )
            // Upstream picks a panel's sheet and card by whether these two differ, so they move as one.
            Chrome.PANELS -> base.copy(
                bg = role(SokkiRole.PANEL_GROUND), menuBg = role(SokkiRole.PANEL_GROUND),
                surface = role(SokkiRole.PANEL_CARD), surfaceHi = role(SokkiRole.PANEL_RAISED),
                text = role(SokkiRole.PANEL_TEXT), textDim = role(SokkiRole.PANEL_DIM),
                accent = role(SokkiRole.PANEL_ACCENT), border = role(SokkiRole.PANEL_FRAME),
            )
            Chrome.SIDE -> base.copy(
                panel = role(SokkiRole.SIDE_GROUND), text = role(SokkiRole.SIDE_TEXT), textDim = role(SokkiRole.SIDE_DIM),
                accent = role(SokkiRole.SIDE_ACCENT), border = role(SokkiRole.SIDE_DIVIDER),
            )
        }
    }

    fun toJson(): JSONObject = JSONObject()
        .put("enabled", enabled)
        .put("bg", argbHex(bg))
        .put("panel", argbHex(panel))
        .put("paper", argbHex(paper))
        .put("paper_border", argbHex(paperBorder))
        .put("accent", argbHex(accent))
        .put("border", argbHex(border))
        .put("text", argbHex(text))
        .put("text_dim", argbHex(textDim))
        .put("surface", argbHex(surface))
        .put("surface_hi", argbHex(surfaceHi))
        .put("menu_bg", argbHex(menuBg))
        .put("font_file", fontFile)
        .put("font_size_sp", fontSizeSp)
        .put("font_weight", fontWeight)
        .put("border_width_dp", borderWidthDp)
        .put("corner_radius_dp", cornerRadiusDp)
        .put("icon_size_dp", iconSizeDp)
        .put("row_padding_dp", rowPaddingDp)
        .put("roles", JSONObject().also { o -> roles.forEach { (k, v) -> o.put(k, argbHex(v)) } })
        .put("section_order", org.json.JSONArray(sectionOrder))
        .put("sections_open", org.json.JSONArray(sectionsOpen.toList()))

    companion object {
        /** Forgiving load: any missing or malformed field falls back to its black-yellow default. */
        fun fromJson(o: JSONObject?): SokkiUi {
            if (o == null) return SokkiUi()
            val d = SokkiUi()
            fun col(key: String, fallback: Rgba) = parseArgb(o.optString(key, "")) ?: fallback
            fun strings(key: String): List<String> =
                o.optJSONArray(key)?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList()
            // A block written before the item roles existed: its row padding was the old default
            // of 4 dp, never a choice, so it moves to the settled 2 dp with the rest of the page.
            val legacy = !o.has("roles")
            val roles = o.optJSONObject("roles")?.let { r ->
                r.keys().asSequence().mapNotNull { k ->
                    val c = parseArgb(r.optString(k, ""))
                    if (c != null && SokkiRole.byKey(k) != null) k to c else null
                }.toMap()
            } ?: emptyMap()
            return SokkiUi(
                enabled = o.optBoolean("enabled", d.enabled),
                bg = col("bg", d.bg),
                panel = col("panel", d.panel),
                paper = col("paper", d.paper),
                paperBorder = col("paper_border", d.paperBorder),
                accent = col("accent", d.accent),
                border = col("border", d.border),
                text = col("text", d.text),
                textDim = col("text_dim", d.textDim),
                surface = col("surface", d.surface),
                surfaceHi = col("surface_hi", d.surfaceHi),
                menuBg = col("menu_bg", d.menuBg),
                fontFile = o.optString("font_file", d.fontFile),
                fontSizeSp = o.optInt("font_size_sp", d.fontSizeSp).coerceIn(9, 30),
                fontWeight = o.optInt("font_weight", d.fontWeight).coerceIn(100, 900),
                borderWidthDp = o.optInt("border_width_dp", d.borderWidthDp).coerceIn(0, 8),
                cornerRadiusDp = o.optInt("corner_radius_dp", d.cornerRadiusDp).coerceIn(0, 32),
                iconSizeDp = o.optInt("icon_size_dp", d.iconSizeDp).coerceIn(12, 40),
                rowPaddingDp = o.optInt("row_padding_dp", d.rowPaddingDp).coerceIn(0, 20)
                    .let { if (legacy && it == 4) d.rowPaddingDp else it },
                roles = roles,
                sectionOrder = strings("section_order"),
                sectionsOpen = strings("sections_open").toSet(),
            )
        }
    }
}

/**
 * `#AARRGGBB`. The shared [Rgba.toHex] is 6-digit and drops alpha — it serialises document colours,
 * where the alpha travels separately — but every chrome colour here is alpha-settable from the
 * page's four sliders, so the theme keeps its own eight-digit round-trip rather than widening a
 * format the `.xnote` files depend on.
 */
fun argbHex(c: Rgba): String = "#%02X%02X%02X%02X".format(c.a, c.r, c.g, c.b)

/** Parses `#AARRGGBB` (and bare `#RRGGBB`, taken as opaque). Null when it is neither. */
fun parseArgb(s: String?): Rgba? {
    val h = s?.trim()?.removePrefix("#") ?: return null
    if (h.length != 8 && h.length != 6) return null
    val v = h.toLongOrNull(16) ?: return null
    return if (h.length == 8) {
        Rgba(((v shr 16) and 0xFF).toInt(), ((v shr 8) and 0xFF).toInt(), (v and 0xFF).toInt(), ((v shr 24) and 0xFF).toInt())
    } else {
        Rgba(((v shr 16) and 0xFF).toInt(), ((v shr 8) and 0xFF).toInt(), (v and 0xFF).toInt(), 255)
    }
}

/** Black — the house background. */
private val BLACK = Rgba(0, 0, 0, 255)

/** #FFFF00 — the house yellow, the same one the launcher icon is traced in. */
private val YELLOW = Rgba(255, 255, 0, 255)

/**
 * The foundation colours, each with the black-yellow value it starts at, a one-line description of
 * what it actually paints — the page shows that under the row label, so a slot is picked by what it
 * does — and the section of the UI page its swatch row sits in. These two primaries are written
 * here and nowhere else.
 */
enum class ColorSlot(
    @androidx.annotation.StringRes val label: Int,
    @androidx.annotation.StringRes val about: Int,
    val default: Rgba,
    val section: UiSection,
) {
    BG(com.xnotes.R.string.skui_slot_bg, com.xnotes.R.string.skui_slot_bg_about, BLACK, UiSection.FOUNDATION),
    PANEL(com.xnotes.R.string.skui_slot_panel, com.xnotes.R.string.skui_slot_panel_about, BLACK, UiSection.FOUNDATION),
    PAPER(com.xnotes.R.string.skui_slot_paper, com.xnotes.R.string.skui_slot_paper_about, BLACK, UiSection.NOTE_PAGE),
    PAPER_BORDER(com.xnotes.R.string.skui_slot_paper_border, com.xnotes.R.string.skui_slot_paper_border_about, YELLOW, UiSection.NOTE_PAGE),
    ACCENT(com.xnotes.R.string.skui_slot_accent, com.xnotes.R.string.skui_slot_accent_about, YELLOW, UiSection.FOUNDATION),
    BORDER(com.xnotes.R.string.skui_slot_border, com.xnotes.R.string.skui_slot_border_about, YELLOW, UiSection.FOUNDATION),
    TEXT(com.xnotes.R.string.skui_slot_text, com.xnotes.R.string.skui_slot_text_about, YELLOW, UiSection.TEXT),
    TEXT_DIM(com.xnotes.R.string.skui_slot_text_dim, com.xnotes.R.string.skui_slot_text_dim_about, Rgba(200, 200, 0, 255), UiSection.TEXT),
    SURFACE(com.xnotes.R.string.skui_slot_surface, com.xnotes.R.string.skui_slot_surface_about, BLACK, UiSection.FOUNDATION),
    SURFACE_HI(com.xnotes.R.string.skui_slot_surface_hi, com.xnotes.R.string.skui_slot_surface_hi_about, Rgba(26, 26, 26, 255), UiSection.FOUNDATION),
    MENU_BG(com.xnotes.R.string.skui_slot_menu_bg, com.xnotes.R.string.skui_slot_menu_bg_about, BLACK, UiSection.MENUS),
    ;

    companion object {
        fun of(section: UiSection): List<ColorSlot> = entries.filter { it.section == section }
    }
}
