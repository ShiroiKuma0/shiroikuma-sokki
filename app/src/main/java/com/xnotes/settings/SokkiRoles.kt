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
    NOTE_PAGE("note_page", R.string.skui_sec_note_page, SectionKind.BASE),
    TOASTS("toasts", R.string.skui_sec_toasts, SectionKind.FLASH),
    SHAPE("shape", R.string.skui_sec_shape, SectionKind.FRAME),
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
