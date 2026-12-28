package tv.own.owntv.features.update

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import tv.own.owntv.R
import tv.own.owntv.core.goback.GoBackManager
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.ui.components.OwnTVSpinner
import tv.own.owntv.ui.stage.StageButton
import tv.own.owntv.ui.stage.StagePopup
import tv.own.owntv.ui.theme.StageColors
import tv.own.owntv.ui.theme.mpx
import tv.own.owntv.ui.theme.mpxSp
import tv.own.owntv.ui.theme.stageText

/** "Go back to the previous version" on the About page: [GoBackManager]'s states in the update dialog's shape. */
@Composable
internal fun GoBackDialog(manager: GoBackManager, offer: GoBackManager.Offer, onDismiss: () -> Unit) {
    val state by manager.state.collectAsStateWithLifecycle()
    val focus = remember { FocusRequester() }
    val possible = offer == GoBackManager.Offer.POSSIBLE
    val busy = possible && when (state) {
        GoBackManager.State.Idle, GoBackManager.State.Looking, is GoBackManager.State.Downloading, GoBackManager.State.Saving -> true
        else -> false
    }
    LaunchedEffect(Unit) { if (possible) manager.look() }
    DisposableEffect(Unit) { onDispose { manager.reset() } }
    LaunchedEffect(busy) { if (!busy) runCatching { focus.requestFocus() } }

    StagePopup(
        onDismiss = onDismiss,
        title = stringResource(R.string.goback_title),
        width = 900.mpx,
        buttons = if (busy) null else ({
            val s = state
            val (label, action) = when {
                !possible -> null to {}
                s is GoBackManager.State.Found -> stringResource(R.string.goback_button) to { manager.goBack() }
                s is GoBackManager.State.NotSaved || s is GoBackManager.State.Failed -> stringResource(R.string.update_try_again) to { manager.look() }
                else -> null to {}
            }
            StageButton(
                stringResource(if (s is GoBackManager.State.Found) R.string.common_cancel else R.string.settings_close),
                onClick = onDismiss, height = 56.mpx, textSize = 19, tinted = label == null,
                modifier = if (label == null) Modifier.focusRequester(focus) else Modifier,
            )
            if (label != null) {
                StageButton(
                    label, onClick = action, icon = if (s is GoBackManager.State.Found) OwnTVIcon.HISTORY else null,
                    height = 56.mpx, textSize = 19, tinted = true, modifier = Modifier.focusRequester(focus),
                )
            }
        }),
    ) {
        val body = stageText(18, 400).copy(lineHeight = (18 * 1.45f).mpxSp)
        val text = if (!possible) stringResource(R.string.goback_no_room) else when (val s = state) {
            GoBackManager.State.Idle, GoBackManager.State.Looking -> stringResource(R.string.goback_looking)
            GoBackManager.State.NotOffered -> stringResource(R.string.goback_not_offered)
            is GoBackManager.State.Found -> stringResource(R.string.goback_body, s.version)
            is GoBackManager.State.Downloading -> stringResource(R.string.goback_downloading, s.percent)
            GoBackManager.State.Saving -> stringResource(R.string.goback_saving)
            is GoBackManager.State.NotSaved -> stringResource(R.string.goback_not_saved)
            is GoBackManager.State.Failed -> updateFailureText(s.failure)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (busy) {
                OwnTVSpinner(sizeDp = 28)
                Spacer(Modifier.width(16.mpx))
            }
            Text(text, style = body, color = StageColors.Muted)
        }
    }
}
