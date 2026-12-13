package tv.own.owntv.features.setup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.tv.material3.Text
import org.koin.compose.koinInject
import tv.own.owntv.core.R
import tv.own.owntv.core.database.entity.SourceEntity
import tv.own.owntv.core.jellyfin.JellyfinClient
import tv.own.owntv.core.jellyfin.JellyfinSignIn
import tv.own.owntv.features.settings.SettingHelp
import tv.own.owntv.features.settings.StageFieldRow
import tv.own.owntv.features.settings.StageSettingRow
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.ui.theme.StageColors
import tv.own.owntv.ui.theme.mpx
import tv.own.owntv.ui.theme.stageText

@Composable
internal fun JellyfinSourceFields(
    name: String,
    onName: (String) -> Unit,
    address: String,
    onAddress: (String) -> Unit,
    existing: SourceEntity?,
    onAdd: (String, JellyfinClient.Connection) -> Unit,
    onRename: ((String) -> Unit)?,
    initialUser: String = String(),
    initialPassword: String = String(),
) {
    val client = koinInject<JellyfinClient>()
    val scope = rememberCoroutineScope()
    val signIn = remember(client, scope) { JellyfinSignIn(client, scope) }
    var user by remember(initialUser) { mutableStateOf(initialUser) }
    var password by remember(initialPassword) { mutableStateOf(initialPassword) }
    val connection = signIn.connection
    // Signing in removes the focused button; without this, focus falls to the rail. Each
    // change of step hands it to that step's main button instead (not on first show).
    val step = when {
        connection != null -> 2
        signIn.pending -> 1
        else -> 0
    }
    val primary = remember { FocusRequester() }
    var shownStep by remember { mutableIntStateOf(step) }
    LaunchedEffect(step) {
        if (step == shownStep) return@LaunchedEffect
        shownStep = step
        kotlinx.coroutines.delay(60)
        runCatching { primary.requestFocus() }
    }
    val primaryModifier = Modifier.focusRequester(primary)
    val fieldHelp = stringResource(R.string.settings_form_field_help)
    @Composable
    fun action(icon: OwnTVIcon, title: String, desc: String?, modifier: Modifier = Modifier, onClick: () -> Unit) =
        StageSettingRow(icon, title, desc, value = null, onClick = onClick, modifier = modifier, help = SettingHelp(title, desc ?: title))
    @Composable
    fun field(icon: OwnTVIcon, title: String, value: String, onChange: (String) -> Unit, password: Boolean = false, uri: Boolean = false) =
        StageFieldRow(icon, title, value, onChange, help = SettingHelp(title, fieldHelp), password = password,
            keyboardType = if (uri) KeyboardType.Uri else KeyboardType.Text)
    if (connection != null) {
        // The libraries found are the line under the import row, so the step stays one aligned row.
        val libraries = connection.libraries.joinToString(", ") { it.name }.ifEmpty { stringResource(R.string.jellyfin_no_libraries) }
        val label = stringResource(if (existing == null) R.string.setup_start_import else R.string.setup_update_source_save)
        action(OwnTVIcon.DOWNLOADS, label, libraries, primaryModifier) { onAdd(name, connection) }
        return
    }
    if (signIn.pending) {
        val code = signIn.code
        if (code != null) {
            Text(code, color = StageColors.Text, style = stageText(48, 800), modifier = Modifier.padding(start = TEXT_INSET))
        }
        val status = stringResource(if (code != null) R.string.jellyfin_quick_connect_help else R.string.settings_connecting)
        action(OwnTVIcon.CLOSE, stringResource(R.string.common_cancel), status, primaryModifier, signIn::cancel)
        return
    }
    field(OwnTVIcon.PENCIL, stringResource(R.string.setup_source_name_optional), name, onName)
    if (existing != null && onRename != null) {
        action(OwnTVIcon.CHECK, stringResource(R.string.setup_update_source_save), null) { onRename(name) }
    }
    if (existing?.password != null) return
    if (existing == null) {
        field(OwnTVIcon.NETWORK, stringResource(R.string.setup_server_url), address, onAddress, uri = true)
    }
    field(OwnTVIcon.PERSON, stringResource(R.string.setup_username), user, { user = it })
    field(OwnTVIcon.LOCK, stringResource(R.string.setup_password), password, { password = it }, password = true)
    val failure = signIn.failure?.let { stringResource(it) }
    if (address.isNotBlank()) {
        if (user.isNotBlank()) {
            action(OwnTVIcon.PERSON, stringResource(R.string.jellyfin_sign_in), failure, primaryModifier) {
                signIn.start(address, user, password, quickConnect = false, existingUser = existing?.username)
                password = ""
            }
        }
        action(OwnTVIcon.PHONE, stringResource(R.string.jellyfin_quick_connect), failure.takeIf { user.isBlank() },
            if (user.isBlank()) primaryModifier else Modifier) {
            signIn.start(address, "", "", quickConnect = true, existingUser = existing?.username)
        }
    }
}

/** Where a row's title starts (22 padding, 24 icon, 18 gap), for text that stands between rows. */
private val TEXT_INSET = 64.mpx
