package tv.own.owntv.features.sports

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.tv.material3.Text
import tv.own.owntv.R
import tv.own.owntv.core.sports.CustomLeagueCodec
import tv.own.owntv.core.sports.SportsConfig
import tv.own.owntv.core.sports.model.League
import tv.own.owntv.core.sports.model.LeagueFeed
import tv.own.owntv.core.sports.model.Sport
import tv.own.owntv.features.settings.SettingValue
import tv.own.owntv.features.settings.StageFieldRow
import tv.own.owntv.features.settings.StageFullPage
import tv.own.owntv.features.settings.StageSettingRow
import tv.own.owntv.features.settings.StageSettingsHeading
import tv.own.owntv.features.settings.StageSettingsNote
import tv.own.owntv.features.settings.settingHelp
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.ui.stage.StageButton
import tv.own.owntv.ui.stage.StageConfirm
import tv.own.owntv.ui.stage.StagePopup
import tv.own.owntv.ui.theme.StageColors
import tv.own.owntv.ui.theme.mpx
import tv.own.owntv.ui.theme.stageText

/** Result banner on the custom leagues page: imported [count] leagues, or [failed]. */
private data class CustomNotice(val count: Int, val failed: Boolean)

/**
 * Settings → Sports → Custom leagues: the profile's own league definitions (including overrides of
 * built-in ones), with add/edit/delete and JSON catalogue import/export. Custom leagues live in
 * SportsConfig, so they follow the profile into backups and local sync; core's SportsCatalog resolves
 * them for scores, calendar, tables, reminders and guide/channel matching.
 */
@Composable
internal fun CustomLeaguesScreen(
    vm: SportsSettingsViewModel,
    c: SportsConfig,
    sportsTitle: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    rowsFocus: FocusRequester,
) {
    var editing by remember { mutableStateOf<League?>(null) }
    var adding by remember { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<CustomNotice?>(null) }
    var confirmDelete by remember { mutableStateOf<League?>(null) }
    val settings = stringResource(R.string.common_nav_settings)
    val title = stringResource(R.string.sports_custom_leagues)

    if (adding || editing != null) {
        val initial = editing
        LeagueForm(
            vm = vm,
            initial = initial,
            parents = listOf(settings, sportsTitle, title),
            onDone = { adding = false; editing = null },
            modifier = modifier,
            onDeleteRequest = { confirmDelete = it },
        )
    } else {
        val sep = stringResource(R.string.content_epg_bits_separator)
        StageFullPage(
            parents = listOf(settings, sportsTitle),
            title = title,
            count = c.customLeagues.size.takeIf { it > 0 }?.toString().orEmpty(),
            onBack = onBack,
            modifier = modifier,
            rowsFocus = rowsFocus,
        ) {
            notice?.let { n ->
                val failed = stringResource(R.string.sports_custom_leagues_import_failed)
                StageSettingsNote(
                    if (n.failed) failed else pluralStringResource(R.plurals.sports_custom_leagues_import_ok, n.count, n.count),
                    null,
                )
            }
            StageSettingsHeading(stringResource(R.string.sports_custom_leagues), c.customLeagues.size, first = true)
            StageSettingRow(
                icon = OwnTVIcon.ADD,
                title = stringResource(R.string.sports_custom_leagues_add),
                desc = null,
                value = SettingValue.Action(stringResource(R.string.common_create)),
                onClick = { adding = true },
                help = settingHelp(null, stringResource(R.string.sports_custom_leagues_add), stringResource(R.string.sports_custom_leagues_description), null, pinnable = false),
            )
            if (c.customLeagues.isEmpty()) {
                StageSettingsNote(stringResource(R.string.sports_custom_leagues_empty), null)
            } else {
                c.customLeagues.forEach { l ->
                    val desc = listOfNotNull(
                        sportLabel(l.sport),
                        l.country,
                        feedLabel(l.feed),
                    ).joinToString(sep)
                    StageSettingRow(
                        icon = OwnTVIcon.SPORTS,
                        title = l.name,
                        desc = desc,
                        value = SettingValue.Opens(stringResource(R.string.common_edit)),
                        onClick = { editing = l },
                        help = settingHelp(null, l.name, desc, SettingValue.Opens(stringResource(R.string.common_edit)), pinnable = false),
                    )
                }
            }
            StageSettingsHeading(stringResource(R.string.sports_settings_data), null)
            StageSettingRow(
                icon = OwnTVIcon.DOWNLOADS,
                title = stringResource(R.string.sports_custom_leagues_import),
                desc = stringResource(R.string.sports_custom_leagues_import_prompt),
                value = SettingValue.Opens(null),
                onClick = { importing = true },
                help = settingHelp(null, stringResource(R.string.sports_custom_leagues_import), stringResource(R.string.sports_custom_leagues_import_prompt), null, pinnable = false),
            )
            StageSettingRow(
                icon = OwnTVIcon.SHARE,
                title = stringResource(R.string.sports_custom_leagues_export),
                desc = stringResource(R.string.sports_custom_leagues_export_prompt),
                value = SettingValue.Opens(null),
                onClick = { exporting = true },
                help = settingHelp(null, stringResource(R.string.sports_custom_leagues_export), stringResource(R.string.sports_custom_leagues_export_prompt), null, pinnable = false),
            )
        }
    }

    if (importing) {
        ImportCatalogPopup(
            onDismiss = { importing = false },
            onImport = { raw ->
                val result = vm.importCustomLeagues(raw)
                notice = result.fold({ CustomNotice(it, false) }, { CustomNotice(0, true) })
                importing = false
            },
        )
    }
    if (exporting) {
        ExportCatalogPopup(
            json = vm.exportCustomLeagues(c),
            onDismiss = { exporting = false },
        )
    }
    confirmDelete?.let { league ->
        StageConfirm(
            title = stringResource(R.string.sports_custom_league_delete_confirm_title),
            body = stringResource(R.string.sports_custom_league_delete_confirm_body, league.name),
            confirm = stringResource(R.string.common_delete),
            onConfirm = {
                vm.deleteCustomLeague(league.key)
                confirmDelete = null
                adding = false
                editing = null
            },
            onCancel = { confirmDelete = null },
        )
    }
}

