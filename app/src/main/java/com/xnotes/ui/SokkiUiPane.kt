package com.xnotes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.xnotes.R
import com.xnotes.automation.AutomationAuth
import com.xnotes.core.model.Rgba
import com.xnotes.core.tools.Tool
import com.xnotes.core.tools.ToolConversions
import com.xnotes.platform.AppLanguage
import com.xnotes.settings.ColorSlot
import com.xnotes.settings.SokkiBackup
import com.xnotes.settings.SokkiRole
import com.xnotes.settings.SokkiUi
import com.xnotes.settings.UiSection
import com.xnotes.settings.argbHex
import com.xnotes.ui.icons.XnotesIcons
import com.xnotes.ui.theme.LocalPalette
import com.xnotes.ui.theme.LocalSokkiUi
import com.xnotes.ui.theme.UiFonts
import com.xnotes.ui.theme.toComposeColor
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// ---- page metrics ------------------------------------------------------------------------------

/**
 * How far each nesting level is pushed in. Deliberately generous (24dp a step, against the 16dp of
 * a conventional settings list): 白い熊's requirement is that the level a row sits at is readable at
 * a glance, without reading the row.
 */
private fun indent(level: Int) = (16 + level * 24).dp

private val LABEL = 15.sp
private val NOTE = 13.sp
private val HEADING = 20.sp

/** The items of the page's list that come before the first section: title, settings link, index. */
private const val HEAD_ITEMS = 3

/** A section's icon — kept beside [UiSection] so heading and chip draw the same one. */
private fun UiSection.icon(): ImageVector = when (this) {
    UiSection.LANGUAGE -> SokkiIcons.globe
    UiSection.EXPORT -> XnotesIcons.share
    UiSection.PRESSURE -> XnotesIcons.edit
    UiSection.FOUNDATION -> XnotesIcons.palette
    UiSection.TEXT -> XnotesIcons.fontFace
    UiSection.BUTTONS -> SokkiIcons.pill
    UiSection.DIALOGS -> SokkiIcons.dialog
    UiSection.SWITCHES -> SokkiIcons.switch
    UiSection.MENUS -> XnotesIcons.menu
    UiSection.LISTS -> XnotesIcons.list
    UiSection.SETTINGS -> XnotesIcons.settings
    UiSection.BARS -> XnotesIcons.toolbarHide
    UiSection.TABS -> XnotesIcons.tabs
    UiSection.PANELS -> XnotesIcons.sidebar
    UiSection.NOTE_PAGE -> XnotesIcons.page
    UiSection.TOASTS -> SokkiIcons.toast
    UiSection.SHAPE -> XnotesIcons.shape
    UiSection.THIS_PAGE -> XnotesIcons.sliders
    UiSection.MAINTENANCE -> XnotesIcons.restore
}

// ---- the page ----------------------------------------------------------------------------------

/**
 * "白い熊 速記 UI" — the fork's settings home, in the family's UI-page format: the link to the
 * app's own settings, a draggable index of chips, and under it one folding section per kind of
 * thing — each with its icon, in the colour of what it is, and folded until it is asked for.
 *
 * Everything the house look is built from is settable here, and every control previews itself: a
 * colour lands on the live chrome the moment it is applied, and the type, shape and density rows
 * are drawn with the very values being edited — this page included.
 */
