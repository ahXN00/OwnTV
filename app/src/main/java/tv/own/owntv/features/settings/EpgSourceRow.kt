package tv.own.owntv.features.settings

import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.tv.material3.Text
import tv.own.owntv.R
import tv.own.owntv.ui.theme.mpx
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import tv.own.owntv.core.epg.EpgSource
import tv.own.owntv.core.i18n.HorizontalDirection
import tv.own.owntv.core.i18n.arrow
import tv.own.owntv.core.settings.EpgAutoRefresh
import tv.own.owntv.core.settings.EpgRefresh
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.core.sync.work.EpgSyncState
import tv.own.owntv.core.util.classifySyncFailure
import tv.own.owntv.ui.components.displayText

/** One guide on the EPG Sources list: its status line, its badge and the panel with its actions. */
@Composable
internal fun EpgRow(
    source: EpgSource,
    autoRefresh: EpgRefresh,
    counts: suspend () -> Triple<Int, Int, Int>,
    syncState: EpgSyncState,
    deleting: Boolean,
    rowFocus: FocusRequester?,
    actionsFocus: FocusRequester,
    keepPanel: Boolean,
    priority: String?,
    orderActions: List<StageAction>,
    onFocused: () -> Unit,
    onResync: () -> Unit,
    onCancelSync: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val count by produceState<Triple<Int, Int, Int>?>(initialValue = null, source.id, source.lastSyncAt, source.lastError) {
        value = runCatching { counts() }.getOrNull()
    }
    val activeSync = syncState as? EpgSyncState.Syncing
    val syncPercent = activeSync?.let {
        if (it.baseProgrammes > 0 && it.programmes > 0) {
            ((it.programmes.toLong() * 100) / it.baseProgrammes).toInt().coerceAtMost(99)
        } else {
            null
        }
    }
    val subtitle = if (tv.own.owntv.core.repository.EpgRepository.stalkerSourceIdOf(source.url) != null) {
        stringResource(R.string.settings_epg_sources_portal_guide)
    } else {
        // Never the account's user name and password: an XMLTV address often carries both.
        tv.own.owntv.core.network.HttpClient.redactUrl(source.url)
    }
    val status = epgSourceStatus(source, count, syncState)
    val failed = source.lastError != null && !syncState.isActive
    // What the guide still holds: a failed refresh removes nothing.
    val held = if (failed) epgSourceCounts(count) else null
    val badge = when {
        deleting -> stringResource(R.string.settings_epg_sources_deleting)
        activeSync != null -> syncPercent?.let { stringResource(R.string.settings_epg_sources_syncing_percent, it) }
            ?: stringResource(R.string.settings_epg_sources_syncing_label)
        syncState is EpgSyncState.Waiting -> stringResource(R.string.content_downloads_queued)
        autoRefresh.mode != EpgAutoRefresh.OFF -> stringResource(R.string.settings_sources_auto_refresh, epgRefreshLabel(autoRefresh))
        else -> null
    }
    val back = rowFocus ?: remember { FocusRequester() }
    val actions = epgSourceActions(deleting, syncState, orderActions, onResync, onCancelSync, onEdit, onDelete)
    StageSettingRow(
        icon = OwnTVIcon.EPG,
        title = source.name,
        // A failed guide shows its error in red on the right, so the line under the name is what it still holds,
        // or its address when it holds nothing.
        desc = if (failed) held ?: subtitle else status,
        value = when {
            failed -> SettingValue.Custom {
                Text(status, style = tv.own.owntv.ui.theme.stageText(18, 700), color = tv.own.owntv.ui.theme.StageColors.Danger, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 360.mpx))
            }
            badge != null -> SettingValue.Action(badge)
            else -> null
        },
        onClick = { if (actions.isNotEmpty()) runCatching { actionsFocus.requestFocus() } },
        keepPanel = keepPanel,
        help = SettingHelp(
            title = source.name,
            // The address on one line, the counts under it.
            text = subtitle,
            hints = listOf(
                HorizontalDirection.END.arrow(LocalLayoutDirection.current) to stringResource(R.string.settings_key_actions),
                stringResource(R.string.common_back) to stringResource(R.string.common_nav_settings),
            ),
            extra = {
                Text(status, style = tv.own.owntv.ui.theme.stageText(17, 500), color = if (failed) tv.own.owntv.ui.theme.StageColors.Danger else tv.own.owntv.ui.theme.StageColors.Muted)
                held?.let { Text(it, style = tv.own.owntv.ui.theme.stageText(17, 500), color = tv.own.owntv.ui.theme.StageColors.Muted) }
                priority?.let { Text(it, style = tv.own.owntv.ui.theme.stageText(17, 500), color = tv.own.owntv.ui.theme.StageColors.Muted) }
                if (actions.isNotEmpty()) StageActionColumn(actions, back, actionsFocus)
            },
        ),
        modifier = Modifier
            .focusRequester(back)
            .focusProperties { if (actions.isNotEmpty()) end = actionsFocus }
            .onFocusChanged { if (it.isFocused) onFocused() },
    )
}