@Composable
private fun LeagueForm(
    vm: SportsSettingsViewModel,
    initial: League?,
    parents: List<String>,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    onDeleteRequest: (League) -> Unit,
) {
    var sport by remember { mutableStateOf(initial?.sport ?: Sport.SOCCER) }
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var slug by remember { mutableStateOf(initial?.slug.orEmpty()) }
    var country by remember { mutableStateOf(initial?.country.orEmpty()) }
    var aliases by remember { mutableStateOf(initial?.aliases?.joinToString(", ").orEmpty()) }
    var feed by remember { mutableStateOf(initial?.feed ?: LeagueFeed.ESPN) }
    var feedRef by remember { mutableStateOf(initial?.feedRef.orEmpty()) }
    var hasTable by remember { mutableStateOf(initial?.hasTable ?: true) }
    var nameMatches by remember { mutableStateOf(initial?.nameMatches ?: true) }
    var invalid by remember { mutableStateOf(false) }
    val rowsFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(60); runCatching { rowsFocus.requestFocus() } }

    fun save() {
        val built = League(
            sport = sport,
            slug = slug.trim(),
            name = name.trim(),
            abbreviation = name.trim(),
            country = country.trim().uppercase().takeIf { it.isNotEmpty() },
            hasTable = hasTable,
            aliases = aliases.split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
            nameMatches = nameMatches,
            group = initial?.group,
            feed = feed,
            feedRef = if (feed == LeagueFeed.THESPORTSDB || feed == LeagueFeed.JSON) feedRef.trim() else null,
        )
        val valid = CustomLeagueCodec.fromJson(CustomLeagueCodec.toJson(built))
        if (valid == null) {
            invalid = true
        } else {
            vm.saveCustomLeague(valid)
            onDone()
        }
    }

    StageFullPage(
        parents = parents,
        title = stringResource(if (initial == null) R.string.sports_custom_leagues_add else R.string.sports_custom_leagues_edit),
        count = "",
        onBack = onDone,
        modifier = modifier,
        rowsFocus = rowsFocus,
        settingsRoot = false,
    ) {
        if (invalid) {
            StageSettingsNote(stringResource(R.string.sports_custom_league_invalid), null)
        }
        val sportTitle = stringResource(R.string.sports_custom_league_sport)
        StageSettingRow(
            icon = OwnTVIcon.SPORTS,
            title = sportTitle,
            desc = null,
            value = SettingValue.Choice(sportLabel(sport)),
            onClick = { sport = Sport.entries[(sport.ordinal + 1) % Sport.entries.size] },
            onStep = { d -> sport = Sport.entries[(sport.ordinal + d).mod(Sport.entries.size)] },
            help = settingHelp(null, sportTitle, null, SettingValue.Choice(sportLabel(sport)), pinnable = false),
        )
        val nameLabel = stringResource(R.string.sports_custom_league_name)
        StageFieldRow(
            icon = OwnTVIcon.PENCIL, label = nameLabel, value = name,
            onValueChange = { name = it; invalid = false },
            help = settingHelp(null, nameLabel, null, null, pinnable = false),
        )
        val slugLabel = stringResource(R.string.sports_custom_league_slug)
        StageFieldRow(
            icon = OwnTVIcon.PENCIL, label = slugLabel, value = slug,
            onValueChange = { slug = it; invalid = false },
            help = settingHelp(null, slugLabel, stringResource(R.string.sports_custom_league_slug_description), null, pinnable = false),
        )
        val countryLabel = stringResource(R.string.sports_custom_league_country)
        StageFieldRow(
            icon = OwnTVIcon.PENCIL, label = countryLabel, value = country,
            onValueChange = { country = it.filter(Char::isLetter).take(2).uppercase(); invalid = false },
            help = settingHelp(null, countryLabel, null, null, pinnable = false),
            placeholder = stringResource(R.string.sports_custom_league_country),
        )
        val aliasesLabel = stringResource(R.string.sports_custom_league_aliases)
        StageFieldRow(
            icon = OwnTVIcon.PENCIL, label = aliasesLabel, value = aliases,
            onValueChange = { aliases = it; invalid = false },
            help = settingHelp(null, aliasesLabel, stringResource(R.string.sports_custom_league_aliases_description), null, pinnable = false),
        )
        val feedTitle = stringResource(R.string.sports_custom_league_feed)
        StageSettingRow(
            icon = OwnTVIcon.LIVE_TV,
            title = feedTitle,
            desc = feedDescription(feed),
            value = SettingValue.Choice(feedLabel(feed)),
            onClick = { feed = LeagueFeed.entries[(feed.ordinal + 1) % LeagueFeed.entries.size] },
            onStep = { d -> feed = LeagueFeed.entries[(feed.ordinal + d).mod(LeagueFeed.entries.size)] },
            help = settingHelp(null, feedTitle, stringResource(R.string.sports_custom_league_feed_description), SettingValue.Choice(feedLabel(feed)), pinnable = false),
        )
        if (feed == LeagueFeed.THESPORTSDB || feed == LeagueFeed.JSON) {
            val refTitle = stringResource(R.string.sports_custom_league_feed_ref)
            StageFieldRow(
                icon = OwnTVIcon.PENCIL, label = refTitle, value = feedRef,
                onValueChange = { feedRef = it; invalid = false },
                keyboardType = if (feed == LeagueFeed.JSON) androidx.compose.ui.text.input.KeyboardType.Uri else androidx.compose.ui.text.input.KeyboardType.Number,
                help = settingHelp(null, refTitle, feedRefDescription(feed), null, pinnable = false),
                placeholder = stringResource(R.string.sports_custom_league_feed_ref),
            )
        }
        val tableTitle = stringResource(R.string.sports_custom_league_table)
        Row(OwnTVIcon.LAYERS, tableTitle, stringResource(R.string.sports_custom_league_table_description), SettingValue.Switch(hasTable)) { hasTable = !hasTable }
        val nameMatchesTitle = stringResource(R.string.sports_custom_league_name_matches)
        Row(OwnTVIcon.EPG, nameMatchesTitle, stringResource(R.string.sports_custom_league_name_matches_description), SettingValue.Switch(nameMatches)) { nameMatches = !nameMatches }
        StageSettingRow(
            icon = OwnTVIcon.CHECK,
            title = stringResource(R.string.sports_custom_league_save),
            desc = null,
            value = SettingValue.Action(stringResource(R.string.common_save)),
            onClick = { save() },
            help = settingHelp(null, stringResource(R.string.sports_custom_league_save), null, null, pinnable = false),
        )
        if (initial != null) {
            StageSettingRow(
                icon = OwnTVIcon.TRASH,
                title = stringResource(R.string.sports_custom_league_delete),
                desc = null,
                value = SettingValue.Action(stringResource(R.string.common_delete)),
                onClick = { onDeleteRequest(initial) },
                help = settingHelp(null, stringResource(R.string.sports_custom_league_delete), null, null, pinnable = false),
            )
        }
    }
}

