package com.xnotes.settings

import androidx.annotation.StringRes
import com.xnotes.R
import com.xnotes.core.model.Rgba
import com.xnotes.ui.theme.ColorMath
import com.xnotes.ui.theme.MaterialColors

/**
 * The colour roles of the 白い熊 速記 look (fork) — one per item 白い熊 can see as a separate thing.
 *
 * The eleven [ColorSlot]s stay what they were: the foundation, which upstream's screens read through
 * its own `Palette`. A [SokkiRole] is an item on top of it — the frame of a button, the dot of a
 * switch that is off, the icon of a menu row that deletes. Each has a default that is DERIVED from
 * the foundation (or from another role), so an untouched role follows the colour it comes from, and
 * an override is stored only once the role is set on the UI page ([SokkiUi.roles]).
 *
 * The two primaries, `#FFFF00` and `#000000`, are written once in the app: as the [ColorSlot]
 * defaults in `SokkiUi.kt`. The literals below are the colours that carry meaning.
 */
enum class SokkiRole(
    val key: String,
    val section: UiSection,
    @StringRes val label: Int,
    val default: (SokkiUi) -> Rgba,
    /** The sub-heading this role is listed under in its section; 0 for none. */
    @StringRes val group: Int = 0,
) {
    // ---- buttons -------------------------------------------------------------------------------
    BUTTON_FRAME("button_frame", UiSection.BUTTONS, R.string.skui_role_button_frame, { it.accent }),
    BUTTON_TEXT("button_text", UiSection.BUTTONS, R.string.skui_role_button_text, { it.text }),
    BUTTON_GROUND("button_ground", UiSection.BUTTONS, R.string.skui_role_button_ground, { it.bg }),
    BUTTON_DELETE("button_delete", UiSection.BUTTONS, R.string.skui_role_button_delete, { DELETE_RED }),
    ON_ACCENT("on_accent", UiSection.BUTTONS, R.string.skui_role_on_accent, { seeded(it).onPrimary }),

    // ---- dialogs -------------------------------------------------------------------------------
    DIALOG_GROUND("dialog_ground", UiSection.DIALOGS, R.string.skui_role_dialog_ground, { it.menuBg }),
    DIALOG_FRAME("dialog_frame", UiSection.DIALOGS, R.string.skui_role_dialog_frame, { it.border }),
    DIALOG_TITLE("dialog_title", UiSection.DIALOGS, R.string.skui_role_dialog_title, { it.text }),
    DIALOG_TEXT("dialog_text", UiSection.DIALOGS, R.string.skui_role_dialog_text, { it.textDim }),

    // ---- switches, marks, sliders, fields ------------------------------------------------------
    SWITCH_ON("switch_on", UiSection.SWITCHES, R.string.skui_role_switch_on, { it.accent }),
    /** Opaque and deliberate: 55 % of the way from the ground to the text — `#8C8C00` by default. */
    SWITCH_OFF("switch_off", UiSection.SWITCHES, R.string.skui_role_switch_off, { ColorMath.mix(it.bg, it.text, 0.55) }),
    SLIDER_TRACK("slider_track", UiSection.SWITCHES, R.string.skui_role_slider_track, { seeded(it).secondaryContainer }),
    FIELD_OUTLINE("field_outline", UiSection.SWITCHES, R.string.skui_role_field_outline, { seeded(it).outline }),

    // ---- menus ---------------------------------------------------------------------------------
    MENU_ROW_FRAME("menu_row_frame", UiSection.MENUS, R.string.skui_role_menu_row_frame, { it.accent }),
    MENU_LABEL("menu_label", UiSection.MENUS, R.string.skui_role_menu_label, { it.text }),
    MENU_DIVIDER("menu_divider", UiSection.MENUS, R.string.skui_role_menu_divider, { ColorMath.mix(it.bg, it.accent, 0.70) }),
    ICON_CONNECT("icon_connect", UiSection.MENUS, R.string.skui_role_icon_connect, { Rgba(0x00, 0xA5, 0x50, 255) }),
    ICON_MESSAGE("icon_message", UiSection.MENUS, R.string.skui_role_icon_message, { Rgba(0x00, 0x66, 0xFF, 255) }),
    ICON_CONTACT("icon_contact", UiSection.MENUS, R.string.skui_role_icon_contact, { Rgba(0x00, 0xB0, 0xFF, 255) }),
    ICON_SHARE("icon_share", UiSection.MENUS, R.string.skui_role_icon_share, { Rgba(0xFF, 0x80, 0x00, 255) }),
    ICON_VIEW("icon_view", UiSection.MENUS, R.string.skui_role_icon_view, { it.accent }),
    ICON_BLOCK("icon_block", UiSection.MENUS, R.string.skui_role_icon_block, { Rgba(0xFF, 0x3D, 0x7F, 255) }),
    MENU_DELETE("menu_delete", UiSection.MENUS, R.string.skui_role_menu_delete, { DELETE_RED }),

    // ---- lists ---------------------------------------------------------------------------------
    SELECTION_GROUND("selection_ground", UiSection.LISTS, R.string.skui_role_selection_ground, { seeded(it).primaryContainer }),
    SELECTION_INK("selection_ink", UiSection.LISTS, R.string.skui_role_selection_ink, { seeded(it).onPrimaryContainer }),

    // ---- the explorer and its sidebar (upstream's screens, each with roles of its own) ------------
    LIST_GROUND("list_ground", UiSection.LISTS, R.string.skui_role_list_ground, { it.bg }),
    LIST_TEXT("list_text", UiSection.LISTS, R.string.skui_role_list_text, { it.text }),
    LIST_SECOND("list_second", UiSection.LISTS, R.string.skui_role_list_second, { it.textDim }),
    LIST_ICON("list_icon", UiSection.LISTS, R.string.skui_role_list_icon, { it.accent }),
    LIST_DIVIDER("list_divider", UiSection.LISTS, R.string.skui_role_list_divider, { it.border }),
    LIST_CARD("list_card", UiSection.LISTS, R.string.skui_role_list_card, { it.surface }),

    // ---- settings pages (upstream's screens, each with roles of its own) --------------------------
    SET_GROUND("set_ground", UiSection.SETTINGS, R.string.skui_role_set_ground, { it.bg }),
    SET_CAPTION("set_caption", UiSection.SETTINGS, R.string.skui_role_set_caption, { it.text }),
    SET_NOTE("set_note", UiSection.SETTINGS, R.string.skui_role_set_note, { it.textDim }),
    SET_ACCENT("set_accent", UiSection.SETTINGS, R.string.skui_role_set_accent, { it.accent }),
    SET_FRAME("set_frame", UiSection.SETTINGS, R.string.skui_role_set_frame, { it.border }),
    SET_FIELD("set_field", UiSection.SETTINGS, R.string.skui_role_set_field, { it.surface }),

    // ---- toolbars (upstream's screens, each with roles of its own) --------------------------------
    BAR_GROUND("bar_ground", UiSection.BARS, R.string.skui_role_bar_ground, { it.panel }),
    BAR_ICON("bar_icon", UiSection.BARS, R.string.skui_role_bar_icon, { it.textDim }),
    BAR_TEXT("bar_text", UiSection.BARS, R.string.skui_role_bar_text, { it.text }),
    BAR_ACCENT("bar_accent", UiSection.BARS, R.string.skui_role_bar_accent, { it.accent }),
    BAR_FRAME("bar_frame", UiSection.BARS, R.string.skui_role_bar_frame, { it.border }),
    BAR_ACTIVE_GROUND("bar_active_ground", UiSection.BARS, R.string.skui_role_bar_active_ground, { it.role(SELECTION_GROUND) }),
    BAR_ACTIVE_INK("bar_active_ink", UiSection.BARS, R.string.skui_role_bar_active_ink, { it.role(SELECTION_INK) }),
    BAR_FLOAT_GROUND("bar_float_ground", UiSection.BARS, R.string.skui_role_bar_float_ground, { it.menuBg }),

    // ---- tabs and tray (upstream's screens, each with roles of its own) ---------------------------
    TAB_GROUND("tab_ground", UiSection.TABS, R.string.skui_role_tab_ground, { it.panel }),
    TAB_TEXT("tab_text", UiSection.TABS, R.string.skui_role_tab_text, { it.text }),
    TAB_DIM("tab_dim", UiSection.TABS, R.string.skui_role_tab_dim, { it.textDim }),
    TAB_ICON("tab_icon", UiSection.TABS, R.string.skui_role_tab_icon, { it.accent }),
    TAB_RULE("tab_rule", UiSection.TABS, R.string.skui_role_tab_rule, { it.border }),
    TAB_CURRENT_GROUND("tab_current_ground", UiSection.TABS, R.string.skui_role_tab_current_ground, { it.role(SELECTION_GROUND) }),
    TAB_CURRENT_INK("tab_current_ink", UiSection.TABS, R.string.skui_role_tab_current_ink, { it.role(SELECTION_INK) }),

    // ---- tool menus, panels and the side panel (upstream's screens, each with roles of its own) ---
    PANEL_GROUND("panel_ground", UiSection.PANELS, R.string.skui_role_panel_ground, { it.menuBg }),
    PANEL_CARD("panel_card", UiSection.PANELS, R.string.skui_role_panel_card, { it.surface }),
    PANEL_CARD_FRAME("panel_card_frame", UiSection.PANELS, R.string.skui_role_panel_card_frame, { ColorMath.mix(it.bg, it.accent, 0.70) }),
    PANEL_RAISED("panel_raised", UiSection.PANELS, R.string.skui_role_panel_raised, { it.surfaceHi }),
    PANEL_TEXT("panel_text", UiSection.PANELS, R.string.skui_role_panel_text, { it.text }),
    PANEL_DIM("panel_dim", UiSection.PANELS, R.string.skui_role_panel_dim, { it.textDim }),
    PANEL_ACCENT("panel_accent", UiSection.PANELS, R.string.skui_role_panel_accent, { it.accent }),
    PANEL_FRAME("panel_frame", UiSection.PANELS, R.string.skui_role_panel_frame, { it.border }),
    SIDE_GROUND("side_ground", UiSection.PANELS, R.string.skui_role_side_ground, { it.panel }, R.string.skui_group_side),
    SIDE_TEXT("side_text", UiSection.PANELS, R.string.skui_role_side_text, { it.text }, R.string.skui_group_side),
    SIDE_DIM("side_dim", UiSection.PANELS, R.string.skui_role_side_dim, { it.textDim }, R.string.skui_group_side),
    SIDE_ACCENT("side_accent", UiSection.PANELS, R.string.skui_role_side_accent, { it.accent }, R.string.skui_group_side),
    SIDE_DIVIDER("side_divider", UiSection.PANELS, R.string.skui_role_side_divider, { it.border }, R.string.skui_group_side),

    // ---- overlays and liquid glass (upstream's screens, each with roles of its own) ---------------
    OVERLAY_MARK("overlay_mark", UiSection.SHAPE, R.string.skui_role_overlay_mark, { it.accent }, R.string.skui_group_overlays),
    OVERLAY_HALO("overlay_halo", UiSection.SHAPE, R.string.skui_role_overlay_halo, { it.bg }, R.string.skui_group_overlays),
    GLASS_TINT("glass_tint", UiSection.SHAPE, R.string.skui_role_glass_tint, { it.surface }, R.string.skui_group_overlays),
    GLASS_RIM("glass_rim", UiSection.SHAPE, R.string.skui_role_glass_rim, { it.accent }, R.string.skui_group_overlays),

    // ---- toasts and tips -----------------------------------------------------------------------
    TOAST_GROUND("toast_ground", UiSection.TOASTS, R.string.skui_role_toast_ground, { it.menuBg }),
    TOAST_FRAME("toast_frame", UiSection.TOASTS, R.string.skui_role_toast_frame, { it.accent }),
    TOAST_TEXT("toast_text", UiSection.TOASTS, R.string.skui_role_toast_text, { it.text }),

    // ---- this page -----------------------------------------------------------------------------
    PAGE_HEADING("page_heading", UiSection.THIS_PAGE, R.string.skui_role_page_heading, { it.accent }),
    PAGE_LABEL("page_label", UiSection.THIS_PAGE, R.string.skui_role_page_label, { it.text }),
    PAGE_NOTE("page_note", UiSection.THIS_PAGE, R.string.skui_role_page_note, { it.textDim }),
    PAGE_DIVIDER("page_divider", UiSection.THIS_PAGE, R.string.skui_role_page_divider, { ColorMath.mix(it.bg, it.accent, 0.70) }),
    PAGE_WARNING("page_warning", UiSection.THIS_PAGE, R.string.skui_role_page_warning, { Rgba(255, 82, 82, 255) }),
    CHIP_FRAME("chip_frame", UiSection.THIS_PAGE, R.string.skui_role_chip_frame, { it.accent }),
    CHIP_TEXT("chip_text", UiSection.THIS_PAGE, R.string.skui_role_chip_text, { it.text }),
    SWATCH_FRAME("swatch_frame", UiSection.THIS_PAGE, R.string.skui_role_swatch_frame, { it.border }),
    SECTION_BASE("section_base", UiSection.THIS_PAGE, R.string.skui_role_section_base, { it.accent }),
    SECTION_CONTROLS("section_controls", UiSection.THIS_PAGE, R.string.skui_role_section_controls, { Rgba(0x00, 0xA5, 0x50, 255) }),
    SECTION_WORDS("section_words", UiSection.THIS_PAGE, R.string.skui_role_section_words, { Rgba(0x00, 0xB0, 0xFF, 255) }),
    SECTION_FRAME("section_frame", UiSection.THIS_PAGE, R.string.skui_role_section_frame, { Rgba(0x00, 0x66, 0xFF, 255) }),
    SECTION_REACH("section_reach", UiSection.THIS_PAGE, R.string.skui_role_section_reach, { Rgba(0xFF, 0x80, 0x00, 255) }),
    SECTION_WARNING("section_warning", UiSection.THIS_PAGE, R.string.skui_role_section_warning, { DELETE_RED }),
    SECTION_FLASH("section_flash", UiSection.THIS_PAGE, R.string.skui_role_section_flash, { Rgba(0xFF, 0x3D, 0x7F, 255) }),
    ;

    companion object {
        fun byKey(key: String): SokkiRole? = entries.firstOrNull { it.key == key }

        /** The roles a section's swatch rows show, in declaration order. */
        fun of(section: UiSection): List<SokkiRole> = entries.filter { it.section == section }
    }
}

