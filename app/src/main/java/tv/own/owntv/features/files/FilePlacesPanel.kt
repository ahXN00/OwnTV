package tv.own.owntv.features.files

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import org.koin.compose.koinInject
import tv.own.owntv.R
import tv.own.owntv.core.download.DownloadDestination
import tv.own.owntv.core.files.FilePlace
import tv.own.owntv.core.files.FilePlaceKind
import tv.own.owntv.core.files.FilePlacePicker
import tv.own.owntv.core.files.FilePlacePicker.Step
import tv.own.owntv.core.files.FilePlaces
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.ui.stage.StageButton
import tv.own.owntv.ui.stage.StagePopup
import tv.own.owntv.ui.stage.StagePopupCheck
import tv.own.owntv.ui.stage.StagePopupIcon
import tv.own.owntv.ui.stage.StagePopupLabel
import tv.own.owntv.ui.stage.StagePopupOption
import tv.own.owntv.ui.stage.StageTab
import tv.own.owntv.ui.stage.StageTool
import tv.own.owntv.ui.theme.StageColors
import tv.own.owntv.ui.theme.mpx
import tv.own.owntv.ui.theme.stageText

/** The name a tab and a kind of folder go by. */
@Composable
internal fun FilePlaceKind.label(): String = stringResource(
    when (this) {
        FilePlaceKind.DEVICE -> R.string.download_to_device
        FilePlaceKind.JELLYFIN -> R.string.setup_jellyfin
        FilePlaceKind.WEBDAV -> R.string.setup_webdav
    },
)

private fun FilePlaceKind.icon(): OwnTVIcon = when (this) {
    FilePlaceKind.DEVICE -> OwnTVIcon.FOLDER
    FilePlaceKind.JELLYFIN -> OwnTVIcon.PLAYLIST
    FilePlaceKind.WEBDAV -> OwnTVIcon.NETWORK
}

/**
 * Files' tabs — only when a second kind exists — and Manage folders at the row's right end. The row sits
 * under the title, clear of the shell's clock in the screen's top right. A tab lives in a different layout per kind, so [tabFocus] (held by
 * the screen, which outlives the switch) puts focus back on the chosen tab once the new layout is there.
 */
@Composable
internal fun FilesTabs(
    tabs: List<FilePlaceKind>,
    selected: FilePlaceKind,
    onSelect: (FilePlaceKind) -> Unit,
    onManage: () -> Unit,
    tabFocus: Map<FilePlaceKind, FocusRequester>,
) {
    Row(
        Modifier.fillMaxWidth().focusGroup(),
        horizontalArrangement = Arrangement.spacedBy(22.mpx),
        verticalAlignment = Alignment.Bottom,
    ) {
        if (tabs.size > 1) tabs.forEach { kind ->
            StageTab(kind.label(), "", kind == selected, { onSelect(kind) }, Modifier.focusRequester(tabFocus.getValue(kind)))
        }
        Spacer(Modifier.weight(1f))
        StageTool(stringResource(R.string.files_manage), onManage, icon = OwnTVIcon.SETTINGS, modifier = Modifier.padding(bottom = 4.mpx))
    }
}

/**
 * Files' Manage panel, drawn from core's [FilePlacePicker]: the added folders with Remove, then Add →
 * kind → server → folders, "Add this folder" as often as the user likes. Back always goes one step back.
 * A new Jellyfin server is added in Settings ([onAddJellyfin]); a new WebDAV server in the shell's own
 * server form, opened on its own with this panel closed — a popup over a popup keeps the first one's focus trap.
 */
