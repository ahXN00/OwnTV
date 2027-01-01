package tv.own.owntv.features.home

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The titles and channels hidden from Home with a held OK, per profile, each with when it was hidden.
 * Home only: unlike Customize's hide, the item stays in its own section, in history and in favourites.
 * Keyed by the provider's identity ([tv.own.owntv.core.customize.CustomizeKeys]), which a re-sync keeps.
 */
class HomeHiddenStore(context: Context) {
    private val prefs = context.getSharedPreferences("owntv_home_hidden", Context.MODE_PRIVATE)
    private val _changes = MutableStateFlow(0)

    /** Ticks on every change, for a screen that shows how many are hidden. */
    val changes: StateFlow<Int> = _changes.asStateFlow()

    fun hidden(profileId: Long): Map<String, Long> = prefs.all.entries
        .filter { it.key.startsWith(prefix(profileId)) }
        .associate { it.key.removePrefix(prefix(profileId)) to (it.value as? Long ?: 0L) }

    fun hide(profileId: Long, key: String) = change { putLong(prefix(profileId) + key, System.currentTimeMillis()) }

    fun show(profileId: Long, keys: Collection<String>) = change { keys.forEach { remove(prefix(profileId) + it) } }

    private fun change(action: android.content.SharedPreferences.Editor.() -> Unit) {
        prefs.edit(action = action)
        _changes.value++
    }

    private fun prefix(profileId: Long) = "$profileId|"
}
