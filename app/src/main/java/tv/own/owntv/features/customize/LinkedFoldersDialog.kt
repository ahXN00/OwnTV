package tv.own.owntv.features.customize

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import tv.own.owntv.R
import tv.own.owntv.core.customize.FolderChoice
import tv.own.owntv.ui.stage.StagePopup
import tv.own.owntv.ui.stage.StagePopupCheck
import tv.own.owntv.ui.stage.StagePopupLabel
import tv.own.owntv.ui.stage.StagePopupOption
import tv.own.owntv.ui.stage.StageSearchField
import tv.own.owntv.ui.theme.mpx

/**
 * The provider folders the custom category [categoryName] follows: one row with a check per folder, under
 * its playlist's name when [playlistNames] has more than one, and a search field above, since a provider
 * can have hundreds. A press links or unlinks at once; Back closes.
 */
@Composable
internal fun LinkedFoldersDialog(
    categoryName: String,
    folders: List<FolderChoice>,
    playlistNames: Map<Long, String>,
    onToggle: (FolderChoice) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val searchFocus = remember { FocusRequester() }
    val shown = remember(folders, query) {
        folders.filter { it.name.contains(query.trim(), ignoreCase = true) }.groupBy { it.sourceId }
    }
    // The popup's own window must exist before it can take the focus from the row behind it.
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(80); runCatching { searchFocus.requestFocus() } }
    BackHandler { onDismiss() }
    StagePopup(
        onDismiss = onDismiss,
        title = stringResource(R.string.settings_linked_folders),
        body = stringResource(R.string.settings_linked_folders_description, categoryName),
        width = 880.mpx,
        scroll = false,
    ) {
        StageSearchField(
            query = query,
            onQueryChange = { query = it },
            placeholder = stringResource(R.string.common_search_hint),
            modifier = Modifier.fillMaxWidth(),
            fieldModifier = Modifier.focusRequester(searchFocus),
            height = 56.mpx,
            radius = 18.mpx,
        )
        Spacer(Modifier.height(14.mpx))
        LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(4.mpx)) {
            shown.forEach { (sourceId, group) ->
                if (playlistNames.size > 1) item(key = sourceId) { StagePopupLabel(playlistNames[sourceId].orEmpty()) }
                items(group, key = { it.key }) { folder ->
                    StagePopupOption(
                        title = folder.name,
                        onClick = { onToggle(folder) },
                        leading = { focused -> StagePopupCheck(folder.linked, focused) },
                    )
                }
            }
        }
    }
}
