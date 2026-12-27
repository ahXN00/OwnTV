package tv.own.owntv.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import tv.own.owntv.R

/**
 * What the HUD needs to say how far a live channel is behind and to bring it back: [behindLiveMs] is the
 * player's own measured delay (null = at the live edge, or unknown), [leaveRewind] ends a rewind into the
 * archive or the saved copy, [jump] moves the playing stream to its live edge.
 */
class HudGoLive(
    val behindLiveMs: Flow<Long?>,
    val leaveRewind: () -> Unit,
    val jump: () -> Unit,
)

/** The measured delay. Asked only while this is composed, which is while the controls are on screen; a new
 *  [goLive] starts from "unknown" again. */
@Composable
internal fun collectBehindLive(goLive: HudGoLive?): State<Long?> = key(goLive) {
    (goLive?.behindLiveMs ?: emptyFlow()).collectAsStateWithLifecycle(null)
}

/** The state at the end of the live bar: the rewind's own counter while rewound, "12s behind live" when the
 *  stream itself fell behind, else LIVE. Never two of them. */
@Composable
internal fun LiveDelayBadge(rewindOffsetSec: Int?, behindLiveMs: State<Long?>) {
    val behind = behindLiveMs.value
    if (rewindOffsetSec != null || behind == null) {
        LiveStateBadge(rewindOffsetSec)
        return
    }
    val sec = (behind / 1000).toInt()
    Text(
        stringResource(
            R.string.player_behind_live,
            if (sec < 60) stringResource(R.string.settings_live_buffer_seconds, sec) else mmss(sec),
        ),
        style = tv.own.owntv.ui.theme.stageText(20, 700).copy(textDirection = TextDirection.Content),
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .background(Color(0xFFE8A33D).copy(alpha = 0.85f), RoundedCornerShape(7.dp))
            .padding(horizontal = 9.dp, vertical = 3.dp),
    )
}

/**
 * "Go live" while there is something to go back to. It disappears by itself once the picture is live again:
 * if it holds the remote then, focus first moves to [neighbour], the button beside it, and only then does
 * it leave the bar, so focus is never lost.
 */
@Composable
internal fun GoLiveButton(goLive: HudGoLive, rewindOffsetSec: Int?, behindLiveMs: State<Long?>, neighbour: FocusRequester) {
    val rewound = (rewindOffsetSec ?: 0) > 1
    // Only whether it is behind, so the counting seconds do not redraw the button.
    val behind by remember(behindLiveMs) { derivedStateOf { behindLiveMs.value != null } }
    val needed = rewound || (rewindOffsetSec == null && behind)
    var drawn by remember { mutableStateOf(needed) }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(needed) {
        if (!needed && focused) runCatching { neighbour.requestFocus() }
        drawn = needed
    }
    GoLivePill(enabled = needed || drawn, modifier = Modifier.onFocusChanged { focused = it.hasFocus }) {
        if (rewound) goLive.leaveRewind() else goLive.jump()
    }
}
