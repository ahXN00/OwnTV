package tv.own.owntv.features.search

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.content.ContextCompat
import tv.own.owntv.R
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.ui.stage.StageSearchField
import tv.own.owntv.ui.stage.StageTool
import tv.own.owntv.ui.theme.mpx

/**
 * Search's field, with the voice-search microphone on its right where the device has a speech
 * recogniser. What the user says becomes the query, so it searches exactly as typing it would.
 * ▼ from either goes to [focusDown].
 */
@Composable
internal fun SearchFieldRow(
    query: String,
    onQueryChange: (String) -> Unit,
    fieldFocus: FocusRequester,
    focusDown: FocusRequester,
    modifier: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.mpx)) {
        StageSearchField(
            query = query,
            onQueryChange = onQueryChange,
            placeholder = stringResource(R.string.search_field_hint),
            modifier = Modifier
                .weight(1f)
                .focusRequester(fieldFocus)
                .focusProperties { down = focusDown },
        )
        VoiceSearchButton(onQuery = onQueryChange, modifier = Modifier.focusProperties { down = focusDown })
    }
}

/**
 * The 48-high microphone; absent when no recogniser answers, or once both ways have refused to start.
 * OwnTV listens itself when it may use the microphone (asking once), and shows [prompt] on the button
 * while it does; a second press stops. Otherwise it opens the recogniser's own screen.
 */
@Composable
private fun VoiceSearchButton(onQuery: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var hasService by remember(context) { mutableStateOf(VoiceSearch.hasRecognitionService(context)) }
    var hasScreen by remember(context) { mutableStateOf(VoiceSearch.isAvailable(context)) }
    var listening by remember { mutableStateOf(false) }
    val inApp = remember(context) { InAppVoiceSearch(context) }
    DisposableEffect(inApp) { onDispose { inApp.destroy() } }

    val label = stringResource(R.string.search_voice)
    val prompt = stringResource(R.string.search_voice_prompt)
    val language = LocalConfiguration.current.locales[0].toLanguageTag()

    val screenLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        VoiceSearch.spokenQuery(result.resultCode, matches)?.let(onQuery)
    }

    fun openScreen() {
        if (!hasScreen) return
        // Resolving is not a promise: the recogniser can be disabled between the check and OK.
        // The recogniser is a screen OwnTV opens itself, so it must not open picture-in-picture.
        try {
            tv.own.owntv.features.pip.startAsHandOff(VoiceSearch.intent(context, prompt, language)) { screenLauncher.launch(it) }
        } catch (_: ActivityNotFoundException) {
            hasScreen = false
        }
    }

    fun listenInApp() {
        listening = inApp.start(
            languageTag = language,
            onQuery = onQuery,
            onEnd = { listening = false },
            onCannotListen = { openScreen() },
        )
        if (!listening) {
            hasService = false
            openScreen()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) listenInApp() else openScreen()
    }

    if (!hasService && !hasScreen) return
    StageTool(
        text = if (listening) prompt else null,
        icon = OwnTVIcon.MIC,
        boxed = true,
        onClick = {
            when {
                listening -> {
                    inApp.stop()
                    listening = false
                }
                !hasService -> openScreen()
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED -> listenInApp()
                else -> permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        },
        modifier = modifier.semantics { contentDescription = label },
    )
}
