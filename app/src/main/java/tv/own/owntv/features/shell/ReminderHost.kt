package tv.own.owntv.features.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import tv.own.owntv.core.reminder.ReminderManager
import tv.own.owntv.core.settings.SettingsRepository
import tv.own.owntv.features.categorylock.rememberDueReminder
import tv.own.owntv.features.epg.ReminderPrompt
import tv.own.owntv.features.epg.reminderEyebrow
import tv.own.owntv.features.profiles.PinOnScreen

/**
 * Programme reminders, on every screen: when one comes up, ask to switch, switch, or only say so (the
 * Programme reminders setting). In picture-in-picture, which has no remote, and over a PIN prompt, which
 * must not be covered, the reminder waits; it is still due afterwards while its programme is on.
 *
 * [onPromptClosed] runs once the question has gone, for the screen behind it to take focus back.
 */
@Composable
internal fun ReminderHost(
    activeProfileId: Long?,
    inPip: Boolean,
    onWatch: (channelId: Long) -> Unit,
    say: (String) -> Unit,
    onPromptClosed: () -> Unit,
) {
    val reminders = koinInject<ReminderManager>()
    val settings = koinInject<SettingsRepository>()
    // Null until read: acting on a default first would ask a user who chose "switch" or "only say so".
    val mode by settings.reminderMode.collectAsStateWithLifecycle(null)
    val due = rememberDueReminder(activeProfileId).takeUnless { inPip || PinOnScreen.shown }
    val scope = rememberCoroutineScope()
    val line = due?.let { listOf(it.title, reminderEyebrow(it)).joinToString(" · ") }

    LaunchedEffect(due?.id, mode) {
        val reminder = due ?: return@LaunchedEffect
        when (mode) {
            SettingsRepository.ReminderMode.SWITCH -> {
                onWatch(reminder.channelId)
                reminders.dismiss(reminder.id)
            }
            SettingsRepository.ReminderMode.NOTIFY -> {
                line?.let(say)
                reminders.dismiss(reminder.id)
            }
            SettingsRepository.ReminderMode.ASK, null -> Unit
        }
    }

    val asking = due != null && mode == SettingsRepository.ReminderMode.ASK
    if (due != null && asking) {
        ReminderPrompt(
            reminder = due,
            onWatch = { scope.launch { reminders.dismiss(due.id) }; onWatch(due.channelId) },
            onDismiss = { scope.launch { reminders.dismiss(due.id) } },
        )
    }
    var asked by remember { mutableStateOf(false) }
    LaunchedEffect(asking) {
        if (asking) { asked = true; return@LaunchedEffect }
        if (!asked) return@LaunchedEffect
        asked = false
        delay(PROMPT_CLOSE_MS) // the prompt is a window of its own; it has to be gone first
        onPromptClosed()
    }
}

private const val PROMPT_CLOSE_MS = 60L