@Composable
internal fun FilePlacesPanel(onAddJellyfin: () -> Unit, picker: FilePlacePicker = koinInject()) {
    val step by picker.step.collectAsStateWithLifecycle()
    val places by picker.places.collectAsStateWithLifecycle(FilePlaces())
    val current = step ?: return
    val first = remember(current::class) { FocusRequester() }
    LaunchedEffect(current) {
        // A step's popup replaces the last one, so its first row may not be placed yet on the first tries.
        for (attempt in 1..10) {
            kotlinx.coroutines.delay(60)
            if (runCatching { first.requestFocus() }.getOrDefault(false)) break
        }
    }
    when (current) {
        Step.Places -> StagePopup(onDismiss = picker::back, title = stringResource(R.string.files_manage), eyebrow = null, width = 900.mpx) {
            if (places.places.isEmpty()) {
                Text(stringResource(R.string.files_places_none), style = stageText(17, 500), color = StageColors.Muted,
                    modifier = Modifier.padding(bottom = 14.mpx))
            }
            FilePlaceKind.entries.forEach { kind ->
                val added = places.of(kind)
                if (added.isNotEmpty()) StagePopupLabel(kind.label().uppercase(), Modifier.padding(top = 8.mpx))
                added.forEach { place -> PlaceRow(place, picker) }
            }
            StagePopupOption(stringResource(R.string.files_add_folder), picker::add, modifier = Modifier.focusRequester(first),
                leading = { StagePopupIcon(OwnTVIcon.ADD) })
        }
        Step.Kinds -> StagePopup(onDismiss = picker::back, title = stringResource(R.string.files_add_folder), eyebrow = stringResource(R.string.files_manage)) {
            FilePlaceKind.entries.forEachIndexed { index, kind ->
                StagePopupOption(kind.label(), { picker.choose(kind) }, modifier = if (index == 0) Modifier.focusRequester(first) else Modifier,
                    leading = { StagePopupIcon(kind.icon()) })
            }
        }
        is Step.Servers -> ServersStep(current, picker, first, onAddJellyfin)
        is Step.Browse -> BrowseStep(current, picker, places, first)
    }
}

@Composable
private fun PlaceRow(place: FilePlace, picker: FilePlacePicker) {
    val servers by picker.webdavServers.collectAsStateWithLifecycle()
    val jellyfin by picker.jellyfinSources.collectAsStateWithLifecycle(emptyList())
    val where = when (place.kind) {
        FilePlaceKind.DEVICE -> place.location
        FilePlaceKind.JELLYFIN -> jellyfin.firstOrNull { it.url == place.server && it.username == place.user }?.name ?: place.server
        FilePlaceKind.WEBDAV -> (listOfNotNull(servers.firstOrNull { it.id == place.server }?.title) + place.segments).joinToString(" / ")
    }
    StagePopupOption(place.name, { picker.remove(place) }, subtitle = where, value = stringResource(R.string.settings_customize_remove),
        leading = { StagePopupIcon(place.kind.icon()) })
}

@Composable
private fun ServersStep(step: Step.Servers, picker: FilePlacePicker, first: FocusRequester, onAddJellyfin: () -> Unit) {
    val destination = koinInject<DownloadDestination>()
    StagePopup(onDismiss = picker::back, title = step.kind.label(), eyebrow = stringResource(R.string.files_add_folder)) {
        if (step.kind == FilePlaceKind.JELLYFIN) {
            val sources by picker.jellyfinSources.collectAsStateWithLifecycle(emptyList())
            sources.forEachIndexed { index, source ->
                StagePopupOption(source.name, { picker.chooseJellyfin(source) }, subtitle = source.url,
                    modifier = if (index == 0) Modifier.focusRequester(first) else Modifier,
                    leading = { StagePopupIcon(OwnTVIcon.PLAYLIST) })
            }
            StagePopupOption(stringResource(R.string.files_add_jellyfin), { picker.close(); onAddJellyfin() },
                modifier = if (sources.isEmpty()) Modifier.focusRequester(first) else Modifier,
                leading = { StagePopupIcon(OwnTVIcon.ADD) })
        } else {
            val servers by picker.webdavServers.collectAsStateWithLifecycle()
            servers.forEachIndexed { index, server ->
                StagePopupOption(server.title, { picker.chooseWebdav(server) }, subtitle = server.root.substringAfter("://"),
                    modifier = if (index == 0) Modifier.focusRequester(first) else Modifier,
                    leading = { StagePopupIcon(OwnTVIcon.NETWORK) })
            }
            StagePopupOption(stringResource(R.string.settings_sources_add_webdav), { picker.close(); destination.addServer() },
                modifier = if (servers.isEmpty()) Modifier.focusRequester(first) else Modifier,
                leading = { StagePopupIcon(OwnTVIcon.ADD) })
        }
    }
}

