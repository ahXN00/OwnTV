package tv.own.owntv.features.downloads

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import org.koin.compose.koinInject
import tv.own.owntv.R
import tv.own.owntv.core.download.DownloadDestination
import tv.own.owntv.core.download.DownloadDestination.Step
import tv.own.owntv.core.download.DownloadServerProfile
import tv.own.owntv.features.settings.StageFieldRow
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.ui.stage.StageButton
import tv.own.owntv.ui.stage.StageConfirm
import tv.own.owntv.ui.stage.StagePopup
import tv.own.owntv.ui.stage.StagePopupIcon
import tv.own.owntv.ui.stage.StagePopupLabel
import tv.own.owntv.ui.stage.StagePopupOption
import tv.own.owntv.ui.theme.StageColors
import tv.own.owntv.ui.theme.mpx
import tv.own.owntv.ui.theme.stageAccent
import tv.own.owntv.ui.theme.stageText

/**
 * The "Download to" panel, drawn from core's [DownloadDestination]: one popup whose content follows
 * the step — choose a destination, browse a server's folders, add or edit a server, or the offline
 * question. Back always goes one step back. Hosted once by the shell; Downloads opens the server
 * list through [DownloadDestination.manage].
 */
@Composable
internal fun DownloadDestinationDialogs(destination: DownloadDestination = koinInject()) {
    val step by destination.step.collectAsStateWithLifecycle()
    val fallback by destination.fallback.collectAsStateWithLifecycle()
    when (val current = step) {
        Step.Choose -> ChooseStep(destination)
        Step.Manage -> ManageStep(destination)
        is Step.Edit -> EditStep(destination, current)
        is Step.Browse -> BrowseStep(destination, current)
        null -> if (fallback.isNotEmpty()) OfflineQuestion(destination, fallback.joinToString("\n") { it.title })
    }
}

/** The server is offline: stop, save on this device, or choose another folder for these downloads. */
@Composable
private fun OfflineQuestion(destination: DownloadDestination, titles: String) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(60); runCatching { first.requestFocus() } }
    StagePopup(
        onDismiss = { destination.answerFallback(local = false) },
        title = stringResource(R.string.download_server_offline_prompt), body = titles, width = 980.mpx,
        buttons = {
            StageButton(stringResource(R.string.download_server_stop), onClick = { destination.answerFallback(local = false) },
                height = 56.mpx, textSize = 19)
            StageButton(stringResource(R.string.content_storage_choose_folder), onClick = destination::answerFallbackElsewhere,
                height = 56.mpx, textSize = 19)
            StageButton(stringResource(R.string.download_server_continue_locally), onClick = { destination.answerFallback(local = true) },
                height = 56.mpx, textSize = 19, tinted = true, modifier = Modifier.focusRequester(first))
        },
    )
}

@Composable
private fun ChooseStep(destination: DownloadDestination) {
    val all by destination.servers.collectAsStateWithLifecycle()
    val last by destination.selectedServer.collectAsStateWithLifecycle(initialValue = null)
    val busy by destination.busy.collectAsStateWithLifecycle()
    // Only servers that may be written to: a read-only one is for browsing and playing, and is
    // switched over in Download servers rather than offered here as a folder that would refuse.
    val servers = all.filterNot { it.readOnly }
    val onDevice = servers.none { it.id == last }
    val first = rememberFirstFocus(Step.Choose)
    StagePopup(onDismiss = destination::back, title = stringResource(R.string.settings_download_folder), eyebrow = null) {
        StagePopupOption(
            stringResource(R.string.download_to_device), { if (!busy) destination.chooseDevice() },
            subtitle = stringResource(R.string.download_to_device_summary),
            chosen = onDevice, value = if (onDevice) CHOSEN else null,
            modifier = if (onDevice) Modifier.focusRequester(first) else Modifier,
            leading = { StagePopupIcon(OwnTVIcon.DOWNLOADS, if (onDevice) stageAccent.accent else StageColors.Text) },
        )
        StagePopupLabel(stringResource(R.string.download_servers).uppercase(), Modifier.padding(top = 18.mpx))
        if (servers.isEmpty()) {
            Text(stringResource(R.string.download_server_none), style = stageText(17, 500), color = StageColors.Muted,
                modifier = Modifier.padding(bottom = 8.mpx))
        }
        servers.forEach { server ->
            val chosen = server.id == last
            ServerRow(server, chosen = chosen, modifier = if (chosen) Modifier.focusRequester(first) else Modifier,
                value = if (chosen) CHOSEN else null) { if (!busy) destination.chooseServer(server) }
        }
        StagePopupOption(stringResource(R.string.download_server_add), destination::addServer,
            leading = { StagePopupIcon(OwnTVIcon.ADD) })
        Text(stringResource(R.string.recording_staging), style = stageText(16, 500), color = StageColors.Muted,
            modifier = Modifier.padding(top = 14.mpx))
        Message(destination)
    }
}

