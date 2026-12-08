package com.xnotes.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Process
import android.os.SystemClock
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.xnotes.R
import com.xnotes.settings.SokkiRole
import com.xnotes.ui.icons.XnotesIcons
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The fold-state key of the block, stored with the sections' in `SokkiUi.sectionsOpen`. */
internal const val ABOUT_KEY = "about"

private const val SOURCE_URL = "https://github.com/ShiroiKuma0/shiroikuma-sokki"
private const val UPSTREAM_NAME = "xnotes"
private const val UPSTREAM_MAKER = "Shardul Vikram Singh"
private const val LICENCE = "MIT"
private const val AUTHOR = "白い熊"

private val HEADING = 20.sp
private val LABEL = 13.sp
private val VALUE = 14.sp

/**
 * "About this app" (fork): what is running, under the chip index of the UI page and above its first
 * section. It folds like a section and is folded until opened, but it is not one — no chip, no
 * place in the order. Its heading carries the app's own launcher icon, in its own colours.
 *
 * Package, versions and installation times are read from the installed package, the running time
 * from the process start; only the author, the upstream, the licence and the address are the fork's.
 */
@Composable
internal fun SokkiAboutBlock(open: Boolean, onToggle: () -> Unit) {
    val context = LocalContext.current
    val heading = role(SokkiRole.PAGE_HEADING)
    val iconSize = labelIconSize(HEADING)
    val iconPx = with(LocalDensity.current) { iconSize.roundToPx() }
    val icon = remember(iconPx) {
        runCatching { context.packageManager.getApplicationIcon(context.applicationInfo).toBitmap(iconPx, iconPx).asImageBitmap() }.getOrNull()
    }
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(role(SokkiRole.PAGE_DIVIDER)))
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Image(icon, null, Modifier.size(iconSize)) else Spacer(Modifier.size(iconSize))
            Spacer(Modifier.width(iconSize / 2))
            Column(Modifier.width(IntrinsicSize.Max)) {
                Text(stringResource(R.string.app_name), fontSize = HEADING, fontWeight = FontWeight.Bold, color = heading, maxLines = 1, softWrap = false)
                Spacer(Modifier.height(3.dp))
                Box(Modifier.fillMaxWidth().height(2.dp).background(heading))
            }
            Spacer(Modifier.weight(1f))
            Text(if (open) "⌄" else "›", fontSize = HEADING, fontWeight = FontWeight.Bold, color = heading)
        }
        if (open) AboutBody()
    }
}

@Composable
private fun AboutBody() {
    val context = LocalContext.current
    val info = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull() }
    val stamp = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT) }
    val versionName = info?.versionName.orEmpty()
    val started = remember { System.currentTimeMillis() - (SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()) }
    val ran = (System.currentTimeMillis() - started).coerceAtLeast(0L) / 60_000L
    val debuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    val rows = listOfNotNull(
        stringResource(R.string.skui_about_package) to context.packageName,
        stringResource(R.string.skui_about_version) to versionName,
        info?.let { stringResource(R.string.skui_about_version_code) to androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(it).toString() },
        // Upstream's version is the part of ours before the build tail.
        versionName.substringBefore('+').takeIf { it.isNotEmpty() }?.let { stringResource(R.string.skui_about_upstream_version) to "$UPSTREAM_NAME $it" },
        stringResource(R.string.skui_about_build) to if (debuggable) "debug" else "release",
        info?.let { stringResource(R.string.skui_about_first_installed) to stamp.format(Date(it.firstInstallTime)) },
        info?.let { stringResource(R.string.skui_about_this_installed) to stamp.format(Date(it.lastUpdateTime)) },
        stringResource(R.string.skui_about_running_since) to
            stamp.format(Date(started)) + " (" + stringResource(R.string.skui_about_ran, ran / 1440, ran / 60 % 24, ran % 60) + ")",
        stringResource(R.string.skui_about_author) to AUTHOR,
        stringResource(R.string.skui_about_based_on) to stringResource(R.string.skui_about_based_on_value, UPSTREAM_NAME, UPSTREAM_MAKER),
        stringResource(R.string.skui_about_licence) to LICENCE,
    )
    // The label column is as wide as its widest label.
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(fontSize = LABEL)
    val labelWidth = with(LocalDensity.current) { rows.maxOf { measurer.measure(it.first, labelStyle, maxLines = 1).size.width }.toDp() }
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
        SelectionContainer {
            Column {
                for ((label, value) in rows) {
                    Row(Modifier.padding(vertical = 2.dp)) {
                        Text(label, Modifier.width(labelWidth + 12.dp), fontSize = LABEL, color = role(SokkiRole.PAGE_NOTE), maxLines = 1, softWrap = false)
                        Text(value, fontSize = VALUE, color = role(SokkiRole.PAGE_HEADING))
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        val noBrowser = stringResource(R.string.skui_about_no_browser)
        SokkiPill(stringResource(R.string.skui_about_source), opens = true, icon = XnotesIcons.link, iconRole = IconRole.VIEW, fontSize = 15.sp) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SOURCE_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: ActivityNotFoundException) {
                SokkiToast.show(context, noBrowser)
            }
        }
        Text(SOURCE_URL, Modifier.padding(start = 16.dp, top = 2.dp), fontSize = LABEL, color = role(SokkiRole.PAGE_NOTE))
    }
}
