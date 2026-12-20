package com.xnotes.ui

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.widget.TextView
import android.widget.Toast
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.FloatingActionButtonElevation
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xnotes.R
import com.xnotes.settings.Chrome
import com.xnotes.settings.SokkiRole
import com.xnotes.settings.SokkiUi
import com.xnotes.ui.icons.XnotesIcons
import com.xnotes.ui.theme.LocalBasePalette
import com.xnotes.ui.theme.LocalPalette
import com.xnotes.ui.theme.LocalSokkiUi
import com.xnotes.ui.theme.toComposeColor
import java.util.IdentityHashMap

/**
 * The widgets of the black-yellow look (shiroikuma-sokki fork): the outlined pill, the outlined
 * switch, the menu row that is a full-width pill, and the small helpers upstream's own funnels call
 * through one-line hooks.
 *
 * Nothing here is ever filled. A main action is told from the others by weight alone — a 3 dp frame
 * and a bold label against 1.25 dp and normal — and a destructive one lends its red to frame and
 * label. Every colour is a role of the UI page ([SokkiRole]); with the page's master switch off,
 * each of these steps aside and upstream's Material widget is drawn instead.
 */

// ---- the look, and its colours ------------------------------------------------------------------

/** Whether the 白い熊 速記 look is on. Off, every widget below hands back to upstream's. */
@Composable
internal fun sokkiLook(): Boolean = LocalSokkiUi.current.enabled

/** The colour of an item role, as set on the UI page. */
@Composable
internal fun role(r: SokkiRole): Color = LocalSokkiUi.current.role(r).toComposeColor()

/** [r] while the look is on, else [off] — for a hook inside an upstream composable. */
@Composable
internal fun sokkiRole(r: SokkiRole, off: Color): Color = if (sokkiLook()) role(r) else off

/** The theme as last composed, for what is drawn outside a composition (a toast). */
internal object SokkiLive {
    @Volatile
    var ui: SokkiUi = SokkiUi()

    /** [r] for a draw scope, which is not a composition: the role while the look is on, else [off]. */
    fun role(r: SokkiRole, off: Color): Color = ui.let { if (it.enabled) it.role(r).toComposeColor() else off }

    /** The line, ring or handle of an overlay drawn over a picture; upstream's is white. */
    val overlayMark: Color get() = role(SokkiRole.OVERLAY_MARK, Color.White)

    /** What sets such a mark off from the picture, and shades what is cut away; upstream's is black. */
    val overlayHalo: Color get() = role(SokkiRole.OVERLAY_HALO, Color.Black)
}

internal const val DISABLED_ALPHA = 0.38f
internal val PILL_MAIN = 3.dp
internal val PILL_REGULAR = 1.25.dp

// ---- icons coloured by what a row does ----------------------------------------------------------

/** What a row does, which is what its icon's colour says. */
internal enum class IconRole(val role: SokkiRole) {
    CONNECT(SokkiRole.ICON_CONNECT),
    MESSAGE(SokkiRole.ICON_MESSAGE),
    CONTACT(SokkiRole.ICON_CONTACT),
    SHARE(SokkiRole.ICON_SHARE),
    VIEW(SokkiRole.ICON_VIEW),
    BLOCK(SokkiRole.ICON_BLOCK),
    DELETE(SokkiRole.MENU_DELETE),
}

/**
 * Upstream's icons by what the rows that carry them do. A menu item has no "this row shares" flag,
 * but its icon is as good as one, so the role is told from the icon and every call site stays as
 * upstream wrote it. An icon that is not listed is a plain view / open row, in the accent.
 */