@Composable
private fun ManageStep(destination: DownloadDestination) {
    val servers by destination.servers.collectAsStateWithLifecycle()
    val first = rememberFirstFocus(Step.Manage)
    StagePopup(onDismiss = destination::back, title = stringResource(R.string.download_servers), eyebrow = null) {
        if (servers.isEmpty()) {
            Text(stringResource(R.string.download_server_none), color = StageColors.Muted, modifier = Modifier.padding(bottom = 14.mpx))
        }
        val readOnly = stringResource(R.string.server_read_only)
        val writable = stringResource(R.string.settings_sources_webdav_use)
        servers.forEachIndexed { index, server ->
            ServerRow(server, chosen = false, modifier = if (index == 0) Modifier.focusRequester(first) else Modifier,
                value = if (server.readOnly) readOnly else writable) { destination.edit(server) }
        }
        StagePopupOption(stringResource(R.string.download_server_add), destination::addServer,
            modifier = if (servers.isEmpty()) Modifier.focusRequester(first) else Modifier,
            leading = { StagePopupIcon(OwnTVIcon.ADD) })
    }
}

/** The same fields, in the same order, as a server in Add source. */
@Composable
private fun EditStep(destination: DownloadDestination, step: Step.Edit) {
    val original = step.original
    // A server added from Downloads is there to receive downloads; one added elsewhere starts read-only.
    var readOnly by remember(original) { mutableStateOf(original?.readOnly ?: (step.from == null)) }
    var name by remember(original) { mutableStateOf(original?.name.orEmpty()) }
    var root by remember(original) { mutableStateOf(original?.root.orEmpty()) }
    var user by remember(original) { mutableStateOf(original?.username.orEmpty()) }
    var password by remember(original) { mutableStateOf("") }
    var confirmRemove by remember(original) { mutableStateOf(false) }
    val first = rememberFirstFocus(step)
    StagePopup(
        onDismiss = destination::back,
        title = original?.title ?: stringResource(R.string.download_server_add),
        eyebrow = stringResource(if (step.from == null) R.string.settings_sources_home else R.string.download_servers),
        buttons = {
            if (original != null) StageButton(stringResource(R.string.settings_customize_remove), onClick = { confirmRemove = true },
                icon = OwnTVIcon.TRASH, height = 56.mpx, textSize = 19)
            StageButton(stringResource(R.string.setup_test_connection), onClick = { destination.test(name, root, user, password, readOnly) },
                height = 56.mpx, textSize = 19)
            StageButton(stringResource(R.string.common_save), onClick = { destination.save(name, root, user, password, readOnly) },
                height = 56.mpx, textSize = 19, tinted = true)
        },
    ) {
        StageFieldRow(OwnTVIcon.PENCIL, stringResource(R.string.download_server_name), name, { name = it },
            modifier = Modifier.fillMaxWidth().focusRequester(first))
        StageFieldRow(OwnTVIcon.NETWORK, stringResource(R.string.setup_server_url), root, { root = it },
            modifier = Modifier.fillMaxWidth(), placeholder = "https://server/dav")
        Text(stringResource(R.string.server_protocol_examples), style = stageText(15, 500), color = StageColors.Muted,
            modifier = Modifier.padding(start = 63.mpx, bottom = 6.mpx))
        StageFieldRow(OwnTVIcon.PERSON, stringResource(R.string.setup_username), user, { user = it }, modifier = Modifier.fillMaxWidth())
        // A saved password is never read back into the form: empty keeps it, and the dots say one is there.
        StageFieldRow(OwnTVIcon.LOCK, stringResource(if (original != null) R.string.setup_password_keep else R.string.setup_password),
            password, { password = it }, modifier = Modifier.fillMaxWidth(), password = true,
            placeholder = if (original != null) SAVED_PASSWORD else "")
        StagePopupOption(stringResource(R.string.server_read_only), { readOnly = !readOnly },
            subtitle = stringResource(R.string.server_read_only_help),
            value = stringResource(if (readOnly) R.string.common_on else R.string.common_off),
            leading = { StagePopupIcon(OwnTVIcon.EYE_OFF) })
        if (destination.plainHttpCredentials(root, user)) {
            Row(Modifier.padding(top = 12.mpx), horizontalArrangement = Arrangement.spacedBy(10.mpx), verticalAlignment = Alignment.Top) {
                tv.own.owntv.ui.components.OwnTVIcon(OwnTVIcon.WARNING, StageColors.Warn, Modifier.size(20.mpx))
                Text(stringResource(R.string.download_server_plain_http), style = stageText(16, 500), color = StageColors.Warn)
            }
        }
        Message(destination)
    }
    if (confirmRemove && original != null) StageConfirm(
        title = original.title,
        body = stringResource(R.string.download_server_remove_confirm, original.title),
        confirm = stringResource(R.string.settings_customize_remove),
        onConfirm = { confirmRemove = false; destination.remove(original) },
        onCancel = { confirmRemove = false },
        focusCancel = true,
    )
}

