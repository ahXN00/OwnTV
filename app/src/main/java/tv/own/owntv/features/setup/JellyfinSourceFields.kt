package tv.own.owntv.features.setup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.tv.material3.Text
import org.koin.compose.koinInject
import tv.own.owntv.core.R
import tv.own.owntv.core.database.entity.SourceEntity
import tv.own.owntv.core.jellyfin.JellyfinClient
import tv.own.owntv.core.jellyfin.JellyfinSignIn
import tv.own.owntv.features.settings.StageFieldRow
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.ui.stage.StageButton
import tv.own.owntv.ui.theme.StageColors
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
    if (connection != null) {
        Text(stringResource(R.string.jellyfin_libraries), color = StageColors.Text, style = stageText(24, 700))
        val libraries = connection.libraries.joinToString("\n") { it.name }
        Text(libraries.ifEmpty { stringResource(R.string.jellyfin_no_libraries) }, color = StageColors.Text, style = stageText(20, 500))
        val action = if (existing == null) R.string.setup_start_import else R.string.setup_update_source_save
        StageButton(stringResource(action), onClick = { onAdd(name, connection) })
        return
    }
    if (signIn.pending) {
        val code = signIn.code
        if (code != null) {
            Text(code, color = StageColors.Text, style = stageText(48, 800))
            Text(stringResource(R.string.jellyfin_quick_connect_help), color = StageColors.Text, style = stageText(20, 500))
        } else {
            Text(stringResource(R.string.settings_connecting), color = StageColors.Text, style = stageText(20, 500))
        }
        StageButton(stringResource(R.string.common_cancel), onClick = signIn::cancel)
        return
    }
    StageFieldRow(OwnTVIcon.PENCIL, stringResource(R.string.setup_source_name_optional), name, onName)
    if (existing != null && onRename != null) {
        StageButton(stringResource(R.string.setup_update_source_save), onClick = { onRename(name) })
    }
    if (existing?.password != null) return
    if (existing == null) {
        StageFieldRow(OwnTVIcon.PENCIL, stringResource(R.string.setup_server_url), address, onAddress, keyboardType = KeyboardType.Uri)
    }
    StageFieldRow(OwnTVIcon.PENCIL, stringResource(R.string.setup_username), user, { user = it })
    StageFieldRow(OwnTVIcon.PENCIL, stringResource(R.string.setup_password), password, { password = it }, password = true)
    if (address.isNotBlank()) {
        if (user.isNotBlank()) {
            StageButton(stringResource(R.string.jellyfin_sign_in), onClick = {
                signIn.start(address, user, password, quickConnect = false, existingUser = existing?.username)
                password = ""
            })
        }
        StageButton(stringResource(R.string.jellyfin_quick_connect), onClick = {
            signIn.start(address, "", "", quickConnect = true, existingUser = existing?.username)
        })
    }
    signIn.failure?.let { Text(stringResource(it), color = StageColors.Text, style = stageText(20, 500)) }
}