private val ICON_ROLES: IdentityHashMap<ImageVector, IconRole> by lazy {
    IdentityHashMap<ImageVector, IconRole>().apply {
        with(XnotesIcons) {
            // brings in, restores, steps back and forth, adds
            listOf(restore, undo, redo, link, importDoc, download, plus, newFolder, play, camera, mic)
                .forEach { put(it, IconRole.CONNECT) }
            // writes
            listOf(edit, note, text, textBox, tableEdit, markup, highlight, bold, italic, underline, strikethrough, fontFace)
                .forEach { put(it, IconRole.MESSAGE) }
            // about, and the people behind it
            listOf(info, heart, github, idea, bug, bookmark, bookmarkFilled, pin)
                .forEach { put(it, IconRole.CONTACT) }
            // copies, shares, exports, moves elsewhere
            listOf(share, copy, cut, paste, duplicate, exportDoc, save, extract, moveToFolder, split, pdfFile, pdf, scissors)
                .forEach { put(it, IconRole.SHARE) }
            // locks, hides, breaks a tie, stops
            listOf(lock, unlock, eyeOff, unlink, close, stop, ungroup, closeOthers, closeRight, separate, toolbarHide)
                .forEach { put(it, IconRole.BLOCK) }
            // starts something that then runs by itself
            listOf(hourglass, pomodoro, stopwatch).forEach { put(it, IconRole.CONNECT) }
            // 0.9.14 Drive sync: what comes down brings in, what goes up sends away, a clash stops
            listOf(pull, fetch, fromDrive).forEach { put(it, IconRole.CONNECT) }
            listOf(push, sync, cloud).forEach { put(it, IconRole.SHARE) }
            listOf(conflict, alert, exclaim).forEach { put(it, IconRole.BLOCK) }
            listOf(textCode, filePlus).forEach { put(it, IconRole.MESSAGE) }
            put(trash, IconRole.DELETE)
        }
    }
}

internal fun iconRoleOf(icon: ImageVector?): IconRole = ICON_ROLES[icon] ?: IconRole.VIEW

/** The tint of [icon] on a list or drawer row: its role's colour, or [off] with the look off. */
@Composable
internal fun sokkiIconTint(icon: ImageVector, off: Color): Color =
    if (sokkiLook()) role(iconRoleOf(icon).role) else off

/** An icon is as tall as its label's line: 1.25 × the text size, and never under 18 dp. */
@Composable
internal fun labelIconSize(fontSize: TextUnit, floor: Dp = 18.dp): Dp =
    with(LocalDensity.current) { (fontSize * 1.25f).toDp() }.coerceAtLeast(floor)

/** Icons the look needs and upstream's set lacks, drawn at the set's own stroke. */
internal object SokkiIcons {
    private fun icon(vararg pathData: String): ImageVector {
        val nodes = PathParser().parsePathString(pathData.joinToString(" ")).toNodes()
        return ImageVector.Builder("sk", 24.dp, 24.dp, 24f, 24f).addPath(
            pathData = nodes,
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ).build()
    }

    val globe = icon(
        "M2 12a10 10 0 1 0 20 0a10 10 0 1 0-20 0", "M2 12h20",
        "M12 2a15.3 15.3 0 0 1 4 10a15.3 15.3 0 0 1-4 10a15.3 15.3 0 0 1-4-10a15.3 15.3 0 0 1 4-10Z",
    )
    val pill = icon("M8 7h8a5 5 0 0 1 0 10H8A5 5 0 0 1 8 7Z")
    val switch = icon("M8 6h8a6 6 0 0 1 0 12H8A6 6 0 0 1 8 6Z", "M14 12a2 2 0 1 0 4 0a2 2 0 1 0-4 0")
    val dialog = icon("M5 4h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2Z", "M3 9h18", "M13 16h4")
    val toast = icon("M4 9h16a2 2 0 0 1 2 2v2a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2v-2a2 2 0 0 1 2-2Z", "M6 12h8")
    val key = icon("M4 15a4 4 0 1 0 8 0a4 4 0 1 0-8 0", "M10.8 12.2 20 3", "M17 6l3 3", "M14 9l2 2")
}

// ---- pills --------------------------------------------------------------------------------------

/** Set by a dialog around its confirming slot: the one button there is the main pill. */
internal val LocalPillMain = compositionLocalOf { false }

/**
 * The frame every pill shares: fully round, the ground showing through, the whole of it the touch
 * target. [content] is laid out in a row with the pill's label colour and weight provided.
 */
