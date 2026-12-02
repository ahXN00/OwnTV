package tv.own.owntv.features.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.androidx.compose.koinViewModel
import tv.own.owntv.R
import tv.own.owntv.core.model.MediaType
import tv.own.owntv.features.profiles.ProfilesViewModel
import tv.own.owntv.ui.components.OwnTVIcon

/** These rows as Settings search finds them, by their own titles. */
internal val PROFILE_WATCHING_SEARCH_ROWS: List<Int> = listOf(
    R.string.profiles_save_history, R.string.profiles_allow_downloads,
)

/** How many rows [ProfileWatchingRows] draws, for the page's setting count. */
internal const val PROFILE_WATCHING_ROW_COUNT = 2

/**
 * The PROFILE part of Settings › Watching & recording: what the profile in use keeps and may do.
 * Save watch history opens one switch per section in the page's panel; Allow downloads flips in place.
 * They live here rather than in the profile editor, which holds only the profile itself (name,
 * picture, kids mode, PIN), and so they sit behind the Settings lock like every other setting.
 */
@Composable
internal fun ProfileWatchingRows(
    scrollState: androidx.compose.foundation.ScrollState,
    vm: ProfilesViewModel = koinViewModel(),
) {
    val pid by vm.activeProfileId.collectAsStateWithLifecycle()
    if (pid < 0) return
    val live by remember(pid) { vm.historyEnabled(pid, MediaType.LIVE) }.collectAsStateWithLifecycle(true)
    val movies by remember(pid) { vm.historyEnabled(pid, MediaType.MOVIE) }.collectAsStateWithLifecycle(true)
    val series by remember(pid) { vm.historyEnabled(pid, MediaType.SERIES) }.collectAsStateWithLifecycle(true)
    val downloads by remember(pid) { vm.downloadsAllowed(pid) }.collectAsStateWithLifecycle(true)
    var editingHistory by remember { mutableStateOf(false) }
    val historyFocus = remember { FocusRequester() }
    // Closing the panel lands back on this row at the page's old scroll, as Recording's rows do;
    // without it the page jumped to the top.
    var savedScroll by remember { mutableIntStateOf(0) }
    var reopened by remember { mutableStateOf(false) }
    LaunchedEffect(editingHistory) {
        if (editingHistory) { savedScroll = scrollState.value; reopened = true; return@LaunchedEffect }
        if (reopened) tv.own.owntv.ui.components.restoreAfterDialogClose(historyFocus, scrollState, savedScroll)
    }

    StageSettingsHeading(stringResource(R.string.settings_profile_group), PROFILE_WATCHING_ROW_COUNT)
    KeyedSettingRow(
        icon = OwnTVIcon.HISTORY,
        title = stringResource(R.string.profiles_save_history),
        desc = stringResource(R.string.profiles_save_history_description),
        value = SettingValue.Opens(historySectionsChip(live, movies, series)),
        helpKey = "profile_history",
        modifier = Modifier.focusRequester(historyFocus),
        onClick = { editingHistory = true },
    )
    KeyedSettingRow(
        icon = OwnTVIcon.DOWNLOADS,
        title = stringResource(R.string.profiles_allow_downloads),
        desc = stringResource(R.string.profiles_allow_downloads_description),
        value = SettingValue.Switch(downloads),
        helpKey = "profile_downloads",
        onClick = { vm.setDownloadsAllowed(pid, !downloads) },
    )

    if (editingHistory) {
        val close = { editingHistory = false }
        val switches: @Composable () -> Unit = {
            PanelSwitches(
                listOf(
                    Triple(stringResource(R.string.settings_history_live), live) { vm.setHistoryEnabled(pid, MediaType.LIVE, !live) },
                    Triple(stringResource(R.string.settings_history_movies), movies) { vm.setHistoryEnabled(pid, MediaType.MOVIE, !movies) },
                    Triple(stringResource(R.string.settings_history_series), series) { vm.setHistoryEnabled(pid, MediaType.SERIES, !series) },
                ),
                onDone = close,
            )
        }
        // Three switches: in the page's panel, a Stage popup elsewhere — as External player does.
        if (!panelEditor(close) { switches() }) {
            tv.own.owntv.ui.stage.StagePopup(
                onDismiss = close,
                title = stringResource(R.string.profiles_save_history),
                body = stringResource(R.string.profiles_save_history_description),
            ) { switches() }
        }
    }
}

/** Row chip: "On" (all three), "Off" (none), or the sections still kept. */
@Composable
internal fun historySectionsChip(live: Boolean, movies: Boolean, series: Boolean): String {
    val on = buildList {
        if (live) add(stringResource(R.string.settings_history_live))
        if (movies) add(stringResource(R.string.settings_history_movies))
        if (series) add(stringResource(R.string.settings_history_series))
    }
    return when (on.size) {
        0 -> stringResource(R.string.common_off)
        3 -> stringResource(R.string.common_on)
        else -> on.joinToString(", ")
    }
}