@Composable
fun SokkiUiPane(
    editor: Editor,
    onImportFont: () -> Unit,
    onClosePage: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
) {
    val palette = LocalPalette.current
    val ctx = LocalContext.current
    val ui = editor.sokkiUi
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var pickingSlot by remember { mutableStateOf<ColorSlot?>(null) }
    var pickingRole by remember { mutableStateOf<SokkiRole?>(null) }
    var pickingFont by remember { mutableStateOf(false) }
    var pickingLanguage by remember { mutableStateOf(false) }
    var confirmColours by remember { mutableStateOf(false) }
    var showExim by remember { mutableStateOf(false) }
    var language by remember { mutableStateOf(AppLanguage.current(ctx)) }
    var automationOn by remember { mutableStateOf(AutomationAuth.enabled(ctx)) }
    var requireToken by remember { mutableStateOf(AutomationAuth.requireToken(ctx)) }
    var token by remember { mutableStateOf(AutomationAuth.token(ctx)) }
    val dirSet = remember(showExim) { SokkiBackup.backupDirLabel(ctx) != null }
    // Pen pressure: hoisted, because the pad, the readout and the three sliders are one control.
    var pen by remember { mutableStateOf(editor.toolConfig(Tool.PEN)) }
    var stats by remember { mutableStateOf(PressureStats()) }
    var padClear by remember { mutableStateOf(0) }

    fun set(next: SokkiUi) = editor.applySokkiUi(next)

    /** The band and the curve are a property of the pen and the hand, not of one tool, so this page
     *  writes all the pressure tools at once. The per-tool override still lives in each tool's own
     *  popup, for when one pen wants a different bite than the rest. */
    fun setPressure(low: Double, high: Double, curve: Double) {
        PRESSURE_TOOLS.forEach { t ->
            editor.updateToolConfig(
                t,
                editor.toolConfig(t).copy(pressureLow = low, pressureHigh = high, pressureCurve = curve),
            )
        }
        pen = editor.toolConfig(Tool.PEN)
    }

    val sections = UiSection.ordered(ui.sectionOrder)

    /** Where [section]'s heading sits in the list: every section before it is one item, or two open. */
    fun headingIndex(section: UiSection, open: Set<String>): Int {
        var i = HEAD_ITEMS
        for (s in sections) {
            if (s == section) return i
            i += if (s.key in open) 2 else 1
        }
        return 0
    }

    fun toggle(section: UiSection) {
        val open = ui.sectionsOpen
        set(ui.copy(sectionsOpen = if (section.key in open) open - section.key else open + section.key))
    }

    /** A chip's tap: unfold the section and bring its heading to the top. */
    fun jump(section: UiSection) {
        val open = ui.sectionsOpen + section.key
        if (section.key !in ui.sectionsOpen) set(ui.copy(sectionsOpen = open))
        scope.launch { listState.animateScrollToItem(headingIndex(section, open)) }
    }

    LazyColumn(
        Modifier.fillMaxSize().background(palette.bg.toComposeColor()),
        state = listState,
        contentPadding = PaddingValues(bottom = 40.dp),
    ) {
        item(key = "title") {
            Text(
                stringResource(R.string.app_name) + " UI",
                Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 6.dp),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = role(SokkiRole.PAGE_HEADING),
            )
        }
        // The link to the app's own settings: the first thing under the title, and a thick pill.
        item(key = "settings") {
            Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 6.dp)) {
                SokkiPill(
                    stringResource(R.string.skui_app_settings),
                    main = true, opens = true, icon = XnotesIcons.settings, fontSize = LABEL,
                    onClick = onOpenSettings,
                )
            }
        }
        item(key = "index") {
            ChipIndex(sections, onJump = ::jump, onReorder = { order -> set(ui.copy(sectionOrder = order)) })
        }
        // What the app is: under the index and above the first section, folding but not a section.
        item(key = "about") {
            val aboutOpen = ABOUT_KEY in ui.sectionsOpen
            SokkiAboutBlock(aboutOpen) { set(ui.copy(sectionsOpen = if (aboutOpen) ui.sectionsOpen - ABOUT_KEY else ui.sectionsOpen + ABOUT_KEY)) }
        }

        sections.forEach { section ->
            val open = section.key in ui.sectionsOpen
            item(key = "h_" + section.key) { SectionHeading(section, open) { toggle(section) } }
            if (open) item(key = "b_" + section.key) {
                Column(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                    when (section) {
                        UiSection.LANGUAGE -> PillRow(
                            1, SokkiIcons.globe, IconRole.CONTACT,
                            stringResource(R.string.skui_language_row, languageName(language)),
                            stringResource(R.string.skui_language_about),
                            main = true, opens = true,
                        ) { pickingLanguage = true }

                        UiSection.EXPORT -> {
                            PillRow(
                                1, XnotesIcons.share, IconRole.SHARE,
                                stringResource(R.string.skui_exim_open),
                                stringResource(if (dirSet) R.string.skui_exim_about else R.string.skui_exim_no_dir),
                                main = true, opens = true, warn = !dirSet,
                            ) { showExim = true }
                            // Per the 保存復元 contract the automation controls belong in THIS section,
                            // right under the export row — not in a section of their own — so every
                            // sister app looks the same.
                            SwitchRow(
                                1, XnotesIcons.link, IconRole.CONNECT,
                                stringResource(R.string.skui_automation),
                                stringResource(R.string.skui_automation_about),
                                automationOn,
                            ) { on -> AutomationAuth.setEnabled(ctx, on); automationOn = on }
                            SwitchRow(
                                1, XnotesIcons.lock, IconRole.BLOCK,
                                stringResource(R.string.skui_token_use),
                                stringResource(if (requireToken) R.string.skui_token_use_on else R.string.skui_token_use_off),
                                requireToken,
                            ) { on -> AutomationAuth.setRequireToken(ctx, on); requireToken = on }
                            // Hidden unless it is actually being asked for: a 48-character secret
                            // under an off switch only invites pasting it where it does nothing.
                            if (automationOn && requireToken) {
                                val copied = stringResource(R.string.skui_token_copied)
                                val renewed = stringResource(R.string.skui_token_renewed)
                                ExplainedRow(
                                    1, SokkiIcons.key, IconRole.BLOCK,
                                    stringResource(R.string.skui_token),
                                    note = null,
                                    tag = AutomationAuth.abbreviated(token),
                                    tagNote = stringResource(R.string.skui_token_tag),
                                )
                                PillRow(2, XnotesIcons.copy, IconRole.SHARE, stringResource(R.string.skui_token_copy), stringResource(R.string.skui_token_copy_about)) {
                                    val cm = ctx.getSystemService(android.content.ClipboardManager::class.java)
                                    cm?.setPrimaryClip(android.content.ClipData.newPlainText("automation token", token))
                                    SokkiToast.show(ctx, copied)
                                }
                                PillRow(
                                    2, XnotesIcons.restore, null, stringResource(R.string.skui_token_regenerate),
                                    stringResource(R.string.skui_token_regenerate_about), destructive = true,
                                ) {
                                    token = AutomationAuth.regenerate(ctx)
                                    SokkiToast.show(ctx, renewed, long = true)
                                }
                            }
                        }

                        // Not an appearance setting, but this is the fork's settings home and it is
                        // the one 白い熊 reaches for while writing.
                        UiSection.PRESSURE -> {
                            PreviewFrame {
                                Column {
                                    Text(stringResource(R.string.skui_pad_hint), fontSize = 11.sp, color = role(SokkiRole.PAGE_NOTE))
                                    Spacer(Modifier.height(6.dp))
                                    PressurePad(
                                        config = pen,
                                        ink = palette.accent,
                                        clearKey = padClear,
                                        modifier = Modifier.fillMaxWidth().height(150.dp),
                                        onStats = { stats = it },
                                    )
                                }
                            }
                            ReadoutRow(1, stats)
                            PillRow(
                                1, XnotesIcons.check, IconRole.CONNECT, stringResource(R.string.skui_band_take),
                                if (stats.hasData) stringResource(R.string.skui_band_take_about, pct(stats.p5), pct(stats.p95))
                                else stringResource(R.string.skui_band_take_empty),
                                main = true, enabled = stats.hasData,
                            ) { setPressure(stats.p5, stats.p95, pen.pressureCurve) }
                            PillRow(
                                1, XnotesIcons.eraser, IconRole.VIEW, stringResource(R.string.skui_pad_clear),
                                stringResource(R.string.skui_pad_clear_about),
                            ) { padClear++ }
                            SliderRow(
                                1, XnotesIcons.arrowDown, stringResource(R.string.caption_light), bandPercent(pen.pressureLow),
                                stringResource(R.string.skui_light_value, bandPercent(pen.pressureLow)), 0f..95f,
                            ) { v ->
                                val low = ToolConversions.percentToPressure(v.toDouble())
                                val high = maxOf(pen.pressureHigh, low + ToolConversions.MIN_BAND_PERCENT / 100.0)
                                setPressure(low, high, pen.pressureCurve)
                            }
                            SliderRow(
                                1, XnotesIcons.arrowUp, stringResource(R.string.caption_hard), bandPercent(pen.pressureHigh),
                                stringResource(R.string.skui_hard_value, bandPercent(pen.pressureHigh)), 5f..100f,
                            ) { v ->
                                val high = ToolConversions.percentToPressure(v.toDouble())
                                val low = minOf(pen.pressureLow, high - ToolConversions.MIN_BAND_PERCENT / 100.0)
                                setPressure(low, high, pen.pressureCurve)
                            }
                            SliderRow(
                                1, XnotesIcons.sliders, stringResource(R.string.caption_curve), pen.pressureCurve.roundToInt(), curveLabel(pen.pressureCurve),
                                ToolConversions.CURVE_RANGE.start.toFloat()..ToolConversions.CURVE_RANGE.endInclusive.toFloat(),
                            ) { v -> setPressure(pen.pressureLow, pen.pressureHigh, v.toDouble()) }
                            val d = com.xnotes.core.tools.ToolConfig()
                            PillRow(
                                1, XnotesIcons.restore, IconRole.CONNECT, stringResource(R.string.skui_pressure_reset),
                                stringResource(R.string.skui_pressure_reset_about),
                                enabled = pen.pressureLow != d.pressureLow ||
                                    pen.pressureHigh != d.pressureHigh ||
                                    pen.pressureCurve != d.pressureCurve,
                            ) { setPressure(d.pressureLow, d.pressureHigh, d.pressureCurve) }
                            // The reference sits under the controls it talks about, so a stroke that
                            // came out wrong can be read about and fixed without leaving the page.
                            SubHeading(1, stringResource(R.string.skui_fix_heading))
                            PRESSURE_FIXES.forEach { (symptom, remedy) ->
                                ExplainedRow(2, XnotesIcons.idea, IconRole.VIEW, stringResource(symptom), stringResource(remedy))
                            }
                        }

                        UiSection.FOUNDATION -> {
                            SwitchRow(
                                1, XnotesIcons.palette, IconRole.VIEW,
                                stringResource(R.string.app_name) + " UI",
                                stringResource(R.string.skui_master_about),
                                ui.enabled,
                            ) { set(ui.copy(enabled = it)) }
                            ColorPreview()
                            ColourRows(section, ui, { pickingSlot = it }, { pickingRole = it }, ::set)
                        }

                        UiSection.TEXT -> {
                            TypePreview(ui)
                            ColourRows(section, ui, { pickingSlot = it }, { pickingRole = it }, ::set)
                            ValueRow(1, XnotesIcons.fontFace, stringResource(R.string.skui_font), UiFonts.label(ui.fontFile), UiFonts.family(ui.fontFile)) { pickingFont = true }
                            SliderRow(1, XnotesIcons.zoomIn, stringResource(R.string.skui_text_size), ui.fontSizeSp, "${ui.fontSizeSp} sp", 9f..30f) {
                                set(ui.copy(fontSizeSp = it))
                            }
                            SliderRow(1, XnotesIcons.bold, stringResource(R.string.skui_weight), ui.fontWeight, weightLabel(ui.fontWeight), 100f..900f, step = 100) {
                                set(ui.copy(fontWeight = it))
                            }
                        }

                        UiSection.BUTTONS -> {
                            ButtonPreview()
                            ColourRows(section, ui, { pickingSlot = it }, { pickingRole = it }, ::set)
                        }

                        UiSection.SWITCHES -> {
                            SwitchPreview()
                            ColourRows(section, ui, { pickingSlot = it }, { pickingRole = it }, ::set)
                        }

                        UiSection.MENUS -> {
                            ColourRows(section, ui, { pickingSlot = it }, { pickingRole = it }, ::set, splitAt = SokkiRole.ICON_CONNECT, splitTitle = stringResource(R.string.skui_menu_icons))
                        }

                        UiSection.DIALOGS, UiSection.LISTS, UiSection.NOTE_PAGE, UiSection.TOASTS,
                        UiSection.SETTINGS, UiSection.BARS, UiSection.TABS, UiSection.PANELS ->
                            ColourRows(section, ui, { pickingSlot = it }, { pickingRole = it }, ::set)

                        UiSection.SHAPE -> {
                            ShapePreview(ui)
                            SliderRow(1, XnotesIcons.minus, stringResource(R.string.skui_border_width), ui.borderWidthDp, borderLabel(ui.borderWidthDp), 0f..8f) {
                                set(ui.copy(borderWidthDp = it))
                            }
                            SliderRow(1, XnotesIcons.shape, stringResource(R.string.skui_corner), ui.cornerRadiusDp, cornerLabel(ui.cornerRadiusDp), 0f..32f) {
                                set(ui.copy(cornerRadiusDp = it))
                            }
                            ColourRows(section, ui, { pickingSlot = it }, { pickingRole = it }, ::set)
                        }

                        UiSection.THIS_PAGE -> {
                            IconPreview(ui)
                            SliderRow(1, XnotesIcons.zoomIn, stringResource(R.string.skui_icon_size), ui.iconSizeDp, "${ui.iconSizeDp} dp", 12f..40f) {
                                set(ui.copy(iconSizeDp = it))
                            }
                            SliderRow(1, XnotesIcons.margins, stringResource(R.string.skui_row_spacing), ui.rowPaddingDp, "${ui.rowPaddingDp} dp", 0f..20f) {
                                set(ui.copy(rowPaddingDp = it))
                            }
                            ColourRows(section, ui, { pickingSlot = it }, { pickingRole = it }, ::set, splitAt = SokkiRole.SECTION_BASE, splitTitle = stringResource(R.string.skui_section_icons))
                        }

                        UiSection.MAINTENANCE -> {
                            PillRow(
                                1, XnotesIcons.restore, IconRole.CONNECT, stringResource(R.string.skui_reset_order),
                                stringResource(R.string.skui_reset_order_about),
                                enabled = ui.sectionOrder.isNotEmpty(),
                            ) { set(ui.copy(sectionOrder = emptyList())) }
                            PillRow(
                                1, XnotesIcons.trash, null, stringResource(R.string.skui_reset_colours),
                                stringResource(R.string.skui_reset_colours_about), destructive = true,
                            ) { confirmColours = true }
                        }
                    }
                }
            }
        }
    }

    if (showExim) {
        SokkiExportImportPanel(
            editor = editor,
            onDismiss = { showExim = false },
            onFinished = onClosePage,
        )
    }

    pickingSlot?.let { slot ->
        SokkiColorPickerDialog(
            title = stringResource(slot.label),
            initial = ui.color(slot),
            default = slot.default,
            recent = editor.recentUiColors,
            onDismiss = { pickingSlot = null },
            onConfirm = { c ->
                editor.applySokkiUi(ui.withColor(slot, c), remember = c)
                pickingSlot = null
            },
        )
    }
    pickingRole?.let { r ->
        SokkiColorPickerDialog(
            title = stringResource(r.label),
            initial = ui.role(r),
            default = r.default(ui),
            recent = editor.recentUiColors,
            onDismiss = { pickingRole = null },
            onConfirm = { c ->
                // A role confirmed at its default is handed back to it, so it keeps following.
                editor.applySokkiUi(ui.withRole(r, c), remember = c)
                pickingRole = null
            },
        )
    }
    if (pickingFont) {
        SokkiFontPickerDialog(
            current = ui.fontFile,
            onDismiss = { pickingFont = false },
            onPick = { set(ui.copy(fontFile = it)); pickingFont = false },
            onImport = { pickingFont = false; onImportFont() },
        )
    }
    if (pickingLanguage) {
        SokkiLanguageDialog(
            current = language,
            onDismiss = { pickingLanguage = false },
            onPick = { tag ->
                pickingLanguage = false
                (ctx as? android.app.Activity)?.let { AppLanguage.set(it, tag) }
                language = AppLanguage.current(ctx)
            },
        )
    }
    if (confirmColours) {
        AlertDialog(
            onDismissRequest = { confirmColours = false },
            title = { Text(stringResource(R.string.skui_reset_colours), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.skui_reset_colours_confirm)) },
            confirmButton = {
                TextButton(onClick = { set(ui.withDefaultColours()); confirmColours = false }, destructive = true) {
                    Text(stringResource(R.string.reset))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmColours = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

// ---- the index ---------------------------------------------------------------------------------

/**
 * The index: one small outlined chip for every section, each with its section's icon in the
 * section's colour and exactly as wide as its content. A tap unfolds the section and scrolls to
 * it; a long press lifts the chip, the others reorder under the finger as it moves, and the
 * sections below take the new order on release.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipIndex(sections: List<UiSection>, onJump: (UiSection) -> Unit, onReorder: (List<String>) -> Unit) {
    val incoming = sections.map { it.key }
    var order by remember { mutableStateOf(incoming) }
    var dragging by remember { mutableStateOf<String?>(null) }
    // All three in root coordinates: the finger, where in the chip it took hold, and the place the
    // lifted chip holds in the grid — the chip is drawn at the finger, away from that place.
    var pointer by remember { mutableStateOf(Offset.Zero) }
    var grab by remember { mutableStateOf(Offset.Zero) }
    var slot by remember { mutableStateOf(Offset.Zero) }
    val bounds = remember { HashMap<String, Rect>() }
    val byKey = sections.associateBy { it.key }
    LaunchedEffect(incoming) { if (dragging == null) order = incoming }

    val chipText = 12.sp
    val iconSize = labelIconSize(chipText, floor = 0.dp)
    val frame = role(SokkiRole.CHIP_FRAME)
    val ink = role(SokkiRole.CHIP_TEXT)
    val ground = LocalPalette.current.bg.toComposeColor()

    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        order.forEach { k ->
            val section = byKey[k] ?: return@forEach
            key(k) {
                val lifted = dragging == k
                // The outer box is the chip's place in the grid and takes the touches; the chip
                // inside it is what floats.
                Box(
                    Modifier
                        .zIndex(if (lifted) 1f else 0f)
                        .onGloballyPositioned {
                            val rect = it.boundsInRoot()
                            bounds[k] = rect
                            if (dragging == k) slot = rect.topLeft
                        }
                        .pointerInput(k) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val held = awaitLongPressOrCancellation(down.id)
                                if (held == null) {
                                    // Let go before the long press: a tap, unless the finger
                                    // wandered off (the page scrolled instead).
                                    val up = currentEvent.changes.firstOrNull { it.id == down.id }
                                    if (up != null && !up.pressed &&
                                        (up.position - down.position).getDistance() < viewConfiguration.touchSlop
                                    ) {
                                        onJump(section)
                                    }
                                } else {
                                    val place = bounds[k]?.topLeft ?: Offset.Zero
                                    slot = place
                                    grab = held.position
                                    pointer = place + held.position
                                    dragging = k
                                    drag(held.id) { change ->
                                        pointer += change.positionChange()
                                        change.consume()
                                        order = reordered(order, k, pointer, bounds)
                                    }
                                    dragging = null
                                    onReorder(order)
                                }
                            }
                        },
                ) {
                    Row(
                        Modifier
                            .graphicsLayer {
                                if (lifted) {
                                    translationX = pointer.x - grab.x - slot.x
                                    translationY = pointer.y - grab.y - slot.y
                                    scaleX = 1.12f
                                    scaleY = 1.12f
                                }
                            }
                            .clip(CircleShape)
                            .background(ground)
                            .border(if (lifted) PILL_MAIN else PILL_REGULAR, frame, CircleShape)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(section.icon(), null, tint = role(section.kind.colorRole), modifier = Modifier.size(iconSize))
                        Spacer(Modifier.width(iconSize / 2))
                        Text(stringResource(section.title), fontSize = chipText, color = ink, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

/**
 * [order] with [key] moved to the place of the chip under [at] — once the finger has passed that
 * chip's middle, or left the dragged chip's own line. Without that, two chips of unequal width swap
 * back and forth under a resting finger.
 */
private fun reordered(order: List<String>, key: String, at: Offset, bounds: Map<String, Rect>): List<String> {
    val own = bounds[key] ?: return order
    val target = order.firstOrNull { it != key && bounds[it]?.contains(at) == true } ?: return order
    val from = order.indexOf(key)
    val to = order.indexOf(target)
    val there = bounds.getValue(target)
    val passed = if (to > from) {
        at.y > own.bottom || at.x >= there.center.x
    } else {
        at.y < own.top || at.x <= there.center.x
    }
    if (!passed) return order
    return order.toMutableList().apply {
        removeAt(from)
        add(to, key)
    }
}

// ---- structure ---------------------------------------------------------------------------------

/**
 * A section's heading: the 1 px divider that stays whether the section is folded or open, the
 * section's icon in its colour, the title — bold, underlined only as wide as its own words — and
 * › folded or ⌄ open at the row's end. The whole row folds and unfolds the section.
 *
 * The underline is sized with IntrinsicSize.Max: with Min a Japanese title, which may break after
 * every character, shrinks to one character wide.
 */
@Composable
private fun SectionHeading(section: UiSection, open: Boolean, onToggle: () -> Unit) {
    val heading = role(SokkiRole.PAGE_HEADING)
    val iconSize = labelIconSize(HEADING)
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(role(SokkiRole.PAGE_DIVIDER)))
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(section.icon(), null, tint = role(section.kind.colorRole), modifier = Modifier.size(iconSize))
            Spacer(Modifier.width(iconSize / 2))
            Column(Modifier.width(IntrinsicSize.Max)) {
                Text(stringResource(section.title), fontSize = HEADING, fontWeight = FontWeight.Bold, color = heading, maxLines = 1, softWrap = false)
                Spacer(Modifier.height(3.dp))
                Box(Modifier.fillMaxWidth().height(2.dp).background(heading))
            }
            Spacer(Modifier.weight(1f))
            Text(if (open) "⌄" else "›", fontSize = HEADING, fontWeight = FontWeight.Bold, color = heading)
        }
    }
}