@Composable
internal fun SokkiPillBox(
    modifier: Modifier = Modifier,
    main: Boolean = false,
    destructive: Boolean = false,
    enabled: Boolean = true,
    padding: Dp = 16.dp,
    onClick: () -> Unit,
    content: @Composable RowScope.() -> Unit,
) {
    val base = role(if (destructive) SokkiRole.BUTTON_DELETE else SokkiRole.BUTTON_FRAME)
    val ink = role(if (destructive) SokkiRole.BUTTON_DELETE else SokkiRole.BUTTON_TEXT)
    val fade = if (enabled) 1f else DISABLED_ALPHA
    Row(
        modifier
            .clip(CircleShape)
            .background(role(SokkiRole.BUTTON_GROUND))
            .border(if (main) PILL_MAIN else PILL_REGULAR, base.copy(alpha = base.alpha * fade), CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = base.copy(alpha = 0.3f)),
                onClick = onClick,
            )
            .padding(horizontal = padding, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides ink.copy(alpha = ink.alpha * fade)) {
            ProvideTextStyle(LocalTextStyle.current.copy(fontWeight = if (main) FontWeight.Bold else FontWeight.Normal)) {
                content()
            }
        }
    }
}

/**
 * An action as a pill. [main] is the one thing its block is for; [opens] adds the › of a row that
 * leads somewhere; [icon] sits inside the pill at the left, coloured by what the action does.
 */
@Composable
internal fun SokkiPill(
    label: String,
    modifier: Modifier = Modifier,
    main: Boolean = false,
    opens: Boolean = false,
    destructive: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    iconRole: IconRole? = null,
    fontSize: TextUnit = 14.sp,
    onClick: () -> Unit,
) {
    SokkiPillBox(modifier, main, destructive, enabled, onClick = onClick) {
        if (icon != null) {
            val tint = if (destructive) LocalContentColor.current
            else role((iconRole ?: iconRoleOf(icon)).role).let { if (enabled) it else it.copy(alpha = DISABLED_ALPHA) }
            Icon(icon, null, tint = tint, modifier = Modifier.size(labelIconSize(fontSize)))
            Spacer(Modifier.width(8.dp))
        }
        Text(label, fontSize = fontSize, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        if (opens) {
            Spacer(Modifier.width(8.dp))
            Text("›", fontSize = fontSize * 1.2f)
        }
    }
}

/** Material's text button, as a pill. Shadows material3's for same-package callers that import no other. */
@Composable
internal fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
    main: Boolean = LocalPillMain.current,
    content: @Composable RowScope.() -> Unit,
) {
    if (!sokkiLook()) {
        androidx.compose.material3.TextButton(onClick = onClick, modifier = modifier, enabled = enabled, content = content)
        return
    }
    SokkiPillBox(modifier, main, destructive, enabled, onClick = onClick, content = content)
}

/** Material's filled button — upstream's "the one way ahead" — as the main pill. */
@Composable
internal fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    content: @Composable RowScope.() -> Unit,
) {
    if (!sokkiLook()) {
        androidx.compose.material3.Button(onClick = onClick, modifier = modifier, enabled = enabled, shape = shape, colors = colors, content = content)
        return
    }
    SokkiPillBox(modifier, main = true, enabled = enabled, onClick = onClick, content = content)
}

/** Material's tonal button, as a regular pill. */
@Composable
internal fun FilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.filledTonalShape,
    colors: ButtonColors = ButtonDefaults.filledTonalButtonColors(),
    content: @Composable RowScope.() -> Unit,
) {
    if (!sokkiLook()) {
        androidx.compose.material3.FilledTonalButton(onClick = onClick, modifier = modifier, enabled = enabled, shape = shape, colors = colors, content = content)
        return
    }
    SokkiPillBox(modifier, enabled = enabled, onClick = onClick, content = content)
}

