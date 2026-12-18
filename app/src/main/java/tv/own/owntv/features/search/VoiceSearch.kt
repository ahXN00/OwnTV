package tv.own.owntv.features.search

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * Voice search through the system's speech recogniser. OwnTV first listens itself through the recogniser
 * service ([InAppVoiceSearch], which needs the microphone permission), as SmartTube does; when that
 * permission is refused or the service cannot listen, it opens the recogniser's own screen
 * ([RecognizerIntent]) instead. Fire TV and many boxes ship no recogniser at all, so the microphone shows
 * only where one of the two answers.
 */
internal object VoiceSearch {

    /** Whether a speech recogniser service is installed, so OwnTV can listen without opening a screen. */
    fun hasRecognitionService(context: Context): Boolean = isAvailable {
        SpeechRecognizer.isRecognitionAvailable(context)
    }

    /**
     * Whether a [SpeechRecognizer] error means the service cannot listen at all, so the recogniser screen
     * should be tried instead. Hearing nothing, a timeout or a cancelled request are answers, not
     * failures: the user simply tries again.
     */
    fun serviceCannotListen(error: Int): Boolean = error in CannotListenErrors

    /**
     * The recogniser request: free-form speech, one best guess first, in the app's language. Where
     * several apps answer it, Android asks "Complete action using" on every press, and a box offers
     * no "Always"; the request then goes to the system's own default recogniser when that app is one
     * of them.
     */
    fun intent(context: Context, prompt: String, languageTag: String): Intent =
        request(prompt, languageTag).also { i -> preferredPackage(context, i)?.let(i::setPackage) }

    private fun request(prompt: String, languageTag: String): Intent =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, MAX_RESULTS)
            .putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)

    /** The default recogniser's app, when more than one app answers [intent] and it is one of them. */
    private fun preferredPackage(context: Context, intent: Intent): String? = try {
        val answering = context.packageManager.queryIntentActivities(intent, 0).map { it.activityInfo.packageName }.distinct()
        val default = Settings.Secure.getString(context.contentResolver, DEFAULT_RECOGNIZER)?.substringBefore('/')
        pick(answering, default)
    } catch (_: RuntimeException) {
        null
    }

    /** [default] when it is one of several [answering] apps; null leaves the choice to Android. */
    fun pick(answering: List<String>, default: String?): String? =
        default?.takeIf { answering.size > 1 && it in answering }

    /** Whether any installed app answers the recogniser intent. */
    fun isAvailable(context: Context): Boolean = isAvailable {
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).resolveActivity(context.packageManager) != null
    }

    /**
     * [resolves] asks the package manager. Some OEM builds throw from it instead of answering; that
     * counts as "no recogniser", so a broken box loses the button, never the screen.
     */
    fun isAvailable(resolves: () -> Boolean): Boolean =
        try {
            resolves()
        } catch (_: RuntimeException) {
            false
        }

    /**
     * The search text from the recogniser's answer: its first non-blank guess, trimmed and with runs of
     * spaces collapsed. Null when the user backed out, nothing was heard, or the answer was empty.
     */
    fun spokenQuery(resultCode: Int, matches: List<String?>?): String? {
        if (resultCode != Activity.RESULT_OK) return null
        return matches.orEmpty()
            .firstNotNullOfOrNull { it?.trim()?.replace(Whitespace, " ")?.takeIf(String::isNotEmpty) }
    }

    const val MAX_RESULTS = 5

    /**
     * ERROR_AUDIO (3), ERROR_INSUFFICIENT_PERMISSIONS (9), ERROR_SERVER_DISCONNECTED (11),
     * ERROR_LANGUAGE_NOT_SUPPORTED (12) and ERROR_LANGUAGE_UNAVAILABLE (13). Written as numbers because
     * the last three are API 31 constants and OwnTV runs from API 26.
     */
    private val CannotListenErrors = setOf(3, 9, 11, 12, 13)

    /** The system's chosen speech recogniser service, "package/class". */
    private const val DEFAULT_RECOGNIZER = "voice_recognition_service"
    private val Whitespace = Regex("\\s+")
}
