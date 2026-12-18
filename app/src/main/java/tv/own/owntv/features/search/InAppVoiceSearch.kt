package tv.own.owntv.features.search

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * Voice search that listens inside OwnTV, through the system's speech recogniser *service*
 * ([SpeechRecognizer]), the way SmartTube and Leanback's search do. It needs the microphone permission,
 * but it opens no recogniser screen: on some TVs (TCL Android 12 among them) that screen records from the
 * built-in microphone while the remote's audio bridge takes the input over, and every request comes back
 * empty. The service path records through the same route the remote uses and works there.
 *
 * One instance per Search screen; call [destroy] when it leaves. Main thread only, as [SpeechRecognizer]
 * requires.
 */
internal class InAppVoiceSearch(private val context: Context) {

    private var recognizer: SpeechRecognizer? = null

    /**
     * Starts listening. [onQuery] gets the tidied first guess; [onEnd] runs once whatever happens;
     * [onCannotListen] runs (instead of [onQuery]) when the service refuses to work at all, so the caller
     * can fall back to the recogniser screen. Returns false when no recogniser could be created.
     */
    fun start(
        languageTag: String,
        onQuery: (String) -> Unit,
        onEnd: () -> Unit,
        onCannotListen: () -> Unit,
    ): Boolean {
        stop()
        val created = try {
            SpeechRecognizer.createSpeechRecognizer(context)
        } catch (_: RuntimeException) {
            null
        } ?: return false
        recognizer = created
        created.setRecognitionListener(object : RecognitionListener {
            private var finished = false

            private fun finish(block: () -> Unit) {
                if (finished) return
                finished = true
                block()
                onEnd()
            }

            override fun onResults(results: Bundle?) = finish {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                VoiceSearch.spokenQuery(android.app.Activity.RESULT_OK, matches)?.let(onQuery)
            }

            override fun onError(error: Int) = finish {
                if (VoiceSearch.serviceCannotListen(error)) onCannotListen()
            }

            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        return try {
            created.startListening(request(languageTag))
            true
        } catch (_: RuntimeException) {
            destroy()
            false
        }
    }

    /** Stops and releases the current recogniser, if any. Safe to call at any time. */
    fun stop() {
        recognizer?.let {
            try {
                it.cancel()
                it.destroy()
            } catch (_: RuntimeException) {
                // An OEM recogniser that died under us is already as stopped as it gets.
            }
        }
        recognizer = null
    }

    fun destroy() = stop()

    private fun request(languageTag: String): Intent =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, VoiceSearch.MAX_RESULTS)
            .putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
}