/** A button of a dialog's foot (upstream's [SheetButton]) as a pill of the same height and width. */
@Composable
internal fun SokkiSheetPill(label: String, modifier: Modifier, kind: ButtonKind, enabled: Boolean, onClick: () -> Unit) {
    val main = kind == ButtonKind.CONFIRM || kind == ButtonKind.DESTROY
    val destructive = kind == ButtonKind.DESTROY || kind == ButtonKind.DISCARD
    SokkiPillBox(modifier.height(44.dp), main, destructive, enabled, padding = 12.dp, onClick = onClick) {
        Text(label, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A button on a tool menu's sheet (upstream's [MenuAction]) as a regular pill with its icon inside. */
@Composable
internal fun SokkiActionPill(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    SokkiPillBox(modifier.height(44.dp), padding = 10.dp, onClick = onClick) {
        Icon(icon, null, tint = role(iconRoleOf(icon).role), modifier = Modifier.size(labelIconSize(13.sp)))
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ---- the switch ---------------------------------------------------------------------------------

/**
 * The outlined switch: a round 2 dp outline with a solid dot inside it — right and in the accent
 * when on, left and in the opaque dim yellow when off. One shape for both states; nothing filled.
 */
@Composable
internal fun SokkiSwitch(checked: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true, compact: Boolean = false) {
    val base = role(if (checked) SokkiRole.SWITCH_ON else SokkiRole.SWITCH_OFF)
    val color = if (enabled) base else base.copy(alpha = base.alpha * DISABLED_ALPHA)
    val height = if (compact) 24.dp else 28.dp
    val dot = height * 0.46f
    val bias by animateFloatAsState(if (checked) 1f else -1f, tween(180, easing = LinearOutSlowInEasing), label = "sokkiSwitch")
    Box(
        modifier
            .requiredSize(width = if (compact) 44.dp else 52.dp, height = height)
            .border(2.dp, color, CircleShape)
            .padding((height - dot) / 2),
        contentAlignment = BiasAlignment(bias, 0f),
    ) {
        Box(Modifier.requiredSize(dot).background(color, CircleShape))
    }
}

/** Material's switch, as the outlined one. Shadows material3's for same-package callers. */
@Composable
internal fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (!sokkiLook()) {
        androidx.compose.material3.Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier, enabled = enabled)
        return
    }
    val toggle = if (onCheckedChange == null) Modifier else Modifier.toggleable(
        value = checked,
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        enabled = enabled,
        role = Role.Switch,
        onValueChange = onCheckedChange,
    )
    SokkiSwitch(checked, modifier.then(toggle), enabled)
}

/** An on / off setting upstream draws as a check box: the compact outlined switch with the look on. */
@Composable
internal fun SokkiOnOff(checked: Boolean, onChange: (Boolean) -> Unit) {
    if (sokkiLook()) {
        SokkiSwitch(checked, Modifier.padding(start = 10.dp, top = 8.dp, end = 10.dp, bottom = 8.dp), compact = true)
    } else {
        androidx.compose.material3.Checkbox(checked = checked, onCheckedChange = onChange)
    }
}

// ---- menus --------------------------------------------------------------------------------------

/** Set around the rows of a pure choice list, which stay plain rows with the current one marked. */
internal val LocalMenuChoice = compositionLocalOf { false }

/** What the row being built does, when the funnel that builds it knows its icon. */
internal val LocalMenuIconRole = compositionLocalOf<IconRole?> { null }

/**
 * A menu's action row: an outlined pill across the menu, 1.25 dp, its icon inside at the left in the
 * colour of what the row does, the label after it, and whatever upstream puts at the end (the › of
 * a row that opens further rows). A destructive row lends its red to frame, icon and label; a
 * disabled one fades to 38 %; the current one of a list of choices with icons wears the selection.
 */
@Composable
internal fun SokkiMenuRow(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier,
    leadingIcon: (@Composable () -> Unit)?,
    trailingIcon: (@Composable () -> Unit)?,
    enabled: Boolean,
    selected: Boolean,
    danger: Boolean,
) {
    val fade = if (enabled) 1f else DISABLED_ALPHA
    val delete = role(SokkiRole.MENU_DELETE)
    val frame = (if (danger) delete else role(SokkiRole.MENU_ROW_FRAME)).let { it.copy(alpha = it.alpha * fade) }
    val label = when {
        danger -> delete
        selected -> role(SokkiRole.SELECTION_INK)
        else -> role(SokkiRole.MENU_LABEL)
    }.let { it.copy(alpha = it.alpha * fade) }
    val iconTint = when {
        danger -> delete
        selected -> role(SokkiRole.SELECTION_INK)
        else -> role((LocalMenuIconRole.current ?: IconRole.VIEW).role)
    }.let { it.copy(alpha = it.alpha * fade) }
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .sizeIn(minWidth = 112.dp, maxWidth = 280.dp, minHeight = 42.dp)
            .clip(CircleShape)
            .background(if (selected) role(SokkiRole.SELECTION_GROUND) else Color.Transparent)
            .border(PILL_REGULAR, frame, CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = frame.copy(alpha = 0.3f)),
                onClick = onClick,
            )
            .padding(start = 14.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            CompositionLocalProvider(LocalContentColor provides iconTint) {
                Box(Modifier.padding(end = 12.dp).widthIn(min = 20.dp), contentAlignment = Alignment.Center) { leadingIcon() }
            }
        }
        CompositionLocalProvider(LocalContentColor provides label) {
            ProvideTextStyle(TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal)) {
                Box(Modifier.weight(1f).padding(vertical = 6.dp)) { text() }
            }
            if (trailingIcon != null) Box(Modifier.padding(start = 12.dp)) { trailingIcon() }
        }
    }
}

