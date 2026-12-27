package tv.own.owntv.features.shell.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import tv.own.owntv.R
import tv.own.owntv.core.database.entity.ChannelEntity
import tv.own.owntv.core.database.entity.EpgProgrammeEntity
import tv.own.owntv.core.i18n.HorizontalDirection
import tv.own.owntv.core.i18n.arrow
import tv.own.owntv.core.i18n.horizontalDirection
import tv.own.owntv.core.parser.XtEpgEntry
import tv.own.owntv.features.epg.EpgViewModel
import tv.own.owntv.features.epg.ProgrammeDayPage
import tv.own.owntv.features.home.relativeLastWatchedLabel
import tv.own.owntv.features.live.LiveStageRow
import tv.own.owntv.core.live.ProviderTags
import tv.own.owntv.features.settings.SettingsViewModel
import tv.own.owntv.ui.components.chNavPaging
import tv.own.owntv.ui.components.jumpLazyListTo
import tv.own.owntv.ui.stage.PlaylistMark
import tv.own.owntv.ui.stage.StageKeyHints
import tv.own.owntv.ui.stage.stageGlass
import tv.own.owntv.ui.stage.stageSelectedBar
import tv.own.owntv.ui.theme.StageColors
import tv.own.owntv.ui.theme.StageRadii
import tv.own.owntv.ui.theme.gradientWash
import tv.own.owntv.ui.theme.mpx
import tv.own.owntv.ui.theme.stageAccent
import tv.own.owntv.ui.theme.stageText

/**
 * Lets a channel list open one channel's guide, the Program details page, over itself. "Watch" there is the
 * list's own OK on that channel; [onPlayFromStart] is the shell's one route for a programme from its start.
 */
class ChannelListGuide(
    val vm: EpgViewModel,
    val onPlayFromStart: (ChannelEntity, EpgProgrammeEntity) -> Unit,
)

/**
 * A channel list that slides in over the playing video, as a Stage glass sheet 20 from the screen edge.
 * Two instances exist in the player: Left opens the playing channel's own provider category (anchored
 * left), Right opens the profile's watch history (anchored right, [watchedAt] set). Rows are the Live TV
 * list's own [LiveStageRow]; the playing channel carries the accent bar. Browse with the D-pad, OK
 * switches channel, Back — or pushing outwards past the list edge — closes it, all without leaving
 * full-screen. The current channel is focused first; in the history list it is the newest row, so focus
 * starts on the row after it and OK there really changes channel.
 * The remote's paging keys (CH+/CH−, rewind/fast-forward by default) page through it as in the Live list.
 * With a [guide], OK held opens the focused channel's programmes, and so does pushing inwards on the left list.
 */
