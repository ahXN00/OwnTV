package tv.own.owntv.features.shell.components

import tv.own.owntv.ui.theme.StageColors
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import tv.own.owntv.ui.theme.mpx
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import tv.own.owntv.R
import tv.own.owntv.core.database.entity.SourceEntity
import tv.own.owntv.ui.components.trapAllFocusExit

/**
 * The Stage playlist switcher: the options-menu style, 620 wide under the playlist pill, over
 * the Stage scrim with the pill itself redrawn above it, lit, at [pillBounds]. Rows: "All playlists"
 * with the layers icon, then the playlists with their marks and channel counts, then the media servers
 * (Jellyfin) with a server mark and their film and series counts; a ✓ marks the current one.
 * Under the list, outside its scroll, "Resync now" for the current choice (one playlist, or all).
 */
@Composable
fun StagePlaylistMenu(
    playlists: List<SourceEntity>,
    activeId: Long,
    pillLabel: String,
    pillBounds: androidx.compose.ui.geometry.Rect?,
    onSelect: (Long) -> Unit,
    onResync: () -> Unit,
    onDismiss: () -> Unit,
) {
    val channelDao = org.koin.compose.koinInject<tv.own.owntv.core.database.dao.ChannelDao>()
    val movieDao = org.koin.compose.koinInject<tv.own.owntv.core.database.dao.MovieDao>()
    val seriesDao = org.koin.compose.koinInject<tv.own.owntv.core.database.dao.SeriesDao>()
    val (servers, lists) = remember(playlists) { playlists.partition { it.type == tv.own.owntv.core.model.SourceType.JELLYFIN } }
    val marks = remember(playlists) { tv.own.owntv.ui.stage.PlaylistMark.forSources(playlists) }
    val counts by androidx.compose.runtime.produceState(emptyMap<Long, Int>(), lists) {
        value = lists.associate { it.id to runCatching { channelDao.countForSourceOnce(it.id) }.getOrDefault(0) }
    }
    // A media server has no channels; what it holds is films and series.
    val libraryCounts by androidx.compose.runtime.produceState(emptyMap<Long, Pair<Int, Int>>(), servers) {
        value = servers.associate {
            it.id to (runCatching { movieDao.countForSourceOnce(it.id) }.getOrDefault(0) to runCatching { seriesDao.countForSourceOnce(it.id) }.getOrDefault(0))
        }
    }
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val numbers = remember(locale) { java.text.NumberFormat.getIntegerInstance(locale) }
    val selectedFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { selectedFocus.requestFocus() } }
    BackHandler { onDismiss() }

    Box(Modifier.fillMaxSize().background(StageColors.Scrim)) {
        if (pillBounds != null) {
            val density = androidx.compose.ui.platform.LocalDensity.current
            with(density) {
                tv.own.owntv.ui.stage.StagePill(
                    text = pillLabel,
                    icon = tv.own.owntv.ui.components.OwnTVIcon.LAYERS,
                    trailingIcon = tv.own.owntv.ui.components.OwnTVIcon.CHEVRON_DOWN,
                    onClick = {},
                    enabled = false,
                    highlighted = true,
                    modifier = Modifier
                        .offset { androidx.compose.ui.unit.IntOffset(pillBounds.left.toInt(), pillBounds.top.toInt()) }
                        .width(pillBounds.width.toDp()),
                )
            }
        }
        tv.own.owntv.ui.stage.StageMenu(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = 104.mpx, end = 100.mpx, bottom = 24.mpx)
                .width(620.mpx)
                .trapAllFocusExit()
                .focusGroup(),
        ) {
            tv.own.owntv.ui.stage.StageMenuHeader(
                title = stringResource(R.string.content_playlist_picker_title),
                subtitle = stringResource(R.string.content_playlist_picker_subtitle),
            )
            // The list scrolls under a fixed heading: without it the menu ran off the bottom of the screen
            // at about 17 playlists, and the rest could not be reached.
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                tv.own.owntv.ui.stage.StageMenuItem(
                    text = stringResource(R.string.content_all_playlists),
                    icon = tv.own.owntv.ui.components.OwnTVIcon.LAYERS,
                    checked = activeId <= 0,
                    onClick = { onSelect(-1L); onDismiss() },
                    modifier = if (activeId <= 0) Modifier.focusRequester(selectedFocus) else Modifier,
                )
                if (lists.isNotEmpty()) {
                    tv.own.owntv.ui.stage.StagePopupDivider()
                    if (servers.isNotEmpty()) tv.own.owntv.ui.stage.StagePopupLabel(stringResource(R.string.settings_playlists).uppercase())
                }
                lists.forEach { source ->
                    val current = source.id == activeId
                    tv.own.owntv.ui.stage.StageMenuItem(
                        text = source.name,
                        leading = { tv.own.owntv.ui.stage.StagePlaylistMark(marks.getValue(source.id)) },
                        value = if (current) null else counts[source.id]?.let(numbers::format),
                        checked = current,
                        onClick = { onSelect(source.id); onDismiss() },
                        modifier = if (current) Modifier.focusRequester(selectedFocus) else Modifier,
                    )
                }
                if (servers.isNotEmpty()) {
                    tv.own.owntv.ui.stage.StagePopupDivider()
                    tv.own.owntv.ui.stage.StagePopupLabel(stringResource(R.string.content_media_servers).uppercase())
                }
                servers.forEach { source ->
                    val current = source.id == activeId
                    val held = libraryCounts[source.id]
                    tv.own.owntv.ui.stage.StageMenuItem(
                        text = source.name,
                        icon = tv.own.owntv.ui.components.OwnTVIcon.NETWORK,
                        value = held?.takeUnless { current }?.let { (films, shows) ->
                            listOfNotNull(
                                films.takeIf { it > 0 }?.let { androidx.compose.ui.res.pluralStringResource(R.plurals.sync_count_movies, it, numbers.format(it)) },
                                shows.takeIf { it > 0 }?.let { androidx.compose.ui.res.pluralStringResource(R.plurals.sync_count_series, it, numbers.format(it)) },
                            ).joinToString(stringResource(R.string.content_epg_bits_separator)).ifBlank { null }
                        },
                        checked = current,
                        onClick = { onSelect(source.id); onDismiss() },
                        modifier = if (current) Modifier.focusRequester(selectedFocus) else Modifier,
                    )
                }
            }
            tv.own.owntv.ui.stage.StagePopupDivider()
            tv.own.owntv.ui.stage.StageMenuItem(
                text = stringResource(R.string.settings_sources_resync_now_full),
                icon = tv.own.owntv.ui.components.OwnTVIcon.REFRESH,
                value = playlists.firstOrNull { it.id == activeId }?.name ?: stringResource(R.string.content_all_playlists),
                onClick = { onResync(); onDismiss() },
            )
        }
    }
}
