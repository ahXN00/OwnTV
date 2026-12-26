package tv.own.owntv.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import tv.own.owntv.core.i18n.HorizontalDirection
import tv.own.owntv.core.i18n.horizontalDirection

/**
 * Start arrow (◀ in LTR, ▶ in RTL) runs [action] and is consumed while [enabled] says so, before
 * the focused node sees it. For an element whose start direction goes somewhere a focus search
 * would not find, such as a section's categories.
 */
fun Modifier.onDpadLeft(enabled: () -> Boolean, action: () -> Unit): Modifier = composed {
    val layoutDirection = LocalLayoutDirection.current
    onPreviewKeyEvent { e ->
        e.type == KeyEventType.KeyDown &&
            e.key.horizontalDirection(layoutDirection) == HorizontalDirection.START &&
            enabled() &&
            run { action(); true }
    }
}