/** A sub-heading inside a section: bold and underlined like a heading, its rows one level deeper. */
@Composable
private fun SubHeading(level: Int, text: String) {
    val heading = role(SokkiRole.PAGE_HEADING)
    Column(Modifier.padding(start = indent(level), end = 16.dp, top = 8.dp, bottom = 2.dp).width(IntrinsicSize.Max)) {
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = heading, maxLines = 1, softWrap = false)
        Spacer(Modifier.height(2.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(heading))
    }
}

/** How far a label's text starts from its row's edge: the icon and the gap after it. */
@Composable
private fun gutter(size: TextUnit = LABEL): Dp = labelIconSize(size) * 1.5f

/**
 * A label with its icon. The icon is as tall as the label's line — 1.25 × the text, never under
 * 18 dp — and stands in a box one line high, so it is centred on the label's FIRST line however
 * far the label wraps.
 */
@Composable
private fun LabelLine(icon: ImageVector, tint: Color, label: String, color: Color, bold: Boolean, modifier: Modifier = Modifier, size: TextUnit = LABEL) {
    val iconSize = labelIconSize(size)
    val line = with(LocalDensity.current) { (size * 1.3f).toDp() }.coerceAtLeast(iconSize)
    Row(modifier, verticalAlignment = Alignment.Top) {
        Box(Modifier.size(iconSize, line), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(iconSize))
        }
        Spacer(Modifier.width(iconSize / 2))
        Text(label, fontSize = size, lineHeight = size * 1.3f, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, color = color)
    }
}