@Composable
fun ChannelListOverlay(
    channels: List<ChannelEntity>,
    currentId: Long?,
    onSelect: (ChannelEntity) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    nowProgrammes: Map<Long, XtEpgEntry> = emptyMap(),
    nowPlaying: Map<Long, String> = emptyMap(),
    favoriteIds: Set<Long> = emptySet(),
    playlistMarks: Map<Long, PlaylistMark> = emptyMap(),
    title: String? = null,
    alignEnd: Boolean = false,
    showNumbers: Boolean = true,
    /** History only: channel id → when it was last watched, shown at the row's end. */
    watchedAt: Map<Long, Long>? = null,
    onOpenCategories: (() -> Unit)? = null,
    onMinute: (List<ChannelEntity>) -> Unit = {},
    guide: ChannelListGuide? = null,
) {
    val history = watchedAt != null
    val playingIndex = remember(channels, currentId) { channels.indexOfFirst { it.id == currentId } }
    val currentIndex = remember(channels, playingIndex, history) {
        when {
            history && playingIndex == 0 && channels.size > 1 -> 1
            else -> playingIndex.coerceAtLeast(0)
        }
    }
    BackHandler { onDismiss() }

    val outward = if (alignEnd) HorizontalDirection.END else HorizontalDirection.START
    val shade = tv.own.owntv.ui.theme.stageTone(Color(2, 5, 6), Color(244, 247, 245))
    Box(
        modifier = modifier
            .fillMaxSize()
            // Darken only the side the sheet is on, so the picture stays visible beside it.
            .gradientWash(
                vertical = false,
                *(if (alignEnd) arrayOf(0.38f to Color.Transparent, 0.62f to shade.copy(alpha = 0.45f), 1f to shade.copy(alpha = 0.72f))
                else arrayOf(0f to shade.copy(alpha = 0.72f), 0.38f to shade.copy(alpha = 0.45f), 0.62f to Color.Transparent)),
            ),
    ) {
        ChannelListPanel(
            channels = channels,
            currentId = currentId,
            entryIndex = currentIndex,
            onSelect = onSelect,
            nowProgrammes = nowProgrammes,
            nowPlaying = nowPlaying,
            favoriteIds = favoriteIds,
            playlistMarks = playlistMarks,
            title = title,
            showNumbers = showNumbers,
            watchedAt = watchedAt,
            onMinute = onMinute,
            guide = guide,
            outward = outward,
            // Pushing outward from the Start panel opens categories when they are wired; pushing outward
            // from the End panel closes it. Back always closes.
            onOutward = if (!alignEnd && onOpenCategories != null) onOpenCategories else onDismiss,
            // Multiview's picker, on the end side, goes back to categories.
            outwardHint = when {
                onOpenCategories != null -> outward.arrow(LocalLayoutDirection.current) to stringResource(R.string.content_category_browser_title)
                alignEnd -> outward.arrow(LocalLayoutDirection.current) to stringResource(R.string.content_close)
                else -> null
            },
            modifier = Modifier
                .align(if (alignEnd) Alignment.CenterEnd else Alignment.CenterStart)
                .padding(horizontal = 20.mpx, vertical = 22.mpx)
                .fillMaxHeight()
                .width(if (history) 760.mpx else 720.mpx),
        )
    }
}

/**
 * The glass list itself — heading, "Now playing" line, the rows and the key hints — shared by
 * [ChannelListOverlay] and the two-pane [ChannelBrowserOverlay]. [entryIndex] is the row focus lands on;
 * with [autoFocus] the list takes focus as it opens, otherwise it waits for [focusTarget] to be asked
 * and scrolls back to [entryIndex] whenever [channels] changes (a new category on the right).
 * Pushing towards [outward] calls [onOutward]; the caller owns Back.
 */
