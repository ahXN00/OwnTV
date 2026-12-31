package tv.own.owntv.ui.components

import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester
import kotlinx.coroutines.delay

/**
 * Requests [focus] with retries: dialog-window content composes a frame or two after the calling
 * effect starts, so a one-shot requestFocus can fire before the target row exists and silently fail.
 */
internal suspend fun requestFocusRetrying(focus: FocusRequester) {
    repeat(10) {
        withFrameNanos {}
        if (runCatching { focus.requestFocus() }.getOrDefault(false)) return
        delay(50)
    }
}