/** The thin dim-gold bar down the left edge of an item that carries an explanation. */
@Composable
private fun RowScope.LeftRule() {
    Box(Modifier.width(2.dp).fillMaxHeight().background(role(SokkiRole.PAGE_NOTE)))
    Spacer(Modifier.width(10.dp))
}

/**
 * The one row shape: no minimum height, and a vertical padding that is the page's own density
 * setting (2 dp by default), so the page tightens or opens up as it is edited.
 */
@Composable
private fun RowScaffold(level: Int, ruled: Boolean, onClick: (() -> Unit)? = null, content: @Composable RowScope.() -> Unit) {
    val pad = LocalSokkiUi.current.rowPaddingDp.dp
    val base = Modifier.fillMaxWidth()
    Row(
        modifier = (if (onClick != null) base.clickable(onClick = onClick) else base)
            .padding(start = indent(level), end = 16.dp, top = pad, bottom = pad)
            .then(if (ruled) Modifier.height(IntrinsicSize.Min) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

// ---- rows --------------------------------------------------------------------------------------

/**
 * An item with an explanation: its icon and bold label, a tag line where the item has a real
 * identifier, the description in dim gold, and the left rule down all of it. [trailing] is the
 * control at the row's end, when it has one.
 */
@Composable
private fun ExplainedRow(
    level: Int,
    icon: ImageVector,
    iconRole: IconRole?,
    label: String,
    note: String?,
    tag: String? = null,
    tagNote: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val noteColor = role(SokkiRole.PAGE_NOTE)
    val ruled = note != null || tag != null
    RowScaffold(level, ruled, onClick) {
        if (ruled) LeftRule()
        Column(Modifier.weight(1f)) {
            LabelLine(icon, role((iconRole ?: iconRoleOf(icon)).role), label, role(SokkiRole.PAGE_LABEL), bold = true)
            if (tag != null) {
                Row(Modifier.padding(start = gutter())) {
                    Text(tag, fontSize = NOTE, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = role(SokkiRole.PAGE_HEADING))
                    if (tagNote != null) Text("  ·  $tagNote", fontSize = NOTE, color = noteColor)
                }
            }
            if (note != null) Text(note, Modifier.padding(start = gutter()), fontSize = NOTE, color = noteColor)
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

/**
 * A row that does something when tapped: an outlined pill that hugs its label, its icon inside, a
 * › when it opens something, and the explanation beneath, in line with the label's text. Only the
 * pill takes the tap. [main] is the section's main action; [warn] paints the explanation in the
 * warning colour (no backup directory yet).
 */
@Composable
private fun PillRow(
    level: Int,
    icon: ImageVector,
    iconRole: IconRole?,
    label: String,
    note: String,
    main: Boolean = false,
    opens: Boolean = false,
    destructive: Boolean = false,
    enabled: Boolean = true,
    warn: Boolean = false,
    onClick: () -> Unit,
) {
    RowScaffold(level, ruled = true) {
        LeftRule()
        Column(Modifier.weight(1f).padding(vertical = 3.dp)) {
            SokkiPill(label, main = main, opens = opens, destructive = destructive, enabled = enabled, icon = icon, iconRole = iconRole, fontSize = LABEL, onClick = onClick)
            Text(
                note,
                // In line with the label inside the pill: the pill's own padding, then the icon.
                Modifier.padding(start = 16.dp + gutter(), top = 2.dp),
                fontSize = NOTE,
                color = role(if (warn) SokkiRole.PAGE_WARNING else SokkiRole.PAGE_NOTE),
            )
        }
    }
}

@Composable
private fun SwitchRow(level: Int, icon: ImageVector, iconRole: IconRole?, label: String, about: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    ExplainedRow(level, icon, iconRole, label, about, onClick = { onChange(!checked) }) {
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** A value that opens a picker: the value itself, in its own glyphs, is the affordance. */
@Composable
private fun ValueRow(level: Int, icon: ImageVector, label: String, value: String, family: FontFamily?, onClick: () -> Unit) {
    RowScaffold(level, ruled = false, onClick = onClick) {
        LabelLine(icon, role(iconRoleOf(icon).role), label, role(SokkiRole.PAGE_LABEL), bold = true, modifier = Modifier.weight(1f))
        Text(value, fontFamily = family ?: FontFamily.Default, fontSize = LABEL, color = role(SokkiRole.PAGE_NOTE), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SliderRow(
    level: Int,
    icon: ImageVector,
    label: String,
    value: Int,
    valueText: String,
    range: ClosedFloatingPointRange<Float>,
    step: Int = 1,
    onChange: (Int) -> Unit,
) {
    val pad = LocalSokkiUi.current.rowPaddingDp.dp
    Column(Modifier.fillMaxWidth().padding(start = indent(level), end = 16.dp, top = pad, bottom = pad)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LabelLine(icon, role(iconRoleOf(icon).role), label, role(SokkiRole.PAGE_LABEL), bold = true, modifier = Modifier.weight(1f))
            Text(valueText, fontSize = NOTE, color = role(SokkiRole.PAGE_NOTE))
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { v -> onChange((v / step).roundToInt() * step) },
            valueRange = range,
            modifier = Modifier.fillMaxWidth().height(28.dp),
        )
    }
}

/**
 * The swatch rows of [section]: its foundation colours, then its item roles — each in the section
 * its item belongs to. [splitAt] opens a sub-heading before that role (the menu icons, the section
 * icons), whose rows sit one level deeper.
 */
@Composable
private fun ColourRows(
    section: UiSection,
    ui: SokkiUi,
    onPickSlot: (ColorSlot) -> Unit,
    onPickRole: (SokkiRole) -> Unit,
    set: (SokkiUi) -> Unit,
    splitAt: SokkiRole? = null,
    splitTitle: String? = null,
) {
    ColorSlot.of(section).forEach { slot ->
        val value = ui.color(slot)
        SwatchRow(
            1, stringResource(slot.label), stringResource(slot.about), value,
            changed = value != slot.default,
            onReset = { set(ui.withColor(slot, slot.default)) },
        ) { onPickSlot(slot) }
    }
    var level = 1
    var group = 0
    SokkiRole.of(section).forEach { r ->
        if (r == splitAt && splitTitle != null) {
            SubHeading(1, splitTitle)
            level = 2
        }
        if (r.group != 0 && r.group != group) {
            SubHeading(1, stringResource(r.group))
            level = 2
        }
        group = r.group
        SwatchRow(
            level, stringResource(r.label), null, ui.role(r),
            changed = r.key in ui.roles,
            onReset = { set(ui.withRole(r, null)) },
        ) { onPickRole(r) }
    }
}

/** One colour: what it paints, its value, a ↺ once it has left its default, and the swatch. */
@Composable
private fun SwatchRow(level: Int, label: String, about: String?, value: Rgba, changed: Boolean, onReset: () -> Unit, onClick: () -> Unit) {
    val ui = LocalSokkiUi.current
    val shape = RoundedCornerShape(ui.cornerRadiusDp.dp.coerceAtMost(13.dp))
    ExplainedRow(
        level, XnotesIcons.palette, IconRole.VIEW, label,
        note = if (about == null) argbHex(value) else "$about  ·  ${argbHex(value)}",
        onClick = onClick,
    ) {
        if (changed) {
            Icon(
                XnotesIcons.restore, stringResource(R.string.reset),
                tint = role(SokkiRole.ICON_CONNECT),
                modifier = Modifier.clip(CircleShape).clickable(onClick = onReset).padding(5.dp).size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        // The swatch is a live preview of the very border and corner being edited elsewhere.
        Box(
            Modifier
                .size(26.dp)
                .clip(shape)
                .background(value.toComposeColor())
                .border(ui.borderWidthDp.dp.coerceAtLeast(1.dp), role(SokkiRole.SWATCH_FRAME), shape),
        )
    }
}

/**
 * What the pad has measured. The band the response is set from is p5–p95, so that pair is the line
 * that reads as the answer; the outright min/max sit behind it as the sanity check that the pen is
 * reporting a range at all rather than a constant.
 */
@Composable
private fun ReadoutRow(level: Int, stats: PressureStats) {
    RowScaffold(level, ruled = false) {
        Column(Modifier.weight(1f)) {
            Text(
                if (stats.hasData) stringResource(R.string.skui_measured, pct(stats.p5), pct(stats.p95)) else stringResource(R.string.skui_measured_none),
                fontSize = LABEL,
                fontFamily = FontFamily.Monospace,
                color = role(SokkiRole.PAGE_LABEL),
            )
            Text(
                if (stats.hasData) stringResource(R.string.skui_measured_detail, pct(stats.current), pct(stats.min), pct(stats.max), stats.count)
                else stringResource(R.string.skui_measured_empty),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = role(SokkiRole.PAGE_NOTE),
            )
        }
    }
}

@Composable
private fun languageName(tag: String): String = when (tag) {
    "" -> stringResource(R.string.skui_language_system)
    "ja" -> "日本語"
    "en" -> "English"
    else -> java.util.Locale.forLanguageTag(tag).let { it.getDisplayName(it) }
}

// ---- previews ----------------------------------------------------------------------------------

/** The frame every preview sits in: indented like a row, drawn with the live border and corner. */
@Composable
private fun PreviewFrame(content: @Composable () -> Unit) {
    val palette = LocalPalette.current
    val ui = LocalSokkiUi.current
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = indent(1), end = 16.dp, top = 4.dp, bottom = 6.dp)
            .clip(RoundedCornerShape(ui.cornerRadiusDp.dp))
            .background(palette.surface.toComposeColor())
            .border(ui.borderWidthDp.dp, palette.border.toComposeColor(), RoundedCornerShape(ui.cornerRadiusDp.dp))
            .padding(10.dp),
    ) { content() }
}

@Composable
private fun ColorPreview() {
    val palette = LocalPalette.current
    PreviewFrame {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.skui_preview_primary), fontSize = 15.sp, color = palette.text.toComposeColor())
            Text(stringResource(R.string.skui_preview_secondary), fontSize = 12.sp, color = palette.textDim.toComposeColor())
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(14.dp).background(palette.accent.toComposeColor()))
                Text(stringResource(R.string.skui_slot_accent), fontSize = 12.sp, color = palette.accent.toComposeColor())
            }
        }
    }
}

@Composable
private fun TypePreview(ui: SokkiUi) {
    val palette = LocalPalette.current
    val family = UiFonts.family(ui.fontFile) ?: FontFamily.Default
    PreviewFrame {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                stringResource(R.string.app_name),
                fontFamily = family,
                fontSize = (ui.fontSizeSp + 4).sp,
                fontWeight = FontWeight(ui.fontWeight),
                color = palette.text.toComposeColor(),
            )
            Text(
                stringResource(R.string.skui_preview_type),
                fontFamily = family,
                fontSize = ui.fontSizeSp.sp,
                fontWeight = FontWeight(ui.fontWeight),
                color = palette.text.toComposeColor(),
            )
            Text(
                "0123456789  ·  the quick brown fox",
                fontFamily = family,
                fontSize = (ui.fontSizeSp - 3).sp,
                fontWeight = FontWeight(ui.fontWeight),
                color = palette.textDim.toComposeColor(),
            )
        }
    }
}

/** The three weights of a pill, and a disabled one, drawn by the very code every button uses. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ButtonPreview() {
    PreviewFrame {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SokkiPill(stringResource(R.string.skui_preview_main), main = true) {}
            SokkiPill(stringResource(R.string.skui_preview_regular)) {}
            SokkiPill(stringResource(R.string.delete), destructive = true) {}
            SokkiPill(stringResource(R.string.skui_preview_disabled), enabled = false) {}
        }
    }
}

@Composable
private fun SwitchPreview() {
    PreviewFrame {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            SokkiSwitch(true)
            SokkiSwitch(false)
            SokkiSwitch(true, compact = true)
            SokkiSwitch(false, compact = true)
        }
    }
}

/** Two frames at the live border and corner. The frames of the look are never filled. */
@Composable
private fun ShapePreview(ui: SokkiUi) {
    val palette = LocalPalette.current
    val shape = RoundedCornerShape(ui.cornerRadiusDp.dp)
    PreviewFrame {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(R.string.skui_preview_panel, R.string.skui_preview_menu).forEach { caption ->
                Box(
                    Modifier
                        .height(34.dp)
                        .weight(1f)
                        .clip(shape)
                        .background(palette.bg.toComposeColor())
                        .border(ui.borderWidthDp.dp, palette.border.toComposeColor(), shape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(caption), fontSize = 12.sp, color = palette.text.toComposeColor())
                }
            }
        }
    }
}

@Composable
private fun IconPreview(ui: SokkiUi) {
    PreviewFrame {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(XnotesIcons.home, XnotesIcons.edit, XnotesIcons.share, XnotesIcons.lock, XnotesIcons.trash)
                .forEach { icon ->
                    Icon(icon, null, tint = role(iconRoleOf(icon).role), modifier = Modifier.size(ui.iconSizeDp.dp))
                }
        }
    }
}

// ---- labels ------------------------------------------------------------------------------------

@Composable
private fun weightLabel(w: Int): String = stringResource(
    when (w) {
        100 -> R.string.skui_weight_100; 200 -> R.string.skui_weight_200; 300 -> R.string.skui_weight_300
        400 -> R.string.skui_weight_400; 500 -> R.string.skui_weight_500; 600 -> R.string.skui_weight_600
        700 -> R.string.skui_weight_700; 800 -> R.string.skui_weight_800
        else -> R.string.skui_weight_900
    },
)

/** The tools that read pressure — the ones this page's calibration writes. */
private val PRESSURE_TOOLS = listOf(Tool.PEN, Tool.CALLIGRAPHY, Tool.BRUSH, Tool.SPEED, Tool.TAPER)

/**
 * Symptom → slider. Two rules are worth carrying in mind while reading it, because they are what
 * make the wrong slider tempting: **Width is a multiplier on both ends**, so it moves the thick and
 * the thin together and can never change the ratio between them (Sensitivity is the only control
 * that moves the thin end alone); and **a dead zone is nearly always the band, not the curve** —
 * the press has drifted onto a rail, so the window moves rather than the S flattening.
 */
private val PRESSURE_FIXES = listOf(
    R.string.skui_fix_1 to R.string.skui_fix_1_do,
    R.string.skui_fix_2 to R.string.skui_fix_2_do,
    R.string.skui_fix_3 to R.string.skui_fix_3_do,
    R.string.skui_fix_4 to R.string.skui_fix_4_do,
    R.string.skui_fix_5 to R.string.skui_fix_5_do,
    R.string.skui_fix_6 to R.string.skui_fix_6_do,
    R.string.skui_fix_7 to R.string.skui_fix_7_do,
    R.string.skui_fix_8 to R.string.skui_fix_8_do,
)

/** Raw pressure as the percent of the reported range the readout and the sliders both speak in. */
private fun pct(p: Double) = "${(p * 100).roundToInt()}%"

private fun bandPercent(p: Double) = ToolConversions.pressureToPercent(p).roundToInt()

@Composable
private fun curveLabel(k: Double): String = stringResource(
    when {
        k < 0.5 -> R.string.skui_curve_linear
        k < 6 -> R.string.skui_curve_gentle
        k < 12 -> R.string.skui_curve_stock
        k < 18 -> R.string.skui_curve_nib
        else -> R.string.skui_curve_hard
    },
    k.roundToInt(),
)

@Composable
private fun borderLabel(dp: Int) = if (dp == 0) stringResource(R.string.skui_border_none) else "$dp dp"

@Composable
private fun cornerLabel(dp: Int) = if (dp == 0) stringResource(R.string.skui_corner_square) else "$dp dp"
