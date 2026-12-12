package tv.own.owntv.features.files

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import tv.own.owntv.R
import tv.own.owntv.core.database.entity.SourceEntity
import tv.own.owntv.core.jellyfin.JellyfinClient
import tv.own.owntv.core.jellyfin.JellyfinMusicFolder
import tv.own.owntv.core.jellyfin.JellyfinMusicItem
import tv.own.owntv.core.jellyfin.JellyfinProgress
import tv.own.owntv.core.settings.SettingsRepository
import tv.own.owntv.player.OwnTVPlayer
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.ui.stage.StageButton
import tv.own.owntv.ui.stage.StageGroupItem
import tv.own.owntv.ui.stage.StageNotice
import tv.own.owntv.ui.stage.StagePopup
import tv.own.owntv.ui.stage.StagePopupButton
import tv.own.owntv.ui.stage.StagePoster
import tv.own.owntv.ui.stage.StageRow
import tv.own.owntv.ui.stage.StageSearchField
import tv.own.owntv.ui.stage.StageTab
import tv.own.owntv.ui.stage.StageTag
import tv.own.owntv.ui.stage.drawBoxShadow
import tv.own.owntv.ui.theme.StageColors
import tv.own.owntv.ui.theme.mpx
import tv.own.owntv.ui.theme.mpxSp
import tv.own.owntv.ui.theme.stageAccent
import tv.own.owntv.ui.theme.stageShadow
import tv.own.owntv.ui.theme.stageText

private enum class MusicTab(val label: Int) {
    ARTISTS(R.string.jellyfin_music_artists),
    RECENT(R.string.jellyfin_music_recent),
    PLAYED(R.string.jellyfin_music_recently_played),
}

/**
 * One step of the browser: a library view, a search, an artist or an album. Kept while deeper steps are
 * open, so Back shows it again at once, on the item that was focused, without asking the server again.
 */
private class MusicLevel(val folder: JellyfinMusicFolder, val opener: JellyfinMusicItem? = null) {
    var entries by mutableStateOf(emptyList<JellyfinMusicItem>())
    var page by mutableIntStateOf(0)
    var loadedPage by mutableIntStateOf(-1)
    var more by mutableStateOf(false)
    var failed by mutableStateOf(false)
    var focusId: String? = null
    val loaded: Boolean get() = loadedPage >= 0
}

private const val ARTIST = "MusicArtist"
private const val ALBUM = "MusicAlbum"

@Composable
internal fun JellyfinMusicScreen(
    sources: List<SourceEntity>,
    active: Boolean,
    player: OwnTVPlayer,
    onClose: () -> Unit,
    onPlay: suspend (Long, List<JellyfinMusicItem>, JellyfinMusicItem, Long) -> Unit,
    onEntryHook: ((() -> Boolean)?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var source by remember(sources.map { it.id }) { mutableStateOf(sources.singleOrNull()) }
    var lastSource by remember { mutableStateOf<Long?>(null) }
    val server = source
    if (server != null) {
        key(server.id) {
            MusicLibrary(server, active, player, { if (sources.size > 1) source = null else onClose() }, onPlay, onEntryHook, modifier)
        }
        return
    }
    val pick = remember { FocusRequester() }
    val pickFocus by rememberUpdatedState(pick)
    DisposableEffect(onEntryHook) {
        onEntryHook { runCatching { pickFocus.requestFocus() }.getOrDefault(false) }
        onDispose { onEntryHook(null) }
    }
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        withFrameNanos { }
        runCatching { pick.requestFocus() }
    }
    BackHandler(enabled = active) { onClose() }
    Column(modifier.fillMaxSize().padding(start = 20.mpx, end = 44.mpx, top = 52.mpx), verticalArrangement = Arrangement.spacedBy(14.mpx)) {
        MusicTitle(stringResource(R.string.jellyfin_music), null)
        Column(Modifier.width(760.mpx).padding(top = 10.mpx), verticalArrangement = Arrangement.spacedBy(6.mpx)) {
            val focused = sources.indexOfFirst { it.id == lastSource }.coerceAtLeast(0)
            sources.forEachIndexed { index, option ->
                StageGroupItem(
                    option.name, OwnTVIcon.DNS, { lastSource = option.id; source = option },
                    modifier = if (index == focused) Modifier.focusRequester(pick) else Modifier,
                    value = option.url.toUri().host,
                )
            }
        }
    }
}

