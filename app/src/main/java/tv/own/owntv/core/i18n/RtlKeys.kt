package tv.own.owntv.core.i18n

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.unit.LayoutDirection

enum class HorizontalDirection {
    START,
    END,
}

fun Key.horizontalDirection(
    layoutDirection: LayoutDirection,
): HorizontalDirection? =
    when (this) {
        Key.DirectionLeft ->
            if (layoutDirection == LayoutDirection.Ltr) {
                HorizontalDirection.START
            } else {
                HorizontalDirection.END
            }

        Key.DirectionRight ->
            if (layoutDirection == LayoutDirection.Ltr) {
                HorizontalDirection.END
            } else {
                HorizontalDirection.START
            }

        else -> null
    }

/** What this key does to a stepper drawn in [layoutDirection]: -1 towards its "−", 1 towards its "+", 0 for other keys. */
fun Key.stepDirection(layoutDirection: LayoutDirection): Int = when (horizontalDirection(layoutDirection)) {
    HorizontalDirection.START -> -1
    HorizontalDirection.END -> 1
    null -> 0
}

/** The arrow key that points this way in [layoutDirection], as key hints draw it. */
fun HorizontalDirection.arrow(layoutDirection: LayoutDirection): String =
    if ((this == HorizontalDirection.START) == (layoutDirection == LayoutDirection.Ltr)) "◀" else "▶"
