package tv.own.owntv.features.search

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * The one recogniser that may be listening. Its last answer ends it and lets it go at once; an answer that
 * arrives after it was stopped, or after a newer one took its place, is dropped.
 */
internal class ListeningSession<R : Any>(private val release: (R) -> Unit) {
    private var open: R? = null

    fun begin(recognizer: R) {
        end()
        open = recognizer
    }

    fun end() {
        val ended = open ?: return
        open = null
        release(ended)
    }

    /** [recognizer]'s final answer: released first, then [answer] runs. */
    fun finish(recognizer: R, answer: () -> Unit) {
        if (open !== recognizer) return
        end()
        answer()
    }
}

/**
 * Voice search that listens inside OwnTV, through the system's speech recogniser *service*. It needs the
 * microphone permission, but it opens no recogniser screen: on some TVs (TCL Android 12 among them) that
 * screen records from the built-in microphone while the remote's audio bridge takes the input over, and
 * every request comes back empty. The service records through the route the remote uses.
 *
 * Main thread only, as [SpeechRecognizer] requires. Call [stop] when the search field leaves.
 */
internal class InAppVoiceSearch(private val context: Context) {

    private val audio = context.getSystemService(AudioManager::class.java)

    // Held while listening, so whatever is playing (a preview, the mini player, another app) turns itself
    // down as it does for any other short interruption and is not heard as part of the search.
    private val quiet = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build(),
        )
        .build()

    private val session = ListeningSession<SpeechRecognizer> { recognizer ->
        // A recogniser service that died under us is already as stopped as it gets.
        runCatching { recognizer.cancel() }
        runCatching { recognizer.destroy() }
        runCatching { audio?.abandonAudioFocusRequest(quiet) }
    }

    /**
     * Starts listening. When it is over [onEnd] runs once, then [onQuery] with the tidied first guess, or
     * [onCannotListen] when the service refuses to work at all, so the caller can open the recogniser
     * screen instead. False when no recogniser could be started; nothing is called then.
     */
    fun start(languageTag: String, onEnd: () -> Unit, onQuery: (String) -> Unit, onCannotListen: () -> Unit): Boolean {
        val recognizer = runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull() ?: return false
        session.begin(recognizer)
        return runCatching {
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onResults(results: Bundle?) = session.finish(recognizer) {
                    onEnd()
                    VoiceSearch.spokenQuery(Activity.RESULT_OK, results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION))?.let(onQuery)
                }

                override fun onError(error: Int) = session.finish(recognizer) {
                    onEnd()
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
            runCatching { audio?.requestAudioFocus(quiet) }
            recognizer.startListening(
                VoiceSearch.request(languageTag).putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName),
            )
        }.onFailure { session.end() }.isSuccess
    }

    /** Stops listening and lets the recogniser go. Safe to call at any time. */
    fun stop() = session.end()
}
