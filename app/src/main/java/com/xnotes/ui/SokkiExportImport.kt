package com.xnotes.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import com.xnotes.R
import com.xnotes.settings.SokkiBackup
import com.xnotes.ui.icons.XnotesIcons
import com.xnotes.ui.theme.LocalPalette
import com.xnotes.ui.theme.toComposeColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The Export / Import panel, in the Kōjiki sheet format: the whole thing inside one bordered
 * rounded box, a centred title over a dim intro, the backup folder as its own tappable box, thin
 * accent hairlines around a flat checklist, and the ArcaneChat button bar at the foot — Cancel
 * alone on the left, Import and Export grouped right, all of them fully round pills.
 *
 * [onFinished] is the close-the-whole-chain signal: after a SUCCESSFUL export or import, dismissing
 * the result dialog closes this panel and the UI page under it. A failure leaves everything open,
 * because the thing that failed is what you were about to fix.
 */
@Composable
fun SokkiExportImportPanel(editor: Editor, onDismiss: () -> Unit, onFinished: () -> Unit) {
    val palette = LocalPalette.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val accent = palette.accent.toComposeColor()
    val warn = role(com.xnotes.settings.SokkiRole.PAGE_WARNING)

    var dirLabel by remember { mutableStateOf(SokkiBackup.backupDirLabel(ctx)) }
    var latest by remember { mutableStateOf<Pair<String, Long>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<PanelResult?>(null) }
    val selected = remember {
        SokkiBackup.Cat.entries.filter { it.defaultSelected }.map { it.id }.toMutableStateList()
    }

    // The directory is queried for its newest backup as the panel opens — the same question 白い熊
    // would otherwise open a file manager to answer.
    LaunchedEffect(dirLabel) {
        latest = withContext(Dispatchers.IO) { runCatching { SokkiBackup.latestBackup(ctx) }.getOrNull() }
    }

    val pickDir = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                ctx.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            SokkiBackup.setBackupDirUri(ctx, uri)
            dirLabel = SokkiBackup.backupDirLabel(ctx)
        }
    }
    val pickImport = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val r = withContext(Dispatchers.IO) {
                runCatching {
                    val current = editor.settingsJson()
                    ctx.contentResolver.openInputStream(uri).use { input ->
                        requireNotNull(input) { ctx.getString(R.string.skui_err_read) }
                        SokkiBackup.import(ctx, current, input)
                    }
                }
            }
            busy = false
            result = r.fold(
                onSuccess = { imported ->
                    editor.applyImportedSettings(imported.merged)
                    PanelResult(
                        ok = true,
                        title = ctx.getString(R.string.skui_import_done),
                        body = ctx.getString(R.string.skui_import_done_body, imported.categories.size) + "\n" +
                            imported.categories.joinToString("\n") { "· ${ctx.getString(it.labelRes)}" },
                        isImport = true,
                    )
                },
                onFailure = { PanelResult(false, ctx.getString(R.string.skui_import_failed), it.message ?: ctx.getString(R.string.skui_unknown_error), isImport = true) },
            )
        }
    }

    fun runExport() {
        val cats = SokkiBackup.Cat.entries.filter { it.id in selected }
        if (cats.isEmpty()) {
            result = PanelResult(false, ctx.getString(R.string.skui_export_nothing), ctx.getString(R.string.skui_export_nothing_body))
            return
        }
        val treeUri = SokkiBackup.backupDirUri(ctx)
        if (treeUri == null) {
            result = PanelResult(false, ctx.getString(R.string.skui_export_failed), ctx.getString(R.string.skui_export_no_dir))
            return
        }
        busy = true
        scope.launch {
            val r = withContext(Dispatchers.IO) {
                runCatching {
                    val json = editor.settingsJson()
                    val name = SokkiBackup.timestampedName()
                    val dir = DocumentFile.fromTreeUri(ctx, treeUri) ?: error(ctx.getString(R.string.skui_err_dir_unavailable))
                    dir.findFile("$name.part")?.delete()
                    // Written as .part and renamed only once closed: a killed export must never
                    // leave something a later restore would mistake for a real backup.
                    val part = dir.createFile("application/zip", "$name.part") ?: error(ctx.getString(R.string.skui_err_create))
                    try {
                        val count = ctx.contentResolver.openOutputStream(part.uri).use { out ->
                            requireNotNull(out) { ctx.getString(R.string.skui_err_write) }
                            SokkiBackup.export(ctx, json, cats, out)
                        }
                        if (!part.renameTo(name)) error(ctx.getString(R.string.skui_err_finish, name))
                        val bytes = dir.findFile(name)?.length() ?: 0L
                        Triple(name, bytes, count)
                    } catch (e: Exception) {
                        runCatching { part.delete() }
                        throw e
                    }
                }
            }
            busy = false
            result = r.fold(
                onSuccess = { (name, bytes, count) ->
                    latest = name to bytes
                    PanelResult(
                        ok = true,
                        title = ctx.getString(R.string.skui_export_done),
                        body = ctx.getString(R.string.skui_export_done_body, name, SokkiBackup.humanSize(bytes), count),
                    )
                },
                onFailure = { PanelResult(false, ctx.getString(R.string.skui_export_failed), it.message ?: ctx.getString(R.string.skui_unknown_error)) },
            )
        }
    }

    Box(
        Modifier
            .fillMaxWidth()
            .padding(12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.bg.toComposeColor())
            .border(2.dp, accent, RoundedCornerShape(16.dp))
            .padding(14.dp),
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            Text(
                stringResource(R.string.skui_sec_export),
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = palette.text.toComposeColor(),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.skui_exim_intro),
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontSize = 11.sp,
                color = palette.textDim.toComposeColor(),
            )

            Spacer(Modifier.height(12.dp))
            // The folder box: warn-red until a directory is set, house yellow once it is.
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.5.dp, if (dirLabel == null) warn else accent, RoundedCornerShape(10.dp))
                    .clickable { pickDir.launch(null) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Column {
                    Text(
                        stringResource(R.string.skui_backup_dir),
                        fontSize = 10.sp,
                        color = if (dirLabel == null) warn else palette.textDim.toComposeColor(),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        dirLabel ?: stringResource(R.string.skui_backup_dir_unset),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = if (dirLabel == null) warn else palette.text.toComposeColor(),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                latest?.let { (n, b) -> stringResource(R.string.skui_last_backup, n, SokkiBackup.humanSize(b)) }
                    ?: stringResource(if (dirLabel == null) R.string.skui_no_dir_yet else R.string.skui_no_backup_yet),
                fontSize = 10.sp,
                color = if (dirLabel == null) warn else palette.textDim.toComposeColor(),
            )

            Spacer(Modifier.height(12.dp))
            AccentHairline()
            CheckRow(
                stringResource(R.string.skui_select_all),
                bold = true,
                checked = selected.size == SokkiBackup.Cat.entries.size,
            ) { on ->
                selected.clear()
                if (on) selected.addAll(SokkiBackup.Cat.entries.map { it.id })
            }
            SokkiBackup.Cat.entries.forEach { cat ->
                CheckRow(stringResource(cat.labelRes), bold = false, checked = cat.id in selected) { on ->
                    if (on) selected.add(cat.id) else selected.remove(cat.id)
                }
            }
            AccentHairline()

            Spacer(Modifier.height(14.dp))
            // ArcaneChat button bar: Cancel alone left, the two actions grouped right.
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SokkiPill(stringResource(R.string.cancel), enabled = !busy, onClick = onDismiss)
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SokkiPill(stringResource(R.string.skui_import), enabled = !busy, opens = true, icon = XnotesIcons.importDoc) {
                        pickImport.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                    }
                    // Export is what the panel is for: the main pill.
                    SokkiPill(stringResource(R.string.skui_export), main = true, enabled = !busy && dirLabel != null, icon = XnotesIcons.exportDoc) { runExport() }
                }
            }
            if (busy) {
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.skui_working), fontSize = 11.sp, color = palette.textDim.toComposeColor())
            }
        }
    }

    result?.let { r ->
        ResultDialog(r) {
            result = null
            // Only success collapses the chain; a failure leaves the panel up to be fixed.
            if (r.ok) { onDismiss(); onFinished() }
        }
    }
}