/**
 * A menu's toggle row: plain, 36 dp, its icon and label on the pills' own edges and the compact
 * outlined switch at the right — never a pill, never a check box. With the look off it is upstream's
 * row with its [trailingIcon].
 */
@Composable
internal fun SokkiToggleMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    checked: Boolean,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    iconRole: IconRole = IconRole.VIEW,
) {
    if (!sokkiLook()) {
        DropdownMenuItem(text = text, onClick = onClick, leadingIcon = leadingIcon, trailingIcon = trailingIcon)
        return
    }
    Row(
        Modifier
            .fillMaxWidth()
            .sizeIn(minWidth = 112.dp, maxWidth = 280.dp, minHeight = 36.dp)
            .toggleable(
                value = checked,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onValueChange = { onClick() },
            )
            .padding(start = 22.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            CompositionLocalProvider(LocalContentColor provides role(iconRole.role)) {
                Box(Modifier.padding(end = 12.dp).widthIn(min = 20.dp), contentAlignment = Alignment.Center) { leadingIcon() }
            }
        }
        CompositionLocalProvider(LocalContentColor provides role(SokkiRole.MENU_LABEL)) {
            ProvideTextStyle(TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal)) {
                Box(Modifier.weight(1f).padding(end = 8.dp)) { text() }
            }
        }
        SokkiSwitch(checked, compact = true)
    }
}

/** The line between a menu's groups: 1 dp, an opaque darker accent, its ends on the pills' edges. */
@Composable
internal fun SokkiMenuDivider() {
    Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp).height(1.dp).background(role(SokkiRole.MENU_DIVIDER)))
}

/** The icon of an Arrange row, which upstream lists without one. */
internal fun arrangeIcon(how: com.xnotes.core.model.Arrange): ImageVector = when (how) {
    com.xnotes.core.model.Arrange.FRONT -> XnotesIcons.front
    com.xnotes.core.model.Arrange.FORWARD -> XnotesIcons.arrowUp
    com.xnotes.core.model.Arrange.BACKWARD -> XnotesIcons.arrowDown
    else -> XnotesIcons.layers
}

// ---- dialogs, tips, the floating button ---------------------------------------------------------

/** The frame of a dialog: the dialog-frame role at the UI page's border width, never under 1 dp. */
@Composable
internal fun sokkiDialogBorder(): BorderStroke {
    val w = LocalSokkiUi.current.borderWidthDp.dp.coerceAtLeast(1.dp)
    return BorderStroke(w, sokkiRole(SokkiRole.DIALOG_FRAME, com.xnotes.ui.theme.LocalPalette.current.border.toComposeColor()))
}

