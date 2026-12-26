package tv.own.owntv.features.search

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import tv.own.owntv.R
import tv.own.owntv.ui.stage.StageSearchField

/** Search's field with its microphone. ▼ from either goes to [focusDown]. */
@Composable
internal fun SearchFieldRow(
    query: String,
    onQueryChange: (String) -> Unit,
    fieldFocus: FocusRequester,
    focusDown: FocusRequester,
    modifier: Modifier = Modifier,
) {
    StageSearchField(
        query = query,
        onQueryChange = onQueryChange,
        placeholder = stringResource(R.string.search_field_hint),
        modifier = modifier.focusProperties { down = focusDown },
        fieldModifier = Modifier.focusRequester(fieldFocus),
    )
}