/** "120 channels · 45,000 programmes", with its catch-up note, or null for a guide that holds nothing. */
@Composable
private fun epgSourceCounts(count: Triple<Int, Int, Int>?): String? {
    if (count == null || count.second <= 0) return null
    val counts = stringResource(
        R.string.settings_epg_sources_status_count,
        pluralStringResource(R.plurals.settings_epg_sources_status_count_channels, count.first, count.first),
        pluralStringResource(R.plurals.settings_epg_sources_status_count_programmes, count.second, count.second),
    )
    if (count.third <= 0) return counts
    val catchup = pluralStringResource(R.plurals.settings_epg_sources_catchup, count.third, count.third)
    return stringResource(R.string.settings_epg_sources_status_count_with_catchup, counts, catchup)
}

/**
 * The line under a guide's name: what the guide holds, the last error, or the progress of a first sync.
 * A guide being refreshed keeps showing what it holds (nothing is removed meanwhile): a count starting
 * again at zero reads as a guide that was wiped. The badge beside it says that it is syncing or queued.
 */
@Composable
private fun epgSourceStatus(
    source: EpgSource,
    count: Triple<Int, Int, Int>?,
    syncState: EpgSyncState,
): String {
    val held = epgSourceCounts(count)
    val catchupNote = count?.third?.takeIf { it > 0 }?.let {
        pluralStringResource(R.plurals.settings_epg_sources_catchup, it, it)
    }
    return when {
        syncState is EpgSyncState.Syncing && held == null -> when {
            syncState.programmes > 0 -> stringResource(
                R.string.settings_epg_sources_status_count,
                pluralStringResource(R.plurals.settings_epg_sources_status_count_channels, syncState.channels, syncState.channels),
                pluralStringResource(R.plurals.settings_epg_sources_status_count_programmes, syncState.programmes, syncState.programmes),
            )
            syncState.channels > 0 -> pluralStringResource(
                R.plurals.settings_epg_sources_status_count_channels,
                syncState.channels,
                syncState.channels,
            )
            else -> stringResource(R.string.settings_epg_sources_connecting)
        }
        source.lastError != null && !(held != null && syncState.isActive) -> stringResource(
            R.string.settings_epg_sources_error,
            classifySyncFailure(source.lastError, online = true).displayText(),
        )
        held != null -> held
        source.lastSyncAt != null -> catchupNote?.let {
            stringResource(R.string.settings_epg_sources_status_synced_with_catchup, it)
        } ?: stringResource(R.string.settings_epg_sources_status_synced)
        else -> stringResource(R.string.settings_epg_sources_not_synced)
    }
}

/** Re-sync (Cancel while syncing), Edit, the [orderActions] and Delete for one guide's panel. */
@Composable
private fun epgSourceActions(
    deleting: Boolean,
    syncState: EpgSyncState,
    orderActions: List<StageAction>,
    onResync: () -> Unit,
    onCancelSync: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
): List<StageAction> {
    // While the guide data is being deleted the actions go: the row is on its way out.
    if (deleting) return emptyList()
    return listOf(
        StageAction(
            OwnTVIcon.REFRESH,
            stringResource(if (syncState.isActive) R.string.common_cancel else R.string.settings_sources_resync),
            if (syncState.isActive) onCancelSync else onResync,
        ),
        StageAction(OwnTVIcon.PENCIL, stringResource(R.string.common_edit), onEdit),
    ) + orderActions + StageAction(OwnTVIcon.TRASH, stringResource(R.string.common_delete), onDelete, danger = true)
}
