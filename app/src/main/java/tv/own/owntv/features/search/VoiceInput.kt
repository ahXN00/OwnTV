package tv.own.owntv.features.search

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import tv.own.owntv.R
import tv.own.owntv.features.pip.startAsHandOff

/** A search field's microphone: whether it is listening now, and what pressing it does. */
internal class VoiceInput(val listening: Boolean, val press: () -> Unit, val stop: () -> Unit)

/**
 * The microphone of a search field; what is heard goes to [onQuery]. Null where this device cannot listen,
 * or once every way of listening has failed.
 *
 * OwnTV listens itself when it may use the microphone, and a second press stops it. The permission is asked
 * for on the first press only; once refused, the recogniser's own screen opens instead.
 */
@Composable
internal fun rememberVoiceInput(onQuery: (String) -> Unit): VoiceInput? {
    val context = LocalContext.current
    VoiceWays.look(context)
    if (!VoiceWays.service && !VoiceWays.screen) return null

    val query by rememberUpdatedState(onQuery)
    var listening by remember { mutableStateOf(false) }
    val inApp = remember(context) { InAppVoiceSearch(context) }
    val stop = { inApp.stop(); listening = false }
    DisposableEffect(inApp) { onDispose { inApp.stop() } }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { stop() }

    val prompt = stringResource(R.string.search_voice_prompt)
    val language = LocalConfiguration.current.locales[0].toLanguageTag()
    val screenLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        VoiceSearch.spokenQuery(result.resultCode, result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS))?.let { query(it) }
    }

    fun openScreen() {
        if (!VoiceWays.screen) return
        // Resolving is not a promise: the recogniser can be disabled between the check and OK.
        // The recogniser is a screen OwnTV opens itself, so it must not open picture-in-picture.
        try {
            startAsHandOff(VoiceSearch.intent(context, prompt, language)) { screenLauncher.launch(it) }
        } catch (_: ActivityNotFoundException) {
            VoiceWays.screen = false
        }
    }

    fun listen() {
        listening = inApp.start(language, onEnd = { listening = false }, onQuery = { query(it) }, onCannotListen = { openScreen() })
        if (!listening) {
            VoiceWays.service = false
            openScreen()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) listen()
        else {
            // Refused: from here on only the recogniser's own screen is left, where there is one.
            VoiceWays.service = false
            openScreen()
        }
    }

    fun press() {
        when {
            listening -> stop()
            !VoiceWays.service -> openScreen()
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED -> listen()
            // Android's "explain why" flag is set exactly after a refusal: do not ask again.
            VoiceWays.screen && context.activity()?.let { ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.RECORD_AUDIO) } == true -> openScreen()
            // Android's question covers OwnTV like a screen of another app; it is not the user leaving.
            else -> startAsHandOff(Intent()) { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
        }
    }
    return VoiceInput(listening, ::press, stop)
}

/**
 * The two ways this device can listen: the recogniser service inside OwnTV, or the recogniser's own screen.
 * Looked up once per run, because it asks other processes and many lists open with a search field. A way
 * that fails is switched off for every field.
 */
private object VoiceWays {
    var service by mutableStateOf(false)
    var screen by mutableStateOf(false)
    private var looked = false

    fun look(context: Context) {
        if (looked) return
        looked = true
        if (!VoiceSearch.isAvailable { VoiceSearch.hasMicrophone(context) }) return
        service = VoiceSearch.hasRecognitionService(context)
        screen = VoiceSearch.isAvailable(context)
    }
}

private tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}