/**
 * One of upstream's surfaces. Each reads upstream's `Palette` by field name; the look hands it a
 * palette of its own, fed from that surface's roles ([SokkiUi.paletteFor]), so the toolbar's
 * ground and the explorer's are two items although upstream names both the same way.
 */
enum class Chrome { LISTS, SETTINGS, BARS, TABS, PANELS, SIDE }

/** The delete red — a colour that carries meaning, so it keeps its settled default. */
private val DELETE_RED = Rgba(255, 0, 0, 255)

// Upstream's Material scheme, seeded from the accent: where a role's default is the colour
// upstream would have derived. Seeding is not free and roles are read on every recomposition, so
// the last scheme is kept.
private var seededFor: Rgba? = null
private var seededScheme: MaterialColors? = null

internal fun seeded(ui: SokkiUi): MaterialColors {
    val cached = seededScheme
    if (cached != null && seededFor == ui.accent) return cached
    return MaterialColors.seeded(ui.accent, dark = true).also {
        seededFor = ui.accent
        seededScheme = it
    }
}

/** What kind of thing a section of the UI page is — which is what its icon's colour says. */
enum class SectionKind {
    BASE, CONTROLS, WORDS, FRAME, REACH, WARNING, FLASH;

    /** Resolved lazily: the roles name their section, so the enums cannot refer to each other eagerly. */
    val colorRole: SokkiRole
        get() = when (this) {
            BASE -> SokkiRole.SECTION_BASE
            CONTROLS -> SokkiRole.SECTION_CONTROLS
            WORDS -> SokkiRole.SECTION_WORDS
            FRAME -> SokkiRole.SECTION_FRAME
            REACH -> SokkiRole.SECTION_REACH
            WARNING -> SokkiRole.SECTION_WARNING
            FLASH -> SokkiRole.SECTION_FLASH
        }
}