/**
 * A server's or this device's folders: where it is, "Add this folder", then the folders. OK ticks a
 * folder, the arrow at its right opens it; "Select all" and "Add N folders" add many in one go.
 */
@Composable
private fun BrowseStep(step: Step.Browse, picker: FilePlacePicker, places: FilePlaces, first: FocusRequester) {
    val busy by picker.busy.collectAsStateWithLifecycle()
    val error by picker.error.collectAsStateWithLifecycle()
    val selected by picker.selected.collectAsStateWithLifecycle()
    val place = picker.placeOf(step)
    val added = place != null && places.places.any { it.sameAs(place) }
    fun inFiles(folder: FilePlacePicker.Folder) = picker.placeFor(step, folder)?.let { p -> places.places.any { it.sameAs(p) } } == true
    val open = step.folders.filterNot(::inFiles)
    val allTicked = open.isNotEmpty() && open.all { it.id in selected }
    StagePopup(onDismiss = picker::back, title = step.serverName, eyebrow = stringResource(R.string.files_add_folder), width = 900.mpx, scroll = false) {
        Text(
            (listOf(step.serverName) + step.trail.map { it.name }).joinToString(" / "),
            style = stageText(16, 500), color = StageColors.Muted, maxLines = 1, overflow = TextOverflow.StartEllipsis,
            modifier = Modifier.padding(bottom = 18.mpx),
        )
        Row(Modifier.fillMaxWidth().padding(bottom = 10.mpx), horizontalArrangement = Arrangement.spacedBy(10.mpx)) {
            if (place != null) {
                StageButton(
                    stringResource(if (added) R.string.files_folder_added else R.string.files_add_this_folder),
                    onClick = { if (!added) picker.addThis() }, icon = if (added) OwnTVIcon.CHECK else OwnTVIcon.ADD,
                    height = 56.mpx, textSize = 19, tinted = !added && selected.isEmpty(),
                    modifier = Modifier.weight(1f).focusRequester(first),
                )
            }
            if (open.isNotEmpty()) {
                StageButton(
                    stringResource(if (allTicked) R.string.files_select_none else R.string.files_select_all),
                    onClick = { picker.toggleAll(places) }, icon = OwnTVIcon.CHECK, height = 56.mpx, textSize = 19,
                    modifier = Modifier.weight(1f).then(if (place == null) Modifier.focusRequester(first) else Modifier),
                )
            }
            if (selected.isNotEmpty()) {
                StageButton(
                    pluralStringResource(R.plurals.files_add_selected, selected.size, selected.size),
                    onClick = picker::addSelected, icon = OwnTVIcon.ADD, height = 56.mpx, textSize = 19, tinted = true,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        LazyColumn(Modifier.heightIn(max = 440.mpx).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.mpx)) {
            if (step.trail.isNotEmpty()) item {
                StagePopupOption(stringResource(R.string.setup_from_current_folder), picker::back,
                    modifier = if (place == null && open.isEmpty()) Modifier.focusRequester(first) else Modifier,
                    leading = { StagePopupIcon(OwnTVIcon.BACK) })
            }
            items(step.folders, key = { it.id }) { folder ->
                val already = inFiles(folder)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.mpx), verticalAlignment = Alignment.CenterVertically) {
                    StagePopupOption(folder.name, { if (!already) picker.toggle(folder) },
                        modifier = Modifier.weight(1f),
                        value = if (already) stringResource(R.string.files_folder_added) else null,
                        leading = { focused ->
                            StagePopupCheck(already || folder.id in selected, focused)
                            StagePopupIcon(OwnTVIcon.FOLDER)
                        })
                    StageButton(null, { if (!busy) picker.open(folder) }, icon = OwnTVIcon.CHEVRON, round = true, height = 56.mpx, textSize = 22)
                }
            }
        }
        error?.let {
            Text(stringResource(it), style = stageText(17, 600), color = StageColors.Danger, modifier = Modifier.padding(top = 14.mpx))
        }
        if (!busy && error == null && step.folders.isEmpty()) {
            Text(stringResource(R.string.files_no_subfolders), style = stageText(17, 500), color = StageColors.Muted,
                modifier = Modifier.padding(top = 10.mpx))
        }
    }
}
