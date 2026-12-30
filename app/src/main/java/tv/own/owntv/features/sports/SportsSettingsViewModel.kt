package tv.own.owntv.features.sports

import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tv.own.owntv.core.database.dao.SourceDao
import tv.own.owntv.core.nav.MainSection
import tv.own.owntv.core.repository.activeProfileSources
import tv.own.owntv.core.settings.SettingsRepository
import tv.own.owntv.core.sports.FollowedTeam
import tv.own.owntv.core.sports.LeagueCheck
import tv.own.owntv.core.sports.LeagueSearch
import tv.own.owntv.core.sports.RebuildState
import tv.own.owntv.core.sports.SportsGate
import tv.own.owntv.core.sports.SportsLeagueFinder
import tv.own.owntv.core.sports.model.League
import tv.own.owntv.core.sports.SportsActivityTracker
import tv.own.owntv.core.sports.SportsConfig
import tv.own.owntv.core.sports.SportsMemory
import tv.own.owntv.core.sports.SportsRepository
import tv.own.owntv.core.sports.SportsSource
import tv.own.owntv.core.sports.SportsSuggestion
import tv.own.owntv.core.sports.SportsTeamSearch
import java.util.Locale

/**
 * Settings → Sports. Every value is the active profile's `SportsConfig`, so it travels in
 * backups and local sync with no extra work; "Show Sports in the menu" is the Navigation setting's own
 * hidden set.
 */
class SportsSettingsViewModel(
    private val settings: SettingsRepository,
    private val source: SportsSource,
    private val repository: SportsRepository,
    private val calendar: tv.own.owntv.core.sports.SportsCalendar,
    activity: SportsActivityTracker,
    sourceDao: SourceDao,
    private val gate: SportsGate,
) : ViewModel() {

    val config: StateFlow<SportsConfig> = settings.activeSportsConfig
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SportsConfig())

    val shownInMenu: StateFlow<Boolean> = settings.navMenuHidden.map { MainSection.SPORTS.name !in it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    /** The profile's live playlists (id → name), for the Playlist filter. */
    val playlists: StateFlow<List<Pair<Long, String>>> = activeProfileSources(settings, sourceDao)
        .map { a -> a.sources.filter { it.syncLive }.map { it.id to it.name } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** When the sports data was last rebuilt, and whether a rebuild runs now (Refresh sports data now). */
    val rebuiltAt: StateFlow<Long?> = activity.rebuiltAt
    val rebuilding: StateFlow<Boolean> = activity.rebuild.map { it is RebuildState.Running }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Refresh sports data now: the board built again, and the saved current and future calendar months marked out of date. */
    fun rebuild() {
        repository.rebuild()
        calendar.markStale()
    }

    /** The app's language, which ranks first until the user picks commentary languages. */
    val appLanguage: String get() = Locale.getDefault().language

    fun update(transform: (SportsConfig) -> SportsConfig) = viewModelScope.launch {
        settings.updateSportsConfig(settings.activeProfileIdNow(), transform)
    }

    fun setShownInMenu(on: Boolean) = viewModelScope.launch {
        val hidden = settings.navMenuHidden.first()
        settings.setNavMenuHidden(if (on) hidden - MainSection.SPORTS.name else hidden + MainSection.SPORTS.name)
    }

    fun leagueSearch() = LeagueSearchPage(source, gate, settings, viewModelScope)

    fun toggleLeague(key: String) = update { c ->
        val now = c.leagues
        c.copy(leagues = if (key in now) now - key else now + key)
    }

    /** The Move overlay saved a new sport order (Settings → Sports and leagues). */
    fun setSportOrder(order: List<tv.own.owntv.core.sports.model.Sport>) = update { it.copy(sportOrder = order) }

    /**
     * The Move overlay saved a new order for one sport's chosen leagues: they go first, the other
     * chosen leagues follow as they were (only the order within a sport ranks anything).
     */
    fun setLeagueOrder(keys: List<String>) = update { c -> c.copy(leagues = keys + (c.leagues - keys.toSet())) }

    fun toggleTeam(team: FollowedTeam) = update { c ->
        if (c.teams.any { it.key == team.key }) c.copy(teams = c.teams.filterNot { it.key == team.key }) else c.copy(teams = c.teams + team)
    }

    fun suggestions(c: SportsConfig): List<SportsSuggestion> = SportsMemory.suggestions(c, c.followedLeagues())

    /** The My teams search; its team lists are fetched once per page visit. */
    private val teamSearch = SportsTeamSearch(source)

    suspend fun searchTeams(query: String): List<FollowedTeam> = teamSearch.search(config.value, query)
}

/**
 * What the "Add league" page has asked for since it was opened. Not nested in the view model: the shrinker then
 * drops a field Compose reads from it, and the page crashes in a release build.
 */
class LeagueSearchPage(
    source: SportsSource,
    gate: SportsGate,
    private val settings: SettingsRepository,
    private val scope: CoroutineScope,
) {
    private val finder = SportsLeagueFinder(source, gate)
    // A pending check has a key but no result yet.
    val checks = mutableStateMapOf<String, LeagueCheck?>()

    suspend fun search(term: String): LeagueSearch {
        delay(400)
        return finder.search(term)
    }

    fun add(league: League) {
        val key = league.key
        if (key in checks && checks[key] == null) return
        checks[key] = null
        scope.launch {
            val profile = settings.activeProfileIdNow()
            when (val result = finder.check(league)) {
                LeagueCheck.OK -> {
                    settings.updateSportsConfig(profile) { it.withLeague(league) }
                    checks.remove(key)
                }
                else -> checks[key] = result
            }
        }
    }
}