@Composable
internal fun ChannelListPanel(
    channels: List<ChannelEntity>,
    currentId: Long?,
    entryIndex: Int,
    onSelect: (ChannelEntity) -> Unit,
    outward: HorizontalDirection,
    onOutward: () -> Unit,
    outwardHint: Pair<String, String>?,
    modifier: Modifier = Modifier,
    nowProgrammes: Map<Long, XtEpgEntry> = emptyMap(),
    nowPlaying: Map<Long, String> = emptyMap(),
    favoriteIds: Set<Long> = emptySet(),
    playlistMarks: Map<Long, PlaylistMark> = emptyMap(),
    title: String? = null,
    showNumbers: Boolean = true,
    watchedAt: Map<Long, Long>? = null,
    focusTarget: FocusRequester = remember { FocusRequester() },
    autoFocus: Boolean = true,
    onFocusChannel: (ChannelEntity) -> Unit = {},
    /** Each minute, the channels whose rows are on screen, so their programmes can be read again. */
    onMinute: (List<ChannelEntity>) -> Unit = {},
    guide: ChannelListGuide? = null,
) {
    val layoutDirection = LocalLayoutDirection.current
    val history = watchedAt != null
    val playingIndex = remember(channels, currentId) { channels.indexOfFirst { it.id == currentId } }
    val listState = rememberLazyListState()
    // The row that owns [focusTarget]: the entry row at first, then wherever paging jumped to.
    var targetIndex by remember(channels, entryIndex) { mutableIntStateOf(entryIndex) }
    var focusedIndex by remember(channels, entryIndex) { mutableIntStateOf(entryIndex) }
    var listFocused by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // Time left, progress and "watched 5 min ago" move with the clock while the list stays open.
    val nowMs = tv.own.owntv.features.live.rememberMinuteClock()
    // Only the rows on screen: an "All channels" list can hold tens of thousands, and a channel whose
    // guide had nothing on when the list opened must still show what starts while it stays open.
    val openedAt = remember { nowMs }
    LaunchedEffect(nowMs) {
        if (nowMs == openedAt) return@LaunchedEffect
        val onScreen = listState.layoutInfo.visibleItemsInfo.mapNotNull { channels.getOrNull(it.index) }
        if (onScreen.isNotEmpty()) onMinute(onScreen)
    }
    val settingsVm: SettingsViewModel = koinViewModel()
    val chNavEnabled by settingsVm.chNavEnabled.collectAsStateWithLifecycle()
    val chNavUpSkip by settingsVm.chNavUpSkip.collectAsStateWithLifecycle()
    val chNavDownSkip by settingsVm.chNavDownSkip.collectAsStateWithLifecycle()
    LaunchedEffect(if (autoFocus) Unit else channels) {
        runCatching { listState.scrollToItem(entryIndex) }
        if (autoFocus) runCatching { focusTarget.requestFocus() }
    }

    // The channel whose programmes are open over the list. The list stays composed behind the page, so
    // closing it finds the same rows.
    var guideFor by remember { mutableStateOf<ChannelEntity?>(null) }
    // Pushing inwards is free only on the list at the start edge: on the other one that key closes it.
    val guideOnInward = guide != null && outward == HorizontalDirection.START
    if (guide != null) {
        ChannelGuidePage(guide, guideFor, showNumbers, onSelect) { closed ->
            guideFor = null
            channels.indexOfFirst { it.id == closed.id }.takeIf { it >= 0 }?.let { targetIndex = it }
            scope.launch {
                withFrameNanos { }
                runCatching { focusTarget.requestFocus() }
            }
        }
    }

    val accent = stageAccent.accent
    Column(
        modifier = modifier
            .stageGlass(StageRadii.Sheet, overContent = true)
            .onPreviewKeyEvent { e ->
                val direction = if (e.type == KeyEventType.KeyDown) e.key.horizontalDirection(layoutDirection) else null
                when {
                    direction == null -> false
                    direction == outward -> { onOutward(); true }
                    guideOnInward -> {
                        if (e.nativeKeyEvent.repeatCount == 0) guideFor = channels.getOrNull(focusedIndex)
                        true
                    }
                    else -> false
                }
            }
            .padding(horizontal = 16.mpx, vertical = 26.mpx),
    ) {
        // "Catch-up · 978 channels        Live TV", as the Live TV header and category sheet have it.
        Row(
            Modifier.fillMaxWidth().padding(start = 14.mpx, end = 14.mpx),
            horizontalArrangement = Arrangement.spacedBy(16.mpx),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.mpx),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title ?: stringResource(R.string.content_channel_overlay_title),
                    style = stageText(26, 800), color = StageColors.Text,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                )
                Text(
                    "· " + pluralStringResource(R.plurals.content_live_channel_count, channels.size, channels.size),
                    style = stageText(18, 500), color = StageColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Text(stringResource(R.string.common_nav_live_tv), style = stageText(17, 400), color = StageColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        val playing = channels.getOrNull(playingIndex)
        val subLine = when {
            history -> stringResource(R.string.content_history_overlay_hint)
            playing != null -> listOfNotNull(
                stringResource(R.string.shell_now_playing),
                playing.number?.toString()?.takeIf { showNumbers },
                ProviderTags.parse(playing.name).name,
            ).joinToString(" · ")
            else -> null
        }
        subLine?.let {
            Text(
                it, style = stageText(16, 400), color = StageColors.Dim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 14.mpx, end = 14.mpx, top = 4.mpx, bottom = 12.mpx),
            )
        }
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .onFocusChanged { listFocused = it.hasFocus }
                .chNavPaging(
                    enabled = chNavEnabled,
                    upSkip = chNavUpSkip,
                    downSkip = chNavDownSkip,
                    isFocused = { listFocused },
                    lastIndex = { channels.lastIndex },
                    currentTargetIndex = { focusedIndex },
                    onJumpToIndex = { idx ->
                        targetIndex = idx
                        scope.jumpLazyListTo(listState, idx) { focusTarget.requestFocus() }
                    },
                ),
            // Room for the focus ring, which the list would otherwise clip.
            contentPadding = PaddingValues(horizontal = 4.mpx, vertical = 4.mpx),
            verticalArrangement = Arrangement.spacedBy(2.mpx),
        ) {
            itemsIndexed(channels, key = { _, ch -> ch.id }) { index, ch ->
                val isPlaying = index == playingIndex
                LiveStageRow(
                    nowMs = nowMs,
                    channel = ch,
                    name = ProviderTags.parse(ch.name),
                    now = nowProgrammes[ch.id],
                    nowTitle = nowPlaying[ch.id],
                    isFavorite = ch.id in favoriteIds,
                    showNumber = showNumbers,
                    mark = playlistMarks[ch.sourceId],
                    onFocus = { focusedIndex = index; onFocusChannel(ch) },
                    onClick = { onSelect(ch) },
                    onLongClick = { if (guide != null) guideFor = ch },
                    trailing = watchedAt?.let { times ->
                        {
                            Text(
                                if (isPlaying) stringResource(R.string.shell_now_playing)
                                else times[ch.id]?.let { relativeLastWatchedLabel(it, nowMs) }.orEmpty(),
                                style = stageText(15, if (isPlaying) 700 else 500),
                                color = if (isPlaying) accent else StageColors.Dim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    modifier = Modifier
                        .then(if (isPlaying) Modifier.stageSelectedBar(accent, 22.mpx) else Modifier)
                        .then(if (index == targetIndex) Modifier.focusRequester(focusTarget) else Modifier),
                )
            }
        }
        StageKeyHints(
            listOfNotNull(
                stringResource(R.string.common_ok) to stringResource(R.string.content_key_watch),
                outwardHint,
                when {
                    guideOnInward -> HorizontalDirection.END.arrow(layoutDirection) to stringResource(R.string.settings_player_ok_guide)
                    guide != null -> stringResource(R.string.content_key_hold_ok) to stringResource(R.string.settings_player_ok_guide)
                    else -> null
                },
                "CH±" to stringResource(R.string.content_key_page),
                stringResource(R.string.common_back) to stringResource(R.string.content_close),
            ),
            textSize = 16,
            modifier = Modifier.padding(start = 14.mpx, top = 14.mpx),
        )
    }
}

/** One channel's programmes over the list, while [channel] is set. "Watch" and "Watch from start" leave the
 *  list as well; anything else comes back to it through [onClosed]. */
@Composable
private fun ChannelGuidePage(
    guide: ChannelListGuide,
    channel: ChannelEntity?,
    showNumbers: Boolean,
    onWatch: (ChannelEntity) -> Unit,
    onClosed: (ChannelEntity) -> Unit,
) {
    if (channel == null) return
    ProgrammeDayPage(
        vm = guide.vm,
        channel = channel,
        showNumber = showNumbers,
        focusStartMs = null,
        onWatch = { onWatch(channel) },
        onPlayFromStart = { p -> guide.onPlayFromStart(channel, p) },
        onDismiss = { onClosed(channel) },
    )
}