@Composable
private fun MusicLibrary(
    server: SourceEntity,
    active: Boolean,
    player: OwnTVPlayer,
    onBack: () -> Unit,
    onPlay: suspend (Long, List<JellyfinMusicItem>, JellyfinMusicItem, Long) -> Unit,
    onEntryHook: ((() -> Boolean)?) -> Unit,
    modifier: Modifier,
    client: JellyfinClient = koinInject(),
    settings: SettingsRepository = koinInject(),
    progress: JellyfinProgress = koinInject(),
) {
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(MusicTab.ARTISTS) }
    val stack = remember { mutableStateListOf(MusicLevel(JellyfinMusicFolder.Artists)) }
    var query by remember { mutableStateOf("") }
    val trimmed = query.trim()
    val search = remember(trimmed) { trimmed.takeIf { it.isNotEmpty() }?.let { MusicLevel(JellyfinMusicFolder.Search(it)) } }
    // A search shows in place of the library view; an artist or album opened from it sits on top.
    val level = if (stack.size == 1 && search != null) search else stack.last()
    var focusWanted by remember { mutableStateOf(true) }
    var retry by remember { mutableIntStateOf(0) }
    var resume by remember { mutableStateOf<Triple<String, Long, suspend (Long) -> Unit>?>(null) }
    var playFailed by remember { mutableStateOf(false) }
    val nowPlaying by player.currentMeta.collectAsStateWithLifecycle()
    val playingId = nowPlaying.jellyfinTrack?.id

    val itemFocus = remember { FocusRequester() }
    val playFocus = remember { FocusRequester() }
    val tabFocus = remember { FocusRequester() }
    val backFocus = remember { FocusRequester() }
    val retryFocus = remember { FocusRequester() }
    val focusIndex = level.entries.indexOfFirst { it.id == level.focusId }.takeIf { it >= 0 } ?: 0
    val album = level.folder is JellyfinMusicFolder.Album
    val target = when {
        level.entries.isEmpty() && level.failed -> retryFocus
        level.entries.isEmpty() -> if (stack.size == 1) tabFocus else backFocus
        album && level.focusId == null -> playFocus
        else -> itemFocus
    }

    fun push(next: MusicLevel) {
        stack.add(next)
        focusWanted = true
    }

    fun popTo(size: Int) {
        while (stack.size > size) stack.removeAt(stack.lastIndex)
        focusWanted = true
    }

    fun back() = when {
        stack.size > 1 -> popTo(stack.size - 1)
        query.isNotEmpty() -> { query = ""; focusWanted = true }
        else -> onBack()
    }

    fun select(next: MusicTab) {
        tab = next
        query = ""
        stack.clear()
        stack.add(MusicLevel(when (next) {
            MusicTab.ARTISTS -> JellyfinMusicFolder.Artists
            MusicTab.RECENT -> JellyfinMusicFolder.Recent
            MusicTab.PLAYED -> JellyfinMusicFolder.Played(progress.recentlyPlayedMusic(server))
        }))
    }

    suspend fun start(queue: List<JellyfinMusicItem>, track: JellyfinMusicItem) {
        val position = progress.musicPosition(server, track)
        when (settings.resumeMode.first()) {
            SettingsRepository.ResumeMode.ASK -> if (position >= 10_000L) {
                resume = Triple(track.title, position) { at -> onPlay(server.id, queue, track, at) }
            } else onPlay(server.id, queue, track, 0L)
            SettingsRepository.ResumeMode.AUTO -> onPlay(server.id, queue, track, position)
            SettingsRepository.ResumeMode.NEVER -> onPlay(server.id, queue, track, 0L)
        }
    }

    fun open(item: JellyfinMusicItem) {
        val folder = item.openFolder()
        if (folder != null) {
            push(MusicLevel(folder, item))
            return
        }
        val shown = level
        scope.launch {
            try {
                val queue = if (shown.folder is JellyfinMusicFolder.Album) shown.entries
                    else item.albumId?.let { client.musicAlbum(server, it) }.orEmpty().ifEmpty { listOf(item) }
                start(queue, item)
            } catch (_: IOException) {
                playFailed = true
            }
        }
    }

    fun playAlbum(shuffle: Boolean) {
        val queue = level.entries.takeIf { it.isNotEmpty() } ?: return
        // Play is the album in order and Shuffle in a random one, whatever the queue was set to before.
        if (player.audioShuffle.value != shuffle) player.toggleAudioShuffle()
        scope.launch { onPlay(server.id, queue, if (shuffle) queue.random() else queue.first(), 0L) }
    }

    LaunchedEffect(level, level.page, retry) {
        if (level.page <= level.loadedPage) return@LaunchedEffect
        val folder = level.folder
        if (folder is JellyfinMusicFolder.Search) delay(300)
        try {
            if (folder is JellyfinMusicFolder.Album) {
                level.entries = client.musicAlbum(server, folder.id)
                level.more = false
            } else {
                val result = client.music(server, folder, level.page)
                level.entries = (if (level.page == 0) result.items else level.entries + result.items).distinctBy { it.id }
                level.more = result.hasMore
            }
            level.failed = false
            level.loadedPage = level.page
        } catch (_: IOException) {
            level.failed = true
        }
    }

    val currentTarget by rememberUpdatedState(target)
    DisposableEffect(onEntryHook) {
        onEntryHook {
            runCatching { currentTarget.requestFocus() }.getOrDefault(false) ||
                runCatching { tabFocus.requestFocus() }.getOrDefault(false) ||
                runCatching { backFocus.requestFocus() }.getOrDefault(false)
        }
        onDispose { onEntryHook(null) }
    }
    BackHandler(enabled = active && resume == null && !playFailed) { back() }

    Column(
        modifier.fillMaxSize().padding(start = 20.mpx, end = 44.mpx, top = 52.mpx),
        verticalArrangement = Arrangement.spacedBy(14.mpx),
    ) {
        MusicTitle(if (stack.size == 1) stringResource(R.string.jellyfin_music) else level.opener?.title.orEmpty(), server.name.takeIf { stack.size == 1 })
        if (stack.size == 1) {
            Row(Modifier.fillMaxWidth().height(56.mpx), verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.mpx), verticalAlignment = Alignment.Bottom) {
                    MusicTab.entries.forEach { option ->
                        StageTab(stringResource(option.label), "", option == tab, { if (option != tab || query.isNotEmpty()) select(option) },
                            if (option == tab) Modifier.focusRequester(tabFocus) else Modifier)
                    }
                }
                Spacer(Modifier.weight(1f))
                StageSearchField(query, { query = it }, stringResource(R.string.common_search), Modifier.width(380.mpx))
            }
        } else {
            Row(Modifier.height(56.mpx), horizontalArrangement = Arrangement.spacedBy(12.mpx), verticalAlignment = Alignment.CenterVertically) {
                StageButton(stringResource(R.string.common_back), ::back, Modifier.focusRequester(backFocus),
                    icon = OwnTVIcon.CHEVRON_LEFT, height = 56.mpx, textSize = 19)
                stack.dropLast(1).forEachIndexed { index, crumb ->
                    val label = if (index == 0) trimmed.ifEmpty { stringResource(tab.label) } else crumb.opener?.title.orEmpty()
                    StageButton(label, { popTo(index + 1) }, Modifier.widthIn(max = 360.mpx), height = 46.mpx, textSize = 17)
                }
            }
        }
        key(level) {
            val shown = level
            val focusItem: (Int, JellyfinMusicItem) -> Modifier = { index, item ->
                (if (index == focusIndex) Modifier.focusRequester(itemFocus) else Modifier)
                    .onFocusChanged { if (it.isFocused) shown.focusId = item.id }
            }
            val gridState = rememberLazyGridState()
            val listState = rememberLazyListState()
            val grid = shown.folder is JellyfinMusicFolder.Artists || shown.folder is JellyfinMusicFolder.Recent ||
                shown.folder is JellyfinMusicFolder.Artist
            LaunchedEffect(focusWanted, shown.loadedPage, shown.failed, active) {
                if (!focusWanted || !active) return@LaunchedEffect
                withFrameNanos { }
                // Until there is something to land on, focus waits on the tab (or Back) rather than nowhere.
                if (!shown.loaded && !shown.failed) {
                    runCatching { (if (stack.size == 1) tabFocus else backFocus).requestFocus() }
                    return@LaunchedEffect
                }
                if (target == itemFocus) {
                    if (grid) gridState.scrollToItem(focusIndex) else listState.scrollToItem(listIndex(shown, focusIndex))
                }
                withFrameNanos { }
                if (runCatching { target.requestFocus() }.getOrDefault(false)) focusWanted = false
            }
            val cards = Modifier.musicCards(itemFocus)
            when {
                shown.entries.isEmpty() && shown.failed -> MusicState(OwnTVIcon.WARNING, stringResource(R.string.files_music_unreachable)) {
                    StageButton(stringResource(R.string.common_retry), { shown.failed = false; retry++ },
                        Modifier.focusRequester(retryFocus), height = 56.mpx, textSize = 19)
                }
                shown.entries.isEmpty() && !shown.loaded -> MusicLoading(grid)
                shown.entries.isEmpty() -> MusicState(OwnTVIcon.AUDIO, when (val folder = shown.folder) {
                    JellyfinMusicFolder.Artists, JellyfinMusicFolder.Recent -> stringResource(R.string.files_music_empty_library)
                    is JellyfinMusicFolder.Played -> stringResource(R.string.files_music_empty_played)
                    is JellyfinMusicFolder.Search -> stringResource(R.string.search_nothing_found, folder.query)
                    else -> stringResource(R.string.files_music_empty_folder)
                })
                album -> AlbumPage(shown, playingId, listState, itemFocus, playFocus, focusItem, ::open, ::playAlbum)
                grid -> {
                    LoadMore(shown) { gridState.layoutInfo.let { (it.visibleItemsInfo.lastOrNull()?.index ?: 0) to it.totalItemsCount } }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(6),
                        state = gridState,
                        modifier = cards.fillMaxSize(),
                        contentPadding = PaddingValues(start = 12.mpx, end = 12.mpx, top = 10.mpx, bottom = 40.mpx),
                        horizontalArrangement = Arrangement.spacedBy(30.mpx),
                        verticalArrangement = Arrangement.spacedBy(34.mpx),
                    ) {
                        itemsIndexed(shown.entries, key = { _, it -> it.id }) { index, item ->
                            BoxWithConstraints {
                                StagePoster(
                                    title = item.title,
                                    onClick = { open(item) },
                                    width = maxWidth,
                                    height = maxWidth,
                                    modifier = focusItem(index, item),
                                    line = item.artist.takeIf { item.type == ALBUM },
                                ) { MusicArt(item.artwork, if (item.type == ARTIST) OwnTVIcon.PERSON else OwnTVIcon.AUDIO, 0.46f) }
                            }
                        }
                    }
                }
                else -> {
                    LoadMore(shown) { listState.layoutInfo.let { (it.visibleItemsInfo.lastOrNull()?.index ?: 0) to it.totalItemsCount } }
                    LazyColumn(
                        Modifier.widthIn(max = 1180.mpx).then(cards).fillMaxSize(),
                        state = listState,
                        contentPadding = PaddingValues(start = 6.mpx, end = 6.mpx, top = 4.mpx, bottom = 40.mpx),
                        verticalArrangement = Arrangement.spacedBy(6.mpx),
                    ) {
                        if (shown.folder is JellyfinMusicFolder.Search) {
                            musicGroup(R.string.jellyfin_music_artists, shown.entries, { it.type == ARTIST }, playingId, focusItem, ::open)
                            musicGroup(R.string.files_music_albums, shown.entries, { it.type == ALBUM }, playingId, focusItem, ::open)
                            musicGroup(R.string.files_music_songs, shown.entries, { it.type != ARTIST && it.type != ALBUM }, playingId, focusItem, ::open)
                        } else {
                            itemsIndexed(shown.entries, key = { _, it -> it.id }) { index, item ->
                                MusicRow(item, item.id == playingId, null, { open(item) }, focusItem(index, item))
                            }
                        }
                    }
                }
            }
        }
    }
    resume?.let { (title, position, play) ->
        StagePopup(
            onDismiss = { resume = null },
            title = stringResource(R.string.common_resume_prompt),
            width = 720.mpx,
            buttons = {
                StagePopupButton(stringResource(R.string.common_resume), { resume = null; scope.launch { play(position) } })
                StagePopupButton(stringResource(R.string.common_start_over), { resume = null; scope.launch { play(0L) } })
            },
        ) { Text(title, color = StageColors.Text, style = stageText(20, 500)) }
    }
    if (playFailed) StageNotice(stringResource(R.string.files_music_unreachable), null, { playFailed = false })
}

