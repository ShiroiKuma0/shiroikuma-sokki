package com.xnotes.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.xnotes.R
import com.xnotes.platform.AppLanguage
import com.xnotes.settings.SokkiRole
import java.util.Locale

/**
 * One language of the picker: the tag that is stored and applied, the name in its own language,
 * and — for a language declared without a country — the country, the flag and the shown tag of its
 * main country, so that a row never shows a flag without its country.
 */
private class LanguageEntry(
    val tag: String,
    val name: String,
    val country: String?,
    val shownTag: String?,
    @DrawableRes val flag: Int,
)

private val JAPANESE = LanguageEntry("ja", "日本語", "日本", "ja-JP", R.drawable.sk_flag_jp)
private val ENGLISH = LanguageEntry("en", "English", "United States", "en-US", R.drawable.sk_flag_us)

/**
 * The app-language picker, in the family's settled form: the title with the globe; 日本語 and
 * English as two full-width pills that never scroll; under them one framed box that scrolls by
 * itself and holds "System default" and whatever else is listed; a Cancel pill below. The pill or
 * row of the current language is the thick one. Choosing applies at once and closes the dialog.
 *
 * The build declares English and Japanese only, so the box holds "System default" alone — plus a
 * language chosen earlier that is no longer listed, which stays in force and is shown as current.
 */
@Composable
internal fun SokkiLanguageDialog(current: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val system = LanguageEntry("", stringResource(R.string.skui_language_system), null, null, R.drawable.sk_flag_globe)
    val boxed = buildList {
        add(system)
        if (current.isNotEmpty() && current !in AppLanguage.TAGS) {
            val locale = Locale.forLanguageTag(current)
            add(LanguageEntry(current, locale.getDisplayName(locale), null, current, R.drawable.sk_flag_globe))
        }
    }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .clip(shape)
                .background(role(SokkiRole.DIALOG_GROUND))
                .border(sokkiDialogBorder(), shape)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(SokkiIcons.globe, null, tint = role(SokkiRole.SECTION_WORDS), modifier = Modifier.size(labelIconSize(18.sp)))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.skui_sec_language), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = role(SokkiRole.DIALOG_TITLE))
            }
            // The pinned pair: outside the scrolling box, so always in reach.
            LanguageLine(JAPANESE, current == JAPANESE.tag, pill = true) { onPick(JAPANESE.tag) }
            LanguageLine(ENGLISH, current == ENGLISH.tag, pill = true) { onPick(ENGLISH.tag) }
            val box = RoundedCornerShape(14.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .clip(box)
                    .border(1.dp, role(SokkiRole.DIALOG_FRAME), box)
                    .verticalScroll(rememberScrollState())
                    .padding(6.dp),
            ) {
                boxed.forEachIndexed { i, entry ->
                    val isCurrent = entry.tag == current
                    val previousCurrent = i > 0 && boxed[i - 1].tag == current
                    // A hairline between rows, but none touching the current row's pill.
                    if (i > 0 && !isCurrent && !previousCurrent) {
                        Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(1.dp).background(role(SokkiRole.MENU_DIVIDER)))
                    }
                    LanguageLine(entry, isCurrent, pill = isCurrent) { onPick(entry.tag) }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                SokkiPill(stringResource(R.string.cancel), onClick = onDismiss)
            }
        }
    }
}

/**
 * One language: the selection mark, the flag, the name in its own language with the country
 * beneath it in dim gold, and the tag at the right in a column of its own. As a [pill] it is
 * framed — thick and bold when it is the [current] one, thin otherwise; inside the box a row that
 * is not current is plain.
 */
@Composable
private fun LanguageLine(entry: LanguageEntry, current: Boolean, pill: Boolean, onClick: () -> Unit) {
    val mark = role(if (current) SokkiRole.SWITCH_ON else SokkiRole.SWITCH_OFF)
    val note = role(SokkiRole.DIALOG_TEXT)
    val frame = if (pill) Modifier.border(if (current) PILL_MAIN else PILL_REGULAR, role(SokkiRole.BUTTON_FRAME), CircleShape) else Modifier
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .then(frame)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(18.dp).border(2.dp, mark, CircleShape), contentAlignment = Alignment.Center) {
            if (current) Box(Modifier.size(8.dp).background(mark, CircleShape))
        }
        Spacer(Modifier.width(10.dp))
        Image(painterResource(entry.flag), null, Modifier.size(width = 30.dp, height = 28.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(entry.name, fontSize = 15.sp, fontWeight = if (current) FontWeight.Bold else FontWeight.Normal, color = role(SokkiRole.BUTTON_TEXT))
            if (entry.country != null) Text(entry.country, fontSize = 12.sp, color = note)
        }
        if (entry.shownTag != null) {
            Spacer(Modifier.width(10.dp))
            Text(entry.shownTag, fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = note)
        }
    }
}
