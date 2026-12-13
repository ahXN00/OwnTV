package tv.own.owntv.features.setup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import tv.own.owntv.core.R
import tv.own.owntv.core.download.DownloadDestination
import tv.own.owntv.features.settings.SettingHelp
import tv.own.owntv.features.settings.SettingValue
import tv.own.owntv.features.settings.StageFieldRow
import tv.own.owntv.features.settings.StageSettingRow
import tv.own.owntv.ui.components.OwnTVIcon

/**
 * A WebDAV or SMB server in Add source: the same profile Downloads › Download servers keeps, tested
 * and saved without becoming the download folder. Read only starts on, so a library is never written to
 * unless the switch is turned off.
 */
@Composable
internal fun ServerSourceFields(
    smb: Boolean,
    name: String,
    onName: (String) -> Unit,
    address: String,
    onAddress: (String) -> Unit,
    user: String,
    onUser: (String) -> Unit,
    password: String,
    onPassword: (String) -> Unit,
    readOnly: Boolean,
    onReadOnly: (Boolean) -> Unit,
    onSaved: () -> Unit,
) {
    val destination = koinInject<DownloadDestination>()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<DownloadDestination.Message?>(null) }
    fun submit(save: Boolean) {
        if (busy || address.isBlank()) return
        busy = true
        message = null
        scope.launch {
            val answer = destination.submit(name, address, user, password, readOnly, save)
            busy = false
            if (answer == null) onSaved() else message = answer
        }
    }
    val nameTitle = stringResource(R.string.setup_source_name_optional)
    StageFieldRow(OwnTVIcon.PENCIL, nameTitle, name, onName, help = SettingHelp(nameTitle, stringResource(R.string.settings_form_field_help)))
    val addressTitle = stringResource(R.string.setup_server_url)
    val addressHelp = listOfNotNull(
        stringResource(R.string.server_protocol_examples),
        stringResource(R.string.setup_smb_help).takeIf { smb },
    ).joinToString("\n\n")
    StageFieldRow(
        OwnTVIcon.NETWORK, addressTitle, address, onAddress, help = SettingHelp(addressTitle, addressHelp),
        placeholder = if (smb) SMB_EXAMPLE else WEBDAV_EXAMPLE, keyboardType = KeyboardType.Uri,
    )
    val userTitle = stringResource(R.string.setup_username)
    StageFieldRow(OwnTVIcon.PERSON, userTitle, user, onUser, help = SettingHelp(userTitle, stringResource(R.string.settings_form_field_help)))
    val passwordTitle = stringResource(R.string.setup_password)
    StageFieldRow(OwnTVIcon.LOCK, passwordTitle, password, onPassword, password = true,
        help = SettingHelp(passwordTitle, stringResource(R.string.settings_form_field_help)))
    val readOnlyTitle = stringResource(R.string.server_read_only)
    val readOnlyHelp = stringResource(R.string.server_read_only_help)
    StageSettingRow(
        icon = OwnTVIcon.EYE_OFF,
        title = readOnlyTitle,
        desc = readOnlyHelp,
        value = SettingValue.Switch(readOnly),
        onClick = { onReadOnly(!readOnly) },
        help = SettingHelp(readOnlyTitle, readOnlyHelp),
    )
    // The test's answer, or the plain-http warning, under Test connection: every line on this form is a row.
    val status = when {
        busy -> stringResource(R.string.settings_connecting)
        message != null -> stringResource(message!!.text)
        destination.plainHttpCredentials(address, user) -> stringResource(R.string.download_server_plain_http)
        else -> null
    }
    val testTitle = stringResource(R.string.setup_test_connection)
    StageSettingRow(
        icon = OwnTVIcon.INFO,
        title = testTitle,
        desc = status,
        value = null,
        onClick = { submit(save = false) },
        enabled = address.isNotBlank(),
        help = SettingHelp(testTitle, status ?: testTitle),
    )
    val saveTitle = stringResource(R.string.common_save)
    StageSettingRow(
        icon = OwnTVIcon.CHECK,
        title = saveTitle,
        desc = null,
        value = null,
        onClick = { submit(save = true) },
        enabled = address.isNotBlank(),
        help = SettingHelp(saveTitle, readOnlyHelp),
    )
}

/** Address placeholders: examples of a format, the same in every language. */
private const val WEBDAV_EXAMPLE = "https://server/dav"
private const val SMB_EXAMPLE = "smb://192.168.1.10/share"