/** A search lists artists, then albums, then songs, each under its heading; [index] runs across all three. */
private fun LazyListScope.musicGroup(
    heading: Int,
    entries: List<JellyfinMusicItem>,
    take: (JellyfinMusicItem) -> Boolean,
    playingId: String?,
    focusItem: (Int, JellyfinMusicItem) -> Modifier,
    open: (JellyfinMusicItem) -> Unit,
) {
    val rows = entries.withIndex().filter { take(it.value) }
    if (rows.isEmpty()) return
    item(key = "heading-$heading") {
        Text(stringResource(heading), Modifier.padding(start = 20.mpx, top = 18.mpx, bottom = 8.mpx),
            color = StageColors.Muted, style = stageText(24, 800), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    rows.forEach { (index, item) ->
        item(key = item.id) {
            MusicRow(item, item.id == playingId, null, { open(item) }, focusItem(index, item))
        }
    }
}

/** Where entry [index] sits in a search's list, past the headings before it. */
private fun listIndex(level: MusicLevel, index: Int): Int {
    if (level.folder !is JellyfinMusicFolder.Search) return index
    val item = level.entries.getOrNull(index) ?: return 0
    val groups = listOf<(JellyfinMusicItem) -> Boolean>({ it.type == ARTIST }, { it.type == ALBUM }, { it.type != ARTIST && it.type != ALBUM })
    var position = 0
    for (group in groups) {
        val rows = level.entries.filter(group)
        if (rows.isEmpty()) continue
        position++
        val at = rows.indexOf(item)
        if (at >= 0) return position + at
        position += rows.size
    }
    return 0
}

/** Asks for the next page while focus is within a screen of the end, so no "More" button is needed. */
@Composable
private fun LoadMore(level: MusicLevel, position: () -> Pair<Int, Int>) {
    LaunchedEffect(level) {
        snapshotFlow(position).collect { (last, total) ->
            if (level.more && !level.failed && level.loadedPage == level.page && last >= total - 12) level.page++
        }
    }
}

@Composable
private fun MusicTitle(title: String, server: String?) {
    Row(horizontalArrangement = Arrangement.spacedBy(18.mpx)) {
        Text(title, Modifier.weight(1f, fill = false).alignByBaseline(), color = StageColors.Text,
            style = stageText(46, 800, (-1).mpxSp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (server != null) {
            Text(server, Modifier.alignByBaseline(), color = StageColors.Muted, style = stageText(21, 500),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** The card list as one focus group: entering it lands on [itemFocus], the remembered card. */
private fun Modifier.musicCards(itemFocus: FocusRequester): Modifier =
    focusProperties { onEnter = { runCatching { itemFocus.requestFocus() } } }.focusGroup()

@Composable
private fun AlbumPage(
    level: MusicLevel,
    playingId: String?,
    listState: LazyListState,
    itemFocus: FocusRequester,
    playFocus: FocusRequester,
    focusItem: (Int, JellyfinMusicItem) -> Modifier,
    open: (JellyfinMusicItem) -> Unit,
    playAlbum: (Boolean) -> Unit,
) {
    val tracks = level.entries
    val shadow = stageShadow(0.45f)
    Row(Modifier.fillMaxSize().padding(top = 10.mpx), horizontalArrangement = Arrangement.spacedBy(48.mpx)) {
        Column(Modifier.width(400.mpx)) {
            Box(
                Modifier.size(400.mpx)
                    .drawBehind { drawBoxShadow(shadow, 26.mpx.toPx(), 16.mpx.toPx(), dy = 10.mpx.toPx()) }
                    .clip(RoundedCornerShape(16.mpx)),
            ) { MusicArt(level.opener?.artwork ?: tracks.first().artwork, OwnTVIcon.AUDIO, 0.46f) }
            (level.opener?.artist ?: tracks.first().artist)?.let {
                Text(it, Modifier.padding(top = 24.mpx), color = StageColors.Text, style = stageText(24, 700),
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            val total = tracks.sumOf { it.durationMs ?: 0L }
            val meta = listOfNotNull(
                pluralStringResource(R.plurals.files_music_song_count, tracks.size, tracks.size),
                total.takeIf { it > 0 }?.let { DateUtils.formatElapsedTime(it / 1000) },
            ).joinToString(stringResource(R.string.content_epg_bits_separator))
            Text(meta, Modifier.padding(top = 6.mpx), color = StageColors.Muted, style = stageText(18, 500), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(Modifier.padding(top = 26.mpx), horizontalArrangement = Arrangement.spacedBy(14.mpx)) {
                StageButton(stringResource(R.string.content_play), { playAlbum(false) }, Modifier.focusRequester(playFocus),
                    icon = OwnTVIcon.PLAY, height = 56.mpx, textSize = 19)
                StageButton(stringResource(R.string.audio_shuffle), { playAlbum(true) }, icon = OwnTVIcon.SWAP, height = 56.mpx, textSize = 19)
            }
        }
        LazyColumn(
            Modifier.weight(1f).musicCards(itemFocus).fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(start = 6.mpx, end = 6.mpx, top = 4.mpx, bottom = 40.mpx),
            verticalArrangement = Arrangement.spacedBy(6.mpx),
        ) {
            itemsIndexed(tracks, key = { _, it -> it.id }) { index, item ->
                MusicRow(item, item.id == playingId, index + 1, { open(item) }, focusItem(index, item))
            }
        }
    }
}

/**
 * A song, an artist or an album as a row. With [number] it is an album's track: the number (the accent
 * bars while it plays) and no picture. The playing song reads in the accent with "Now playing" in place
 * of its length.
 */
@Composable
private fun MusicRow(item: JellyfinMusicItem, playing: Boolean, number: Int?, onClick: () -> Unit, modifier: Modifier) {
    val accent = stageAccent.accent
    val separator = stringResource(R.string.content_epg_bits_separator)
    val line = when (item.type) {
        ARTIST -> null
        ALBUM -> item.artist
        else -> if (number != null) null else listOfNotNull(item.artist, item.album).joinToString(separator).ifEmpty { null }
    }
    StageRow(onClick, if (number != null) 72.mpx else 84.mpx, modifier.fillMaxWidth()) { focused ->
        if (number != null) {
            Box(Modifier.width(40.mpx), contentAlignment = Alignment.CenterEnd) {
                if (playing) OwnTVIcon(OwnTVIcon.EQ, accent, Modifier.size(24.mpx))
                else Text(number.toString(), color = if (focused) StageColors.FxLine else StageColors.Dim, style = stageText(19, 700), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        } else {
            Box(Modifier.size(56.mpx).clip(RoundedCornerShape(10.mpx))) {
                MusicArt(item.artwork, if (item.type == ARTIST) OwnTVIcon.PERSON else OwnTVIcon.AUDIO, 0.5f)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(item.title, color = if (focused) StageColors.FxText else if (playing) accent else StageColors.Text,
                style = stageText(21, 700), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (line != null) {
                Text(line, color = if (focused) StageColors.FxLine else StageColors.Muted, style = stageText(16, 500),
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (playing) {
            StageTag(stringResource(R.string.shell_now_playing), tint = accent)
        } else {
            item.durationMs?.takeIf { it > 0 && item.type != ARTIST && item.type != ALBUM }?.let {
                Text(DateUtils.formatElapsedTime(it / 1000), color = if (focused) StageColors.FxLine else StageColors.Dim,
                    style = stageText(18, 600), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** The item's picture, over the muted [fallback] glyph that shows while it loads or when there is none. */
@Composable
private fun BoxScope.MusicArt(url: String?, fallback: OwnTVIcon, glyph: Float) {
    Box(Modifier.matchParentSize().background(StageColors.ControlFill), contentAlignment = Alignment.Center) {
        OwnTVIcon(fallback, StageColors.Muted, Modifier.fillMaxSize(glyph))
    }
    if (url != null) {
        AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
    }
}

/** Flat placeholders in the shape of what is loading: tiles for a grid, rows for a list. */
@Composable
private fun MusicLoading(grid: Boolean) {
    val fill = StageColors.ControlFill
    if (grid) {
        Column(Modifier.padding(start = 12.mpx, end = 12.mpx, top = 10.mpx), verticalArrangement = Arrangement.spacedBy(34.mpx)) {
            repeat(2) {
                Row(horizontalArrangement = Arrangement.spacedBy(30.mpx)) {
                    repeat(6) {
                        Column(Modifier.weight(1f)) {
                            Box(Modifier.fillMaxWidth().aspectRatio(1f).background(fill, RoundedCornerShape(16.mpx)))
                            Box(Modifier.padding(top = 12.mpx).fillMaxWidth(0.62f).height(17.mpx).background(fill, RoundedCornerShape(6.mpx)))
                        }
                    }
                }
            }
        }
    } else {
        Column(Modifier.widthIn(max = 1180.mpx).padding(start = 6.mpx, top = 4.mpx), verticalArrangement = Arrangement.spacedBy(6.mpx)) {
            repeat(6) {
                Row(Modifier.height(84.mpx).padding(horizontal = 20.mpx), horizontalArrangement = Arrangement.spacedBy(18.mpx),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(56.mpx).background(fill, RoundedCornerShape(10.mpx)))
                    Box(Modifier.width(420.mpx).height(20.mpx).background(fill, RoundedCornerShape(6.mpx)))
                }
            }
        }
    }
}

/** An empty or failed view: the glyph in a 96 circle, the message, then [action] (Retry). */
@Composable
private fun MusicState(icon: OwnTVIcon, message: String, action: (@Composable () -> Unit)? = null) {
    Column(Modifier.padding(start = 12.mpx, top = 40.mpx), verticalArrangement = Arrangement.spacedBy(18.mpx)) {
        Box(Modifier.size(96.mpx).background(StageColors.ControlFill, CircleShape), contentAlignment = Alignment.Center) {
            OwnTVIcon(icon, StageColors.Muted, Modifier.size(42.mpx))
        }
        Text(message, color = StageColors.Muted, style = stageText(21, 500))
        action?.invoke()
    }
}
