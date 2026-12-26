package tv.own.owntv.features.files

import android.graphics.Bitmap
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import tv.own.owntv.core.files.FileListing
import tv.own.owntv.core.files.FilePlaceKind
import tv.own.owntv.core.files.FilePlacePicker
import tv.own.owntv.core.files.FilePlaces
import tv.own.owntv.core.files.FileSort
import tv.own.owntv.core.files.FileViewMode
import tv.own.owntv.core.files.LocalFile
import tv.own.owntv.core.files.LocalFileKind
import tv.own.owntv.core.files.LocalFiles
import tv.own.owntv.core.files.LocalFileProgressStore
import tv.own.owntv.player.OwnTVPlayer
import tv.own.owntv.core.files.labelRes
import tv.own.owntv.core.player.ExternalPlayerLauncher
import tv.own.owntv.core.settings.SettingsRepository
import tv.own.owntv.core.storage.StorageAccess
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.ui.stage.StageButton
import tv.own.owntv.ui.stage.StageConfirm
import tv.own.owntv.ui.stage.StagePopup
import tv.own.owntv.ui.stage.StagePopupButton
import tv.own.owntv.ui.stage.StagePopupDivider
import tv.own.owntv.ui.stage.StagePopupIcon
import tv.own.owntv.ui.stage.StagePopupOption
import tv.own.owntv.ui.stage.StagePopupRadio
import tv.own.owntv.ui.stage.StageSegmented
import tv.own.owntv.ui.stage.StageSearchField
import tv.own.owntv.ui.theme.StageColors
import tv.own.owntv.ui.theme.mpx
import tv.own.owntv.ui.theme.mpxSp
import tv.own.owntv.ui.theme.stageText
import tv.own.owntv.R

private data class FolderContents(val listing: FileListing, val entries: List<LocalFile>)
private data class SavedFolder(val path: String?)

/** A finished folder load: the folder it is for (null = the starting points) and its listing. */
private data class DeviceLoaded(val folder: File?, val result: Result<FolderContents>?)

/**
 * Item counts of folders already counted, for the whole app session. Keyed by the folder entry itself, whose
 * modified time changes when something is added to or removed from it, so a changed folder is counted again.
 */
/** The chosen tab. Files is dropped while a file plays, so it lives as long as the app, not the screen. */
private val filesTab = mutableStateOf(FilePlaceKind.DEVICE.name)

private val folderCounts = android.util.LruCache<LocalFile, Int>(512)

