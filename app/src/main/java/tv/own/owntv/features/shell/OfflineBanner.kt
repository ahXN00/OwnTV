package tv.own.owntv.features.shell

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import kotlinx.coroutines.flow.map
import org.koin.compose.koinInject
import tv.own.owntv.R
import tv.own.owntv.ui.stage.stageGlass

/**
 * A thin bar shown above the browse UI when the device loses internet. With a Jellyfin playlist it
 * adds that the home server still plays: it is reached over the home network, not the internet.
 */
@Composable
internal fun OfflineBanner() {
    val settings = koinInject<tv.own.owntv.core.settings.SettingsRepository>()
    val sources = koinInject<tv.own.owntv.core.database.dao.SourceDao>()
    val profileId by settings.activeProfileId.collectAsStateWithLifecycle(-1L)
    val homeServer by remember(profileId) {
        sources.observeForProfile(profileId).map { list -> list.any { it.type == tv.own.owntv.core.model.SourceType.JELLYFIN } }
    }.collectAsStateWithLifecycle(false)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .stageGlass(0.dp, overContent = true)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.content_offline_banner),
            style = tv.own.owntv.ui.theme.stageText(25, 600),
            color = tv.own.owntv.ui.theme.StageColors.Text,
        )
        if (homeServer) {
            Text(
                stringResource(R.string.content_offline_banner_home_server),
                style = tv.own.owntv.ui.theme.stageText(20, 500),
                color = tv.own.owntv.ui.theme.StageColors.Muted,
            )
        }
    }
}