@Composable
private fun Row(icon: OwnTVIcon, title: String, desc: String?, value: SettingValue, onClick: () -> Unit) {
    val choices = (value as? SettingValue.Segmented)?.options.orEmpty()
    StageSettingRow(
        icon = icon, title = title, desc = desc, value = value, onClick = onClick,
        help = settingHelp(null, title, desc, value, choices = choices, pinnable = false),
    )
}

@Composable
private fun feedLabel(feed: LeagueFeed): String = stringResource(
    when (feed) {
        LeagueFeed.ESPN -> R.string.sports_custom_league_feed_espn
        LeagueFeed.THESPORTSDB -> R.string.sports_custom_league_feed_thsportsdb
        LeagueFeed.JSON -> R.string.sports_custom_league_feed_json
        LeagueFeed.NONE -> R.string.sports_custom_league_feed_none
    },
)

@Composable
private fun feedDescription(feed: LeagueFeed): String = stringResource(
    when (feed) {
        LeagueFeed.ESPN -> R.string.sports_custom_league_feed_ref_espn
        LeagueFeed.THESPORTSDB -> R.string.sports_custom_league_feed_ref_thsportsdb
        LeagueFeed.JSON -> R.string.sports_custom_league_feed_ref_json
        LeagueFeed.NONE -> R.string.sports_custom_league_feed_none
    },
)