/**
 * The sections of the UI page, in their DEFAULT order. The order keeps two neighbours of one
 * colour apart, uses rose once, and opens with "App language" — all three are checked by
 * `SokkiUiTest`. Heading and chip both read this registry, so they cannot drift apart.
 */
enum class UiSection(val key: String, @StringRes val title: Int, val kind: SectionKind) {
    LANGUAGE("language", R.string.skui_sec_language, SectionKind.WORDS),
    EXPORT("export", R.string.skui_sec_export, SectionKind.REACH),
    PRESSURE("pressure", R.string.skui_sec_pressure, SectionKind.CONTROLS),
    FOUNDATION("foundation", R.string.skui_sec_foundation, SectionKind.BASE),
    TEXT("text", R.string.skui_sec_text, SectionKind.WORDS),
    BUTTONS("buttons", R.string.skui_sec_buttons, SectionKind.CONTROLS),
    DIALOGS("dialogs", R.string.skui_sec_dialogs, SectionKind.REACH),
    SWITCHES("switches", R.string.skui_sec_switches, SectionKind.CONTROLS),
    MENUS("menus", R.string.skui_sec_menus, SectionKind.REACH),
    LISTS("lists", R.string.skui_sec_lists, SectionKind.FRAME),
    SETTINGS("settings_pages", R.string.skui_sec_settings_pages, SectionKind.BASE),
    BARS("bars", R.string.skui_sec_bars, SectionKind.FRAME),
    NOTE_PAGE("note_page", R.string.skui_sec_note_page, SectionKind.BASE),
    TABS("tabs", R.string.skui_sec_tabs, SectionKind.FRAME),
    TOASTS("toasts", R.string.skui_sec_toasts, SectionKind.FLASH),
    SHAPE("shape", R.string.skui_sec_shape, SectionKind.FRAME),
    PANELS("panels", R.string.skui_sec_panels, SectionKind.REACH),
    THIS_PAGE("this_page", R.string.skui_sec_this_page, SectionKind.BASE),
    MAINTENANCE("maintenance", R.string.skui_sec_maintenance, SectionKind.WARNING),
    ;

    companion object {
        /**
         * The sections in the order to show. A stored order is kept as dragged; a section it does
         * not name yet (one a later build added) joins at the end — except "App language", which
         * takes first place, since nothing has dragged it anywhere.
         */
        fun ordered(stored: List<String>): List<UiSection> {
            val named = stored.mapNotNull { k -> entries.firstOrNull { it.key == k } }.distinct()
            if (named.isEmpty()) return entries
            val rest = entries.filter { it !in named }
            val head = rest.filter { it == LANGUAGE }
            return head + named + rest.filter { it != LANGUAGE }
        }
    }
}