/** A server's folders, laid out like the device folder picker: path, "Use this folder", the folders, New folder. */
@Composable
private fun BrowseStep(destination: DownloadDestination, step: Step.Browse) {
    var naming by remember(step) { mutableStateOf(false) }
    val busy by destination.busy.collectAsStateWithLifecycle()
    val first = rememberFirstFocus(step)
    StagePopup(onDismiss = destination::back, title = step.server.title, eyebrow = stringResource(R.string.settings_download_folder),
        width = 900.mpx, scroll = false) {
        Text(
            (listOf(stringResource(R.string.download_server_top_folder)) + step.path).joinToString(" / "),
            style = stageText(16, 500), color = StageColors.Muted, maxLines = 1, overflow = TextOverflow.StartEllipsis,
            modifier = Modifier.padding(bottom = 18.mpx),
        )
        StageButton(stringResource(R.string.setup_use_folder), onClick = { if (!busy) destination.useFolder() }, icon = OwnTVIcon.CHECK,
            height = 56.mpx, textSize = 19, tinted = true, modifier = Modifier.fillMaxWidth().padding(bottom = 10.mpx).focusRequester(first))
        LazyColumn(Modifier.heightIn(max = 440.mpx).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.mpx)) {
            if (step.path.isNotEmpty()) item {
                StagePopupOption(stringResource(R.string.setup_from_current_folder), destination::back,
                    leading = { StagePopupIcon(OwnTVIcon.BACK) })
            }
            items(step.folders) { folder ->
                StagePopupOption(folder, { if (!busy) destination.open(folder) }, leading = { StagePopupIcon(OwnTVIcon.FOLDER) })
            }
        }
        Message(destination)
        Row(Modifier.fillMaxWidth().padding(top = 22.mpx), horizontalArrangement = Arrangement.spacedBy(14.mpx, Alignment.End)) {
            StageButton(stringResource(R.string.setup_new_folder), onClick = { naming = true }, icon = OwnTVIcon.ADD, height = 56.mpx, textSize = 19)
            StageButton(stringResource(R.string.common_back), onClick = destination::back, height = 56.mpx, textSize = 19)
        }
    }
    if (naming) NewFolder(onCreate = { naming = false; destination.createFolder(it) }, onDismiss = { naming = false })
}

/** Beside the browser, never inside it: a popup nested in another keeps the first one's focus trap. */
@Composable
private fun NewFolder(onCreate: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    val focus = rememberFirstFocus(Unit)
    StagePopup(onDismiss = onDismiss, title = stringResource(R.string.setup_new_folder), eyebrow = null, width = 756.mpx, buttons = {
        StageButton(stringResource(R.string.common_cancel), onClick = onDismiss, height = 56.mpx, textSize = 19)
        StageButton(stringResource(R.string.common_create), onClick = { if (name.isNotBlank()) onCreate(name) }, height = 56.mpx, textSize = 19, tinted = true)
    }) {
        StageFieldRow(OwnTVIcon.PENCIL, stringResource(R.string.setup_folder_name), name, { name = it },
            modifier = Modifier.fillMaxWidth().focusRequester(focus), placeholder = stringResource(R.string.setup_folder_example))
    }
}

@Composable
private fun ServerRow(server: DownloadServerProfile, chosen: Boolean, modifier: Modifier = Modifier, value: String? = null, click: () -> Unit) {
    val host = server.root.substringAfter("://")
    val kind = stringResource(if (server.smb) R.string.setup_smb else R.string.setup_webdav)
    StagePopupOption(
        server.title, click, modifier = modifier, chosen = chosen, value = value,
        subtitle = listOfNotNull(kind, host.takeIf { it != server.title }, server.username.takeIf { it.isNotBlank() }).joinToString(" · "),
        leading = { StagePopupIcon(OwnTVIcon.NETWORK, if (chosen) stageAccent.accent else StageColors.Text) },
    )
}

/** Stands for a saved password the form does not show. */
private const val SAVED_PASSWORD = "••••••••"

/** The mark beside the destination in use. */
private const val CHOSEN = "✓"

/** The panel's last answer: an error in the danger colour, a success in accent. */
@Composable
private fun Message(destination: DownloadDestination) {
    val message by destination.message.collectAsStateWithLifecycle()
    message?.let {
        Text(stringResource(it.text), style = stageText(17, 600), color = if (it.error) StageColors.Danger else stageAccent.accent,
            modifier = Modifier.padding(top = 14.mpx))
    }
}

/** Focus for a step's first row, requested a beat after it is drawn so the popup window is attached. */
@Composable
private fun rememberFirstFocus(key: Any): FocusRequester {
    val focus = remember(key) { FocusRequester() }
    LaunchedEffect(key) {
        kotlinx.coroutines.delay(120)
        runCatching { focus.requestFocus() }
    }
    return focus
}