@Composable
private fun feedRefDescription(feed: LeagueFeed): String = stringResource(
    if (feed == LeagueFeed.JSON) R.string.sports_custom_league_feed_ref_json else R.string.sports_custom_league_feed_ref_thsportsdb,
)

@Composable
private fun ImportCatalogPopup(onDismiss: () -> Unit, onImport: (String) -> Unit) {
    var raw by remember { mutableStateOf("") }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(60); runCatching { first.requestFocus() } }
    StagePopup(
        onDismiss = onDismiss,
        title = stringResource(R.string.sports_custom_leagues_import),
        body = stringResource(R.string.sports_custom_leagues_import_prompt),
        buttons = {
            StageButton(stringResource(R.string.common_cancel), onClick = onDismiss, height = 56.mpx, textSize = 19)
            StageButton(
                stringResource(R.string.common_ok), onClick = { if (raw.isNotBlank()) onImport(raw) },
                height = 56.mpx, textSize = 19, tinted = true,
            )
        },
    ) {
        StageFieldRow(
            icon = OwnTVIcon.PENCIL,
            label = stringResource(R.string.sports_custom_leagues_import_label),
            value = raw,
            onValueChange = { raw = it },
            modifier = Modifier.focusRequester(first),
        )
    }
}

@Composable
private fun ExportCatalogPopup(json: String, onDismiss: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(60); runCatching { first.requestFocus() } }
    StagePopup(
        onDismiss = onDismiss,
        title = stringResource(R.string.sports_custom_leagues_export),
        body = stringResource(R.string.sports_custom_leagues_export_prompt),
        width = 980.mpx,
        buttons = {
            StageButton(stringResource(R.string.common_done), onClick = onDismiss, height = 56.mpx, textSize = 19)
            StageButton(
                stringResource(if (copied) R.string.sports_custom_leagues_copied else R.string.sports_custom_leagues_copy),
                onClick = { clipboard.setText(AnnotatedString(json)); copied = true },
                height = 56.mpx, textSize = 19, tinted = true, modifier = Modifier.focusRequester(first),
            )
        },
    ) {
        Text(
            json,
            style = stageText(15f, 500),
            color = StageColors.Body,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