/** The frame round a long-press tip or a toast; nothing with the look off. */
@Composable
internal fun Modifier.sokkiTipFrame(shape: Shape): Modifier =
    if (sokkiLook()) border(PILL_REGULAR, role(SokkiRole.TOAST_FRAME), shape) else this

/** The create button's ground: the page shows through with the look on. */
@Composable
internal fun sokkiFabGround(): Color = sokkiRole(SokkiRole.BUTTON_GROUND, FloatingActionButtonDefaults.containerColor)

@Composable
internal fun sokkiFabInk(): Color =
    if (sokkiLook()) role(SokkiRole.BUTTON_TEXT) else androidx.compose.material3.contentColorFor(FloatingActionButtonDefaults.containerColor)

/** The create button's ring: the main action of the explorer, so 3 dp. */
@Composable
internal fun Modifier.sokkiFabRing(): Modifier =
    if (sokkiLook()) border(PILL_MAIN, role(SokkiRole.BUTTON_FRAME), CircleShape) else this

@Composable
internal fun sokkiFabElevation(): FloatingActionButtonElevation =
    if (sokkiLook()) FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp) else FloatingActionButtonDefaults.elevation()

// ---- upstream's Preferences: an icon for every caption ------------------------------------------

/** Upstream's Preferences captions by string resource: the icon each gets, coloured by its role. */
private val CAPTION_ICONS: Map<Int, ImageVector> by lazy {
    with(XnotesIcons) {
        mapOf(
            // 0.9.14: the category pages' group captions
            R.string.pref_backup to save, R.string.pref_code to textCode, R.string.pref_drawing to edit,
            R.string.pref_files to file, R.string.pref_fonts to fontFace, R.string.pref_keys to tune,
            R.string.pref_on_this_device to thisDevice, R.string.pref_page to page, R.string.pref_pages to pages,
            R.string.pref_pen to stylus, R.string.pref_shape to shape, R.string.pref_status to info,
            R.string.pref_taps to touch, R.string.pref_tools to sliders, R.string.pref_trash_pdfs to trash,
            R.string.title_zoom_limits to zoomIn,
            // the rows
            R.string.pref_theme to theme, R.string.material_style to palette, R.string.material_surface_colour to palette,
            R.string.material_system_colours to palette, R.string.pref_corners to shape, R.string.pref_glass to contrast,
            R.string.pref_note_toolbar to toolbarPrefs, R.string.pref_canvas_toolbar to toolbarPrefs,
            R.string.pref_toolbar_style to sliders, R.string.pref_toolbar_position to sidebar,
            R.string.pref_toolbar_size to zoomIn, R.string.pref_toolbar_colours to palette,
            R.string.pref_draw_finger to edit, R.string.pref_hover to stylus, R.string.pref_snap_shapes to shape,
            R.string.pref_stylus_double_tap to stylus, R.string.pref_zoom_lock_pan to lock,
            R.string.pref_two_finger_tap to undo, R.string.pref_three_finger_tap to redo,
            R.string.pref_four_finger_tap to tabs, R.string.pref_volume_keys_turn_pages to pages,
            R.string.pref_start_fullscreen to fullscreen, R.string.pref_keep_screen_on_title to eye,
            R.string.pref_scroll_momentum to autoscroll, R.string.pref_open_in_tabs to tabs,
            R.string.pref_orientation to rotateRight, R.string.pref_hide_page_borders to eyeOff,
            R.string.pref_page_size to pageSize, R.string.pref_page_colour to palette,
            R.string.pref_filename to file, R.string.pref_pdf_heading_bookmarks to bookmark,
            R.string.pref_default_code_language to textCode, R.string.pref_code_theme to palette,
            R.string.markdown_shortcuts to text, R.string.slash_commands to text, R.string.pref_import_font to fontFace,
            R.string.pref_home_opens_to to home, R.string.pref_tapping_file to file, R.string.pref_import_pdfs to importDoc,
            R.string.pref_keep_deleted to trash, R.string.pref_colour_names to palette, R.string.name_a_colour to palette,
            R.string.pref_show_folder_counts to folder, R.string.pref_show_extensions_title to file,
            R.string.pref_dates to clock, R.string.pref_switcher_layouts to gallery, R.string.pref_sidebar_sections to sidebar,
            R.string.pref_export_settings to exportDoc, R.string.pref_import_settings to importDoc,
            R.string.pref_reset_this_page to restore, R.string.pref_reset_everything_row to restore,
            R.string.pref_cache_memory to layers, R.string.pref_tab_memory to tabs, R.string.pref_front_buffering to autoscroll,
            R.string.sync_account to cloud, R.string.sync_download_label to download, R.string.sync_interval to clock,
            R.string.sync_wifi_only to wifi, R.string.pref_drive_folder to folder,
        )
    }
}

