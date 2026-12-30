package tv.own.owntv.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.koinInject
import tv.own.owntv.core.recording.RecordingActivityTracker
import tv.own.owntv.core.recording.RecordingManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * What the player's failure screen should offer when a **recording** is why the picture stopped.
 *
 * Null means this is an ordinary failure and the screen keeps its single Retry. Non-null means the
 * user is being offered the swap, and [stopAndRetry] is the act behind the first button.
 */
class RecordingConflict internal constructor(
    private val onStopAndRetry: (retry: () -> Unit) -> Unit,
) {
    /** [retry] runs once every recording has let go of its connection. */
    fun stopAndRetry(retry: () -> Unit) = onStopAndRetry(retry)
}

/**
 * Decide whether this failure is the recording conflict: **something is recording, and the playback
 * error is the provider refusing a second stream**.
 *
 * Both halves are required, and the second is what stops the swap being offered for every failure
 * that happens to coincide with a recording. The app knows the user pressed record, so it can
 * attribute the refusal instead of showing a generic reconnect spinner — but only when the refusal
 * really is a session limit.
 */
@Composable
fun rememberRecordingConflict(error: PlaybackFailure?): RecordingConflict? {
    val tracker: RecordingActivityTracker = koinInject()
    val manager: RecordingManager = koinInject()
    val active by tracker.active.collectAsStateWithLifecycle()
    if (active.isEmpty() || error == null) return null
    if (!error.mayConflictWithRecording()) return null

    val scope = remember { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
    val ids = active.keys.toList()
    return remember(ids) {
        RecordingConflict { retry ->
            // Stop every running recording, not merely the first: the user asked to watch, and
            // leaving a second one holding the connection would fail again for the same reason.
            scope.launch {
                manager.stopForPlayback(ids)
                retry()
            }
        }
    }
}