@Composable
internal fun FilesScreen(
    contentStart: Dp,
    active: Boolean,
    restoreFocus: Boolean,
    lastPlayedPath: String?,
    onRestored: () -> Unit,
    onChildFocused: () -> Unit,
    onEntryHook: ((() -> Boolean)?) -> Unit,
    player: OwnTVPlayer,
    onPlay: (FileListing, List<LocalFile>, LocalFile, Long, Long?) -> Unit,
    onMusicPlay: suspend (Long, List<tv.own.owntv.core.jellyfin.JellyfinMusicItem>, tv.own.owntv.core.jellyfin.JellyfinMusicItem, Long) -> Unit,
    onPlayJellyfin: (tv.own.owntv.core.database.entity.SourceEntity, List<LocalFile>, LocalFile, Long) -> Unit,
    onPlayWebdav: (tv.own.owntv.core.download.DownloadServerProfile, FileListing, List<LocalFile>, LocalFile, Long, Long?) -> Unit,
    onAddPlaylist: () -> Unit,
    settings: SettingsRepository = koinInject(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val musicProfile by settings.activeProfileId.collectAsStateWithLifecycle(-1L)
    val sources = koinInject<tv.own.owntv.core.database.dao.SourceDao>()
    val musicSources by remember(musicProfile) { sources.observeForProfile(musicProfile) }.collectAsStateWithLifecycle(emptyList())
    val jellyfinSources = musicSources.filter { it.type == tv.own.owntv.core.model.SourceType.JELLYFIN && !it.password.isNullOrBlank() }
    var musicOpen by rememberSaveable { mutableStateOf(false) }
    // Held above the early return, so it survives while the music browser is shown in place of the files.
    val musicFocus = remember { FocusRequester() }
    var musicClosed by remember { mutableStateOf(false) }
    if (musicOpen && jellyfinSources.isNotEmpty()) {
        JellyfinMusicScreen(
            jellyfinSources, active, player,
            onClose = { musicOpen = false; musicClosed = true },
            onPlay = onMusicPlay,
            onEntryHook = onEntryHook,
            modifier = Modifier.padding(start = contentStart).onFocusChanged { if (it.hasFocus) onChildFocused() }.focusGroup(),
        )
        return
    }
    LaunchedEffect(musicClosed) {
        if (!musicClosed) return@LaunchedEffect
        withFrameNanos { }
        runCatching { musicFocus.requestFocus() }
        musicClosed = false
    }
    // Tabs: This device always; Jellyfin with a signed-in Jellyfin playlist; WebDAV with a saved server.
    val places by settings.activeFilePlaces.collectAsStateWithLifecycle(FilePlaces())
    val webdavServers by koinInject<tv.own.owntv.core.download.DownloadServerProfileStore>().profiles.collectAsStateWithLifecycle()
    val picker = koinInject<FilePlacePicker>()
    FilePlacesPanel(onAddJellyfin = onAddPlaylist, picker = picker)
    val tabs = listOfNotNull(FilePlaceKind.DEVICE, FilePlaceKind.JELLYFIN.takeIf { jellyfinSources.isNotEmpty() },
        FilePlaceKind.WEBDAV.takeIf { webdavServers.isNotEmpty() })
    var tabName by filesTab
    val tab = FilePlaceKind.valueOf(tabName).takeIf { it in tabs } ?: FilePlaceKind.DEVICE
    val tabFocus = remember { FilePlaceKind.entries.associateWith { FocusRequester() } }
    var tabChosen by remember { mutableStateOf(false) }
    // The chosen tab's button belongs to the new layout; without this, focus falls back to the side menu.
    LaunchedEffect(tab, tabChosen) {
        if (!tabChosen) return@LaunchedEffect
        for (attempt in 1..10) {
            withFrameNanos { }
            if (runCatching { tabFocus.getValue(tab).requestFocus() }.getOrDefault(false)) break
        }
        tabChosen = false
    }
    val header: @Composable () -> Unit = { FilesTabs(tabs, tab, { tabName = it.name; tabChosen = true }, picker::open, tabFocus) }
    if (tab != FilePlaceKind.DEVICE) {
        RemoteFilesPane(
            kind = tab,
            roots = remoteRoots(tab, places, jellyfinSources, webdavServers),
            header = header,
            active = active,
            restoreFocus = restoreFocus,
            onRestored = onRestored,
            onEntryHook = onEntryHook,
            onOpenMusic = if (tab == FilePlaceKind.JELLYFIN) { { musicOpen = true } } else null,
            musicFocus = musicFocus,
            onPlayJellyfin = onPlayJellyfin,
            onPlayWebdav = onPlayWebdav,
            modifier = Modifier.padding(start = contentStart + 20.mpx, end = 44.mpx, top = 52.mpx)
                .onFocusChanged { if (it.hasFocus) onChildFocused() }.focusGroup(),
        )
        return
    }
    val folderFlow = remember(settings) { settings.filesFolder.map(::SavedFolder) }
    val savedFolder by folderFlow.collectAsStateWithLifecycle(null)
    val sort by settings.filesSort.collectAsStateWithLifecycle(FileSort.NAME to false)
    val view by settings.filesViewMode.collectAsStateWithLifecycle(FileViewMode.LIST)
    val onlineCovers by settings.onlineCovers.collectAsStateWithLifecycle(false)
    var refresh by remember { mutableIntStateOf(0) }
    val profile by settings.activeProfileId.collectAsStateWithLifecycle(null)
    val progressStore = koinInject<LocalFileProgressStore>()
    val progressFlow = remember(profile) { profile?.let(progressStore::observe) ?: flowOf(emptyMap()) }
    val progress by progressFlow.collectAsStateWithLifecycle(emptyMap())
    val playingPath by player.activeLocalFile.collectAsStateWithLifecycle()
    LaunchedEffect(progressStore) { progressStore.prune() }
    val storage by produceState<Pair<Boolean, List<StorageAccess.StorageRoot>>?>(null, refresh) {
        value = withContext(Dispatchers.IO) {
            val access = StorageAccess.hasStorageAccess(context)
            access to StorageAccess.storageRoots(context).filter { access || it.kind == StorageAccess.RootKind.APP }
        }
    }
    LifecycleResumeEffect(Unit) { refresh++; onPauseOrDispose { } }
    // This device's storage, then the folders the profile added (paths; readable only with storage access).
    val roots = storage?.second.orEmpty().map { DeviceRoot(it.file, it.label()) } +
        places.of(FilePlaceKind.DEVICE).filter { storage?.first == true && it.location.startsWith('/') }
            .map { DeviceRoot(File(it.location), it.name) }
    val candidate = savedFolder?.path?.let { File(it).normalize() }
    fun rootOf(file: File?) = roots.filter { storageRoot ->
        generateSequence(file) { it.parentFile }.any { it == storageRoot.file.normalize() }
    }.maxByOrNull { it.file.path.length }
    val root = rootOf(candidate)
    val folder = candidate.takeIf { root != null }
    val (contents, contentsFresh) = rememberLoaded(listOf(folder, sort, refresh)) {
        DeviceLoaded(folder, folder?.let { directory ->
            try {
                val listing = LocalFiles.list(directory)
                Result.success(FolderContents(listing, withContext(Dispatchers.IO) { listing.visible(sort.first, sort.second) }))
            } catch (e: IOException) {
                Result.failure(e)
            } catch (e: SecurityException) {
                Result.failure(e)
            }
        })
    }
    // What is on screen: the last folder that finished loading, so the title, path and list change together.
    val shown = if (contentsFresh || contents == null) folder else contents.folder
    val shownRoot = rootOf(shown)
    val listing = contents?.result?.getOrNull()
    val folderCover = remember(listing?.listing) { listing?.listing?.audioCover() }
    var query by rememberSaveable(folder?.path) { mutableStateOf("") }
    val entries = if (shown == null) roots.map {
        LocalFile(it.file.path, it.label, LocalFileKind.FOLDER)
    }.distinctBy { it.location } else listing?.entries.orEmpty().filter { it.name.contains(query.trim(), ignoreCase = true) }
    val http = koinInject<okhttp3.OkHttpClient>()
    val media = remember { FilesMediaPreview(http) }
    var focusedPath by rememberSaveable { mutableStateOf<String?>(null) }
    var showSort by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf<LocalFile?>(null) }
    var info by remember { mutableStateOf<LocalFile?>(null) }
    var resume by remember { mutableStateOf<Pair<LocalFile, Long>?>(null) }
    var pendingDelete by remember { mutableStateOf<LocalFile?>(null) }
    var deleteError by remember { mutableStateOf(false) }
    val headerFocus = remember { FocusRequester() }
    val fileFocus = remember { FocusRequester() }
    val previewOpenFocus = remember { FocusRequester() }
    val park = remember { FocusPark() }
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    var pendingFolderFocus by remember { mutableStateOf<Pair<String?, String?>?>(null) }
    // A folder being opened is focused only once its own list is on screen.
    val folderFocus = pendingFolderFocus?.takeIf { it.first == shown?.path }
    val wantedPath = when {
        folderFocus != null -> folderFocus.second
        restoreFocus -> lastPlayedPath ?: focusedPath
        else -> focusedPath
    }
    val focusedIndex = entries.indexOfFirst { it.location == wantedPath }
        .takeIf { it >= 0 } ?: if (entries.isEmpty()) -1 else 0
    val selected = entries.getOrNull(focusedIndex)
    var selectedArtwork by remember(selected, folderCover, onlineCovers) { mutableStateOf<Bitmap?>(null) }
    val (listState, gridState) = rememberFolderScroll("device:${shown?.path}", (focusedIndex - 2).coerceAtLeast(0))

    fun openFolder(path: String?, focusEntry: String? = null) {
        park.park()
        pendingFolderFocus = path to focusEntry
        scope.launch { settings.setFilesFolder(path) }
    }

    fun goUp() {
        openFolder(folder?.parentFile?.path?.takeIf { folder != root?.file }, focusEntry = folder?.path)
    }

    suspend fun scrollToFile(index: Int) {
        if (view == FileViewMode.GRID) gridState.scrollToItem(index) else listState.scrollToItem(index)
    }

    BackHandler(enabled = active && folder != null && !showSort && menu == null && info == null && resume == null && pendingDelete == null) {
        if (query.isNotBlank()) query = "" else goUp()
    }
    val entryFocus = if (focusedIndex >= 0 && storage?.first == true) fileFocus else headerFocus
    val currentEntryFocus by rememberUpdatedState(entryFocus)
    DisposableEffect(onEntryHook, headerFocus) {
        onEntryHook {
            runCatching { currentEntryFocus.requestFocus() }.getOrDefault(false) ||
                runCatching { headerFocus.requestFocus() }.getOrDefault(false)
        }
        onDispose { onEntryHook(null) }
    }
    LaunchedEffect(view) {
        if (focusedIndex >= 0) scrollToFile(focusedIndex)
    }
    LaunchedEffect(active, restoreFocus, folderFocus, contents, contentsFresh, folder, savedFolder, storage, view) {
        if (!active || (!restoreFocus && folderFocus == null) || !contentsFresh) return@LaunchedEffect
        if (savedFolder == null || storage == null) return@LaunchedEffect
        withFrameNanos { }
        revealFile(focusedIndex, view == FileViewMode.GRID, listState, gridState)
        val target = if (focusedIndex >= 0) fileFocus else headerFocus
        if (!runCatching { target.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
        park.release()
        if (folderFocus != null) pendingFolderFocus = null
        if (restoreFocus) onRestored()
    }
    fun start(file: LocalFile, position: Long) {
        listing?.let { onPlay(it.listing, it.entries, file, position, profile) }
    }
    fun play(file: LocalFile) {
        val position = progressStore.resumePosition(progress, file)
        if (position == null) start(file, 0) else resume = file to position
    }
    fun open(file: LocalFile) {
        if (file.kind == LocalFileKind.FOLDER) openFolder(file.location) else play(file)
    }

    Column(
        Modifier.fillMaxSize().padding(start = contentStart + 20.mpx, end = 44.mpx, top = 52.mpx)
            .onFocusChanged { if (it.hasFocus) onChildFocused() }.focusGroup(),
        verticalArrangement = Arrangement.spacedBy(14.mpx),
    ) {
        val title = when {
            shown == null -> stringResource(R.string.files_title)
            shownRoot != null && shown == shownRoot.file.normalize() -> shownRoot.label
            else -> shown.name
        }
        Text(title, modifier = Modifier.widthIn(max = 920.mpx),
            color = StageColors.Text, style = stageText(46, 800, (-1).mpxSp),
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        header()
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.mpx),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (shown == null && storage?.first == false) {
                StageButton(stringResource(R.string.setup_grant_storage_access),
                    { StorageAccess.openStoragePermissionSettings(context) }, Modifier.focusRequester(headerFocus))
            }
            // The storage volume, then every folder below it down to the one shown.
            val pathSegments = if (shown == null || shownRoot == null) emptyList() else {
                val top = shownRoot.file.normalize()
                listOf(shownRoot.label) + generateSequence(shown) { it.parentFile }.takeWhile { it != top }.map { it.name }.toList().asReversed()
            }
            FolderPath(pathSegments, park, Modifier.weight(1f).height(50.mpx))
            if (shown != null) {
                // Inside a folder the remote's Back goes up; an empty folder's focus waits here.
                StageSearchField(query, { query = it }, stringResource(R.string.common_search),
                    fieldModifier = Modifier.widthIn(max = 260.mpx).focusRequester(headerFocus))
                StageButton(stringResource(R.string.content_epg_sort_button, stringResource(sort.first.labelRes)),
                    { showSort = true }, height = 50.mpx, textSize = 19,
                    trailingIcon = if (sort.second) OwnTVIcon.CHEVRON_DOWN else OwnTVIcon.CHEVRON_UP)
            }
            StageSegmented(
                options = listOf(stringResource(R.string.settings_view_list), stringResource(R.string.settings_view_grid)),
                selected = view.ordinal,
                onSelect = { option ->
                    val nextView = FileViewMode.entries[option]
                    if (nextView != view) scope.launch { settings.setFilesViewMode(nextView) }
                },
                // Also while storage access is still being checked, so entering the screen always has somewhere to land.
                modifier = if (shown == null && storage?.first != false) Modifier.focusRequester(headerFocus) else Modifier,
                icons = listOf(OwnTVIcon.LIST, OwnTVIcon.GRID),
            )
        }
        if (contents?.result?.isFailure == true) {
            Text(stringResource(R.string.files_folder_unavailable), color = StageColors.Muted, style = stageText(21, 500))
            StageButton(stringResource(R.string.common_retry), { refresh++ })
        } else if (listing != null && entries.isEmpty()) {
            Text(if (query.isBlank()) stringResource(R.string.files_empty) else stringResource(R.string.search_nothing_found, query), color = StageColors.Muted, style = stageText(21, 500))
        } else if (entries.isNotEmpty()) {
            val grid = view == FileViewMode.GRID
            val card: @Composable (Int, LocalFile) -> Unit = { index, file ->
                val folderCount by produceState(folderCounts.get(file), file) {
                    if (value == null && shown != null && file.kind == LocalFileKind.FOLDER) {
                        kotlinx.coroutines.delay(150)
                        value = try {
                            LocalFiles.list(File(file.location)).itemCount().also { folderCounts.put(file, it) }
                        } catch (_: IOException) { null } catch (_: SecurityException) { null }
                    }
                }
                val badge = if (progressStore.resumePosition(progress, file) != null) stringResource(R.string.common_resume)
                    else folderCount?.let { java.text.NumberFormat.getIntegerInstance().format(it) }
                FilesCard(
                    file, media, grid, selected = index == focusedIndex, badge = badge,
                    folderCover = folderCover, onlineCovers = onlineCovers,
                    onSelectedArtwork = { selectedArtwork = it },
                    onClick = { open(file) },
                    onLongClick = if (file.kind == LocalFileKind.FOLDER) null else { { menu = file } },
                    modifier = (if (index == focusedIndex) Modifier.focusRequester(fileFocus) else Modifier)
                        .focusProperties {
                            val gridEdge = index % 3 == 2 || index == entries.lastIndex
                            if (!grid || gridEdge) {
                                if (isLtr) right = previewOpenFocus else left = previewOpenFocus
                            }
                        }
                        .onFocusChanged {
                            if (it.isFocused) {
                                focusedPath = file.location
                                if (folderFocus != null) pendingFolderFocus = null
                            }
                        },
                )
            }
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.mpx)) {
                val cards = Modifier.weight(2.35f)
                    .focusProperties { onEnter = { runCatching { fileFocus.requestFocus() } } }
                    .focusGroup()
                val padding = PaddingValues(start = 4.mpx, end = 5.mpx, top = 7.mpx, bottom = 34.mpx)
                if (grid) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        state = gridState,
                        modifier = cards,
                        contentPadding = padding,
                        horizontalArrangement = Arrangement.spacedBy(14.mpx),
                        verticalArrangement = Arrangement.spacedBy(14.mpx),
                    ) {
                        itemsIndexed(entries, key = { _, it -> it.location }) { index, file -> card(index, file) }
                    }
                } else {
                    LazyColumn(
                        modifier = cards, state = listState, contentPadding = padding,
                        verticalArrangement = Arrangement.spacedBy(9.mpx),
                    ) {
                        itemsIndexed(entries, key = { _, it -> it.location }) { index, file -> card(index, file) }
                    }
                }
                if (selected != null) {
                    FilesDetails(
                        selected, media, sidecarSubtitles = listing?.listing?.subtitlesFor(selected).orEmpty().isNotEmpty(),
                        audioArtwork = selectedArtwork,
                        onOpen = { open(selected) },
                        onActions = { menu = selected },
                        openFocus = previewOpenFocus,
                        fileFocus = fileFocus,
                        modifier = Modifier.weight(1f).padding(top = 7.mpx),
                    )
                }
            }
        }
    }
    if (showSort) StagePopup(
        onDismiss = { showSort = false },
        title = stringResource(R.string.content_epg_sort_button, stringResource(sort.first.labelRes)),
        width = 620.mpx,
    ) {
        FileSort.entries.forEach { option ->
            StagePopupOption(
                title = stringResource(option.labelRes),
                onClick = {
                    scope.launch { settings.setFilesSort(option, sort.second) }
                    showSort = false
                },
                leading = { focused -> StagePopupRadio(sort.first == option, focused) },
            )
        }
        StagePopupDivider()
        val directions = listOf(R.string.files_sort_ascending, R.string.files_sort_descending)
        directions.forEachIndexed { index, label ->
            val descending = index == 1
            StagePopupOption(
                title = stringResource(label),
                onClick = {
                    scope.launch { settings.setFilesSort(sort.first, descending) }
                    showSort = false
                },
                leading = { focused -> StagePopupRadio(sort.second == descending, focused) },
            )
        }
    }
    menu?.let { file ->
        StagePopup(onDismiss = { menu = null }, title = file.name, width = 720.mpx) {
            StagePopupOption(
                title = stringResource(R.string.content_play),
                onClick = { menu = null; play(file) },
                leading = { StagePopupIcon(OwnTVIcon.PLAY) },
            )
            StagePopupOption(
                title = stringResource(R.string.content_epg_external_player),
                onClick = { menu = null; ExternalPlayerLauncher(context).launchLocal(file) },
                leading = { StagePopupIcon(OwnTVIcon.SHARE) },
            )
            StagePopupOption(
                title = stringResource(R.string.player_tool_info),
                onClick = { menu = null; info = file },
                leading = { StagePopupIcon(OwnTVIcon.INFO) },
            )
            if (file.location != playingPath) StagePopupOption(
                title = stringResource(R.string.common_delete),
                onClick = { menu = null; pendingDelete = file },
                leading = { StagePopupIcon(OwnTVIcon.TRASH) },
            )
        }
    }
    resume?.let { (file, position) ->
        StagePopup(
            onDismiss = { resume = null },
            title = stringResource(R.string.common_resume_prompt),
            width = 720.mpx,
            buttons = {
                StagePopupButton(stringResource(R.string.common_resume), { resume = null; start(file, position) })
                StagePopupButton(stringResource(R.string.common_start_over), { resume = null; start(file, 0) })
            },
        ) { Text(file.name, color = StageColors.Text, style = stageText(20, 500)) }
    }
    pendingDelete?.let { file ->
        StageConfirm(
            title = stringResource(R.string.content_downloads_delete_title, file.name),
            body = stringResource(R.string.files_delete_message),
            confirm = stringResource(R.string.common_delete),
            onConfirm = {
                pendingDelete = null
                scope.launch {
                    val deleted = player.deleteLocalFile(file) { LocalFiles.delete(context.contentResolver, file) }
                    if (deleted) {
                        profile?.let { progressStore.deleted(it, file) }
                        refresh++
                    } else deleteError = true
                }
            },
            onCancel = { pendingDelete = null },
            focusCancel = true,
        )
    }
    if (deleteError) StagePopup(
        onDismiss = { deleteError = false },
        title = stringResource(R.string.files_delete_failed),
        width = 720.mpx,
        buttons = { StagePopupButton(stringResource(R.string.common_ok), { deleteError = false }) },
    ) { }
    info?.let { file ->
        StagePopup(
            onDismiss = { info = null },
            title = file.name,
            width = 720.mpx,
            buttons = { StagePopupButton(stringResource(R.string.common_done), { info = null }) },
        ) {
            Text(file.location, color = StageColors.Text, style = stageText(20, 500))
            file.sizeBytes?.let { Text(Formatter.formatFileSize(context, it), color = StageColors.Muted, style = stageText(20, 500)) }
        }
    }
}

/** A starting point of the This device tab: a storage volume or a folder the profile added. */
private data class DeviceRoot(val file: File, val label: String)

@Composable
private fun StorageAccess.StorageRoot.label(): String = when (kind) {
    StorageAccess.RootKind.INTERNAL -> stringResource(R.string.content_storage_internal)
    StorageAccess.RootKind.REMOVABLE -> volumeName ?: stringResource(R.string.content_storage_removable)
    StorageAccess.RootKind.APP -> stringResource(R.string.content_storage_app)
}