/**
 * The icon before a caption of upstream's Preferences, sized by the caption. The captions reach
 * their funnels as resolved text, so the table is resolved to the current language once per
 * configuration; a caption it does not know (one a later upstream release adds) gets the plain
 * settings glyph rather than none. Draws nothing with the look off.
 */
@Composable
internal fun SokkiCaptionIcon(text: String, fontSize: TextUnit) {
    if (!sokkiLook()) return
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    // A caption that carries a value ("Page margin  12 px") is known by what stands before the value.
    val byText = remember(configuration) {
        CAPTION_ICONS.entries.associate { (id, icon) ->
            runCatching { context.getString(id) }.getOrDefault("").substringBefore('%').trim().trim('"').trim() to icon
        }
    }
    val icon = byText[text] ?: byText.entries.firstOrNull { (head, _) -> head.isNotEmpty() && text.startsWith(head) }?.value ?: XnotesIcons.sliders
    Icon(icon, null, tint = role(iconRoleOf(icon).role), modifier = Modifier.padding(end = 6.dp).size(labelIconSize(fontSize)))
}

// ---- toasts -------------------------------------------------------------------------------------

/**
 * A toast in the family look: a framed panel in the toast roles. The platform shows a toast that
 * carries a view only while the app is in front, which is the only time the fork raises one.
 */
internal object SokkiToast {
    fun show(context: Context, text: CharSequence, long: Boolean = false) {
        val ui = SokkiLive.ui
        val duration = if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
        if (!ui.enabled) {
            Toast.makeText(context, text, duration).show()
            return
        }
        val dm = context.resources.displayMetrics
        fun px(dp: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, dm)
        val view = TextView(context).apply {
            this.text = text
            setTextColor(ui.role(SokkiRole.TOAST_TEXT).toComposeColor().toArgb())
            textSize = 14f
            setPadding(px(18f).toInt(), px(10f).toInt(), px(18f).toInt(), px(10f).toInt())
            background = GradientDrawable().apply {
                cornerRadius = px(22f)
                setColor(ui.role(SokkiRole.TOAST_GROUND).toComposeColor().toArgb())
                setStroke(px(1.25f).toInt().coerceAtLeast(1), ui.role(SokkiRole.TOAST_FRAME).toComposeColor().toArgb())
            }
        }
        @Suppress("DEPRECATION")
        Toast(context.applicationContext).apply {
            this.view = view
            this.duration = duration
        }.show()
    }
}

// ---- upstream's filled accent buttons -----------------------------------------------------------

/**
 * A button upstream fills with the accent — the Go buttons, the play disc, the table's round
 * handles — unfilled: the ground shows through and the accent is the ring. [off] is upstream's fill.
 */
@Composable
internal fun Modifier.sokkiFill(off: Color, main: Boolean = true): Modifier =
    if (sokkiLook()) {
        background(role(SokkiRole.BUTTON_GROUND)).border(if (main) PILL_MAIN else 2.dp, role(SokkiRole.BUTTON_FRAME), CircleShape)
    } else {
        background(off)
    }

/** The label or glyph on such a button: the button's own ink instead of upstream's ink-on-accent. */
@Composable
internal fun sokkiFillInk(off: Color): Color = sokkiRole(SokkiRole.BUTTON_TEXT, off)

// ---- upstream's surfaces, each with roles of its own --------------------------------------------

