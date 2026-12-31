package com.quickin.app.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quickin.app.CalendarSyncAction
import com.quickin.app.CalendarSyncFeed
import com.quickin.app.CalendarSyncUiState
import com.quickin.app.R
import com.quickin.app.ui.theme.Burgundy
import com.quickin.app.ui.theme.GoldDeep
import com.quickin.app.ui.theme.Ink
import com.quickin.app.ui.theme.Muted
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private val Danger = Color(0xFFB3261E)

/**
 * Calendar sync (iCal) for one listing: the link other sites import from us, and the calendars we
 * import from them. The Android port of the web's `calendar-sync.tsx`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarSyncSheet(
    state: CalendarSyncUiState,
    onAction: (CalendarSyncAction) -> Unit,
    onDismiss: () -> Unit
) {
    var url by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var copied by remember { mutableStateOf(false) }
    var confirmingReset by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<CalendarSyncFeed?>(null) }
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(state.addedSeq) { url = ""; name = "" }
    LaunchedEffect(copied) { if (copied) { delay(2500); copied = false } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(stringResource(R.string.calendar_sync_title), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Burgundy)
            Hint(R.string.calendar_sync_intro)
            state.error?.let {
                Text(stringResource(messageFor(it)), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Danger)
            }

            val settings = state.settings
            if (settings == null) {
                if (state.isBusy) {
                    CircularProgressIndicator(color = Burgundy, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                } else {
                    Link(R.string.calendar_sync_sync_now, enabled = true) { onAction(CalendarSyncAction.Load) }
                }
                return@Column
            }

            Heading(R.string.calendar_sync_export_title)
            Hint(R.string.calendar_sync_export_hint)
            SelectionContainer { Text(settings.exportUrl, fontSize = 13.sp, color = Ink) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Primary(if (copied) R.string.calendar_sync_copied else R.string.calendar_sync_copy, enabled = true) {
                    clipboard.setText(AnnotatedString(settings.exportUrl))
                    copied = true
                }
                Link(R.string.calendar_sync_reset, enabled = !state.isBusy) { confirmingReset = true }
            }

            Heading(R.string.calendar_sync_import_title)
            if (settings.feeds.isEmpty()) Hint(R.string.calendar_sync_empty)
            settings.feeds.forEach { feed ->
                FeedRow(feed, enabled = !state.isBusy, onRemove = { removing = feed })
                HorizontalDivider()
            }
            if (settings.feeds.isNotEmpty()) {
                Link(
                    if (state.isBusy) R.string.calendar_sync_working else R.string.calendar_sync_sync_now,
                    enabled = !state.isBusy
                ) { onAction(CalendarSyncAction.Sync) }
            }

            Hint(R.string.calendar_sync_import_hint)
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text(stringResource(R.string.calendar_sync_url_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(40) },
                label = { Text(stringResource(R.string.calendar_sync_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Primary(
                if (state.isBusy) R.string.calendar_sync_working else R.string.calendar_sync_add,
                enabled = !state.isBusy && url.isNotBlank()
            ) { onAction(CalendarSyncAction.Add(url, name)) }
            Hint(R.string.calendar_sync_delay)
        }
    }

    if (confirmingReset) {
        Confirm(
            text = stringResource(R.string.calendar_sync_reset_confirm),
            yes = R.string.calendar_sync_reset,
            onYes = { onAction(CalendarSyncAction.Reset) },
            onClose = { confirmingReset = false }
        )
    }
    removing?.let { feed ->
        Confirm(
            text = stringResource(R.string.calendar_sync_remove_confirm, feed.name),
            yes = R.string.calendar_sync_remove,
            onYes = { onAction(CalendarSyncAction.Remove(feed.id)) },
            onClose = { removing = null }
        )
    }
}

@Composable
private fun FeedRow(feed: CalendarSyncFeed, enabled: Boolean, onRemove: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(feed.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            Text(feed.site, fontSize = 12.5.sp, color = Muted)
            Text(stringResource(R.string.calendar_sync_blocks, feed.blocks), fontSize = 12.5.sp, color = Muted)
            feed.lastSyncedAt?.let { syncedLabel(it, locale) }?.let {
                Text(stringResource(R.string.calendar_sync_last_synced, it), fontSize = 12.5.sp, color = Muted)
            }
            feed.lastError?.let { Text(stringResource(messageFor(it)), fontSize = 12.5.sp, color = GoldDeep) }
        }
        Link(R.string.calendar_sync_remove, enabled, onRemove)
    }
}

@Composable
private fun Heading(@StringRes text: Int) =
    Text(
        stringResource(text), fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = Ink,
        modifier = Modifier.padding(top = 10.dp)
    )

@Composable
private fun Hint(@StringRes text: Int) =
    Text(stringResource(text), fontSize = 13.sp, lineHeight = 19.sp, color = Muted)

@Composable
private fun Primary(@StringRes label: Int, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Burgundy, contentColor = Color.White)
    ) { Text(stringResource(label), fontWeight = FontWeight.Bold) }
}

@Composable
private fun Link(@StringRes label: Int, enabled: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = enabled) {
        Text(stringResource(label), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = if (enabled) Burgundy else Muted)
    }
}

@Composable
private fun Confirm(text: String, @StringRes yes: Int, onYes: () -> Unit, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        text = { Text(text) },
        confirmButton = { Link(yes, enabled = true) { onClose(); onYes() } },
        dismissButton = { Link(R.string.calendar_sync_cancel, enabled = true, onClick = onClose) }
    )
}

/** A code this version doesn't know reads as the general failure. */
@StringRes
private fun messageFor(code: String): Int = when (code) {
    "signIn" -> R.string.calendar_error_sign_in
    "bad_url" -> R.string.calendar_sync_error_bad_url
    "unreachable" -> R.string.calendar_sync_error_unreachable
    "timeout" -> R.string.calendar_sync_error_timeout
    "too_large" -> R.string.calendar_sync_error_too_large
    "not_calendar" -> R.string.calendar_sync_error_not_calendar
    "partial" -> R.string.calendar_sync_error_partial
    "recurring" -> R.string.calendar_sync_error_recurring
    "duplicate" -> R.string.calendar_sync_error_duplicate
    "too_many" -> R.string.calendar_sync_error_too_many
    else -> R.string.calendar_sync_error_failed
}

/** The server's UTC timestamp in the phone's own timezone, or null when unreadable. */
private fun syncedLabel(iso: String, locale: Locale): String? {
    val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
    val date = runCatching { parser.parse(iso.take(19)) }.getOrNull() ?: return null
    return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale).format(date)
}