private class PanelResult(
    val ok: Boolean,
    val title: String,
    val body: String,
    val isImport: Boolean = false,
)

/** Black fill, yellow border, yellow text — and it never reports success it did not have. */
@Composable
private fun ResultDialog(r: PanelResult, onClose: () -> Unit) {
    val palette = LocalPalette.current
    val accent = palette.accent.toComposeColor()
    AlertDialog(
        onDismissRequest = onClose,
        title = {
            Text(
                r.title,
                fontWeight = FontWeight.Bold,
                color = if (r.ok) accent else role(com.xnotes.settings.SokkiRole.PAGE_WARNING),
            )
        },
        text = { Text(r.body, fontSize = 13.sp, color = palette.text.toComposeColor()) },
        confirmButton = {
            // An import may want a restart for cached fonts; either choice closes the chain.
            TextButton(onClick = onClose) {
                Text(stringResource(if (r.ok && r.isImport) R.string.skui_later else R.string.skui_ok))
            }
        },
    )
}

@Composable
private fun AccentHairline() {
    HorizontalDivider(
        thickness = 1.dp,
        color = LocalPalette.current.accent.toComposeColor().copy(alpha = 0.4f),
    )
}

@Composable
private fun CheckRow(label: String, bold: Boolean, checked: Boolean, onChange: (Boolean) -> Unit) {
    val palette = LocalPalette.current
    val accent = palette.accent.toComposeColor()
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(16.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(if (checked) accent.copy(alpha = 0.22f) else androidx.compose.ui.graphics.Color.Transparent)
                .border(1.dp, accent, RoundedCornerShape(3.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) Icon(XnotesIcons.check, null, tint = accent, modifier = Modifier.size(11.dp))
        }
        Spacer(Modifier.size(10.dp))
        Text(
            label,
            fontSize = 13.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = palette.text.toComposeColor(),
        )
    }
}