/** Set around a tool menu or settings panel: the menu about to open is that panel, not a plain menu. */
internal val LocalPanelOpening = compositionLocalOf { false }

/**
 * Draws [content] as one of upstream's surfaces: upstream's code keeps reading `LocalPalette`, and
 * finds there the palette built from that surface's own roles. With [chrome] null the app's own
 * palette is back, for what is shown inside a surface without belonging to it (the UI page).
 * Nothing changes with the look off.
 */
@Composable
internal fun SokkiChrome(chrome: Chrome?, opening: Boolean = false, content: @Composable () -> Unit) {
    val ui = LocalSokkiUi.current
    if (!ui.enabled) {
        content()
        return
    }
    val base = LocalBasePalette.current ?: LocalPalette.current
    val palette = remember(ui, base, chrome) { if (chrome == null) base else ui.paletteFor(chrome, base) }
    CompositionLocalProvider(LocalPalette provides palette, LocalPanelOpening provides opening, content = content)
}

/**
 * What a menu's rows are composed with: a menu opened from a toolbar or a list is a menu, not part
 * of that surface, so it reads the app's own palette again — unless it is the panel a surface has
 * just announced ([LocalPanelOpening]), which keeps the panel's.
 */
@Composable
internal fun sokkiMenuLocals(): Array<ProvidedValue<*>> {
    if (!sokkiLook()) return emptyArray()
    if (LocalPanelOpening.current) return arrayOf(LocalPanelOpening provides false)
    val base = LocalBasePalette.current ?: return emptyArray()
    return arrayOf(LocalPalette provides base)
}

/** The ground of a plain menu opened from inside a surface: the menu ground, not that surface's. */
@Composable
internal fun sokkiMenuGround(asked: Color): Color {
    if (!sokkiLook() || LocalPanelOpening.current) return asked
    val base = LocalBasePalette.current ?: return asked
    return if (asked == LocalPalette.current.menuBg.toComposeColor()) base.menuBg.toComposeColor() else asked
}

/**
 * A card of a tool menu or settings panel: an outlined group instead of a filled plate — the card
 * ground under a thin frame in the card-frame role. [off] is upstream's fill.
 */
@Composable
internal fun Modifier.sokkiCard(off: Color, shape: Shape): Modifier =
    if (sokkiLook()) background(role(SokkiRole.PANEL_CARD), shape).border(1.dp, role(SokkiRole.PANEL_CARD_FRAME), shape) else background(off)

/**
 * A button upstream draws as a filled plate on a panel — a tile, a round glyph button, a stepper —
 * unfilled: the button ground under a regular 1.25 dp frame of its own [shape]. [main] is the one
 * action its block is for. [off] is upstream's fill.
 */
@Composable
internal fun Modifier.sokkiPlate(off: Color, shape: Shape, main: Boolean = false, enabled: Boolean = true): Modifier =
    if (sokkiLook()) {
        val frame = role(SokkiRole.BUTTON_FRAME).let { if (enabled) it else it.copy(alpha = it.alpha * DISABLED_ALPHA) }
        background(role(SokkiRole.BUTTON_GROUND), shape).border(if (main) PILL_MAIN else PILL_REGULAR, frame, shape)
    } else {
        background(off)
    }

/** A row of a panel that opens a page: an outlined pill across the card, 1.25 dp, as a menu's action row is. */
@Composable
internal fun Modifier.sokkiNavRow(): Modifier =
    if (sokkiLook()) padding(horizontal = 8.dp, vertical = 3.dp).clip(CircleShape).border(PILL_REGULAR, role(SokkiRole.BUTTON_FRAME), CircleShape) else this

/** The line, ring or handle of an overlay drawn over a picture; [off] is upstream's white. */
@Composable
internal fun overlayMark(off: Color = Color.White): Color = sokkiRole(SokkiRole.OVERLAY_MARK, off)

/** What sets such a mark off from the picture under it, and shades what is cut away; [off] is upstream's black. */
@Composable
internal fun overlayHalo(off: Color = Color.Black): Color = sokkiRole(SokkiRole.OVERLAY_HALO, off)
