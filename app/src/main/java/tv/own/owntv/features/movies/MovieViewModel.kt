@file:OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)

package tv.own.owntv.features.movies

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.cachedIn
import androidx.paging.filter
import androidx.paging.map
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import tv.own.owntv.core.content.allItemKeys
import tv.own.owntv.core.content.findMovies
import tv.own.owntv.core.content.listMovies
import tv.own.owntv.core.content.pageMovies
import tv.own.owntv.core.customize.CustomizationStore
import tv.own.owntv.core.customize.CustomizeKeys
import tv.own.owntv.core.customize.SectionCustomizations
import tv.own.owntv.core.content.movieCountFlow
import tv.own.owntv.core.categorylock.clearWhenSealed
import tv.own.owntv.core.categorylock.lockAwareCountsByContexts
import tv.own.owntv.core.categorylock.visibleOnceRead
import tv.own.owntv.core.customize.seals
import tv.own.owntv.core.customize.sealsItemIn
import tv.own.owntv.core.customize.CategoryMove
import tv.own.owntv.core.customize.CategoryRailEditor
import tv.own.owntv.core.customize.railCategories
import tv.own.owntv.core.database.dao.CategoryDao
import tv.own.owntv.core.database.dao.ContentOrderDao
import tv.own.owntv.core.database.dao.CustomCategoryDao
import tv.own.owntv.core.database.dao.FavoriteDao
import tv.own.owntv.core.database.dao.HistoryDao
import tv.own.owntv.core.database.dao.MovieDao
import tv.own.owntv.core.database.dao.ProgressDao
import tv.own.owntv.core.database.dao.ProfileDao
import tv.own.owntv.core.database.dao.SourceDao
import tv.own.owntv.core.database.dao.resolveExistingProfileId
import tv.own.owntv.core.database.entity.ContentOrderEntity
import tv.own.owntv.core.database.entity.DownloadEntity
import tv.own.owntv.core.database.entity.FavoriteEntity
import tv.own.owntv.core.database.entity.MovieEntity
import tv.own.owntv.core.database.entity.PlaybackProgressEntity
import tv.own.owntv.core.database.entity.WatchHistoryEntity
import tv.own.owntv.core.launcher.LauncherIntegrationRepository
import tv.own.owntv.core.model.MediaType
import tv.own.owntv.core.util.throttleLatest
import tv.own.owntv.features.customize.MoveTarget
import tv.own.owntv.core.customize.CategoryRestorePlan
import tv.own.owntv.core.customize.planCategoryRestore
import tv.own.owntv.core.customize.restoreCategoryToDefault
import tv.own.owntv.core.database.entity.nameKeyOf
import tv.own.owntv.features.live.LiveRailItem
import tv.own.owntv.core.download.DownloadManager
import tv.own.owntv.core.storage.StorageAccess
import tv.own.owntv.core.storage.MediaFolders
import tv.own.owntv.core.repository.activeProfileSources
import tv.own.owntv.core.settings.SettingsRepository
import tv.own.owntv.player.OwnTVPlayer
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.core.live.LiveKey
import tv.own.owntv.core.live.isDeletedFrom
import tv.own.owntv.features.search.positionOf
import tv.own.owntv.core.live.parseLiveKey
import tv.own.owntv.core.live.serialize
import tv.own.owntv.core.settings.SourceOverrides

class MovieViewModel(
    private val movieDao: MovieDao,
    /** Lets the browse screen tell core's drain which category to fill first. */
    private val catalogPriority: tv.own.owntv.core.sync.CatalogPriority,
    private val categoryDao: CategoryDao,
    private val favoriteDao: FavoriteDao,
    private val historyDao: HistoryDao,
    private val userDataWriter: tv.own.owntv.core.backup.UserDataWriter,
    private val progressDao: ProgressDao,
    private val profileDao: ProfileDao,
    private val sourceDao: SourceDao,
    private val settings: SettingsRepository,
    private val customize: CustomizationStore,
    private val player: OwnTVPlayer,
    private val downloadManager: DownloadManager,
    private val launcherIntegrationRepository: LauncherIntegrationRepository,
    private val contentOrderDao: ContentOrderDao,
    private val customCategoryDao: CustomCategoryDao,
    private val metadata: tv.own.owntv.core.metadata.MetadataRepository,
    private val externalPlayerLauncher: tv.own.owntv.core.player.ExternalPlayerLauncher,
    private val streamUrlResolver: tv.own.owntv.core.stalker.StreamUrlResolver,
    private val subtitleController: tv.own.owntv.core.subtitles.SubtitleController,
    /** Leaving during the end credits saves the film as finished. */
    private val skip: tv.own.owntv.player.SkipSegmentController,
    /** A Jellyfin film's resume point and watched state, fetched fresh when the film is selected. */
    private val jellyfinProgress: tv.own.owntv.core.jellyfin.JellyfinProgress,
    /** The panel's own details for an Xtream film its list left without a plot. */
    private val providerDetails: tv.own.owntv.core.metadata.ProviderMovieDetails,
) : ViewModel() {

    /** The categories' search text, held here so it survives the player (see LiveViewModel). */
    private val _categoryQuery = kotlinx.coroutines.flow.MutableStateFlow("")
    val categoryQuery: kotlinx.coroutines.flow.StateFlow<String> = _categoryQuery
    fun setCategoryQuery(query: String) { _categoryQuery.value = query }

    data class MovieMoveState(val items: List<MovieEntity>, val activeIndex: Int, val contextKey: String, val carried: Set<Long> = emptySet())
    private val _moveState = MutableStateFlow<MovieMoveState?>(null)
    val moveState: StateFlow<MovieMoveState?> = _moveState.asStateFlow()

    /** Hide and reorder a category from the rail — the same editor Settings → Customize writes through. */
    private val categoryEditor = CategoryRailEditor(customize, categoryDao, profileDao)

    private val _categoryMoveState = MutableStateFlow<CategoryMove?>(null)
    val categoryMoveState: StateFlow<CategoryMove?> = _categoryMoveState.asStateFlow()

    private data class Ctx(
        val profileId: Long,
        val sourceIds: List<Long>,
        val sourceNames: Map<Long, String>,
    )
    // Observe the active profile's sources reactively so adding/removing a playlist refreshes Movies
    // immediately (was read once at startup, so a new playlist showed nothing until app restart).
    private val ctx: StateFlow<Ctx> = activeProfileSources(settings, sourceDao)
        .map { aps ->
            val ids = aps.movieSourceIds
            Ctx(aps.profileId, ids, aps.sources.filter { it.id in ids }.associate { it.id to it.name })
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, Ctx(-1L, emptyList(), emptyMap()))

    private val folderContextKeys: StateFlow<Map<Long, String>> = ctx
        .flatMapLatest { c ->
            if (c.profileId < 0) flowOf(emptyMap())
            else categoryDao.observe(c.sourceIds, MediaType.MOVIE).map { cats ->
                cats.associateBy({ it.id }, { CustomizeKeys.category(it) })
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** Contexts that actually have manual-order rows: only those folders pay the
     *  unindexable content_order join-sort; everything else stays on the plain indexed query. */
    private val orderedContexts: StateFlow<Set<String>> = ctx
        .flatMapLatest { c ->
            if (c.profileId < 0) flowOf(emptySet())
            else contentOrderDao.observeContextKeys(c.profileId, MediaType.MOVIE).map { it.toSet() }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    /** This profile's customizations for Movies, null until read: the item lists wait for them. */
    private val customOnceRead: StateFlow<SectionCustomizations?> = ctx
        .flatMapLatest { c -> customize.visibleOnceRead(c.profileId, MediaType.MOVIE) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** This profile's hide/rename/reorder customizations for Movies. */
    private val custom: StateFlow<SectionCustomizations> = customOnceRead.filterNotNull()
        .stateIn(viewModelScope, SharingStarted.Eagerly, SectionCustomizations())
    private val sealedCategoryIds: Flow<Set<Long>> = custom.map { it.sealedCategoryIds }.distinctUntilChanged()

    /** The provider folders each custom category follows: a link added or opened changes its count. */
    private val linkedFolderIds: Flow<Map<String, List<Long>>> = custom.map { it.linkedFolderIds }.distinctUntilChanged()

    /** The user's custom combined categories with live member counts — the "Move to…" dialog's list. */
    val moveTargets: StateFlow<List<MoveTarget>> = combine(ctx, custom) { c, cust -> c to cust }
        .flatMapLatest { (c, cust) ->
            if (c.profileId < 0 || cust.customCategories.isEmpty()) flowOf(emptyList())
            else customCategoryDao.lockAwareCountsByContexts(
                c.profileId, MediaType.MOVIE,
                cust.customCategories.map { it.id }, c.sourceIds.ifEmpty { listOf(-1L) }, cust.sealedCategoryIds, cust.linkedFolderIds,
            ).map { counts ->
                cust.customCategories.map { cc ->
                    MoveTarget(
                        id = cc.id,
                        displayName = cust.categoryNames[cc.id] ?: cc.name,
                        count = counts.firstOrNull { it.contextKey == cc.id }?.count ?: 0,
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** The stable key of a provider folder ([null] when the folder vanished) — the Move dialog's origin. */
    fun folderKey(id: Long): String? = folderContextKeys.value[id]

    /** Shows all of a provider folder in custom category [customId], now and as the provider changes it. */
    fun linkFolder(folder: LiveKey.Folder, customId: String) {
        val key = folderKey(folder.id) ?: return
        viewModelScope.launch {
            val pid = currentProfileId() ?: return@launch
            customize.setFolderLinked(pid, MediaType.MOVIE, customId, key, linked = true)
        }
    }

    /** Creates a custom category — the Move dialog's "＋ New category…" flow. */
    fun createCustomCategory(name: String) {
        viewModelScope.launch {
            val pid = currentProfileId() ?: return@launch
            customize.createCustomCategory(pid, MediaType.MOVIE, name)
        }
    }

    /**
     * Moves (or copies, [keepInOrigin]) one movie into a custom category. The item is
     * appended at the category's tail (maxPosition + 1). Without [keepInOrigin] the item leaves its
     * origin: a favorite row is deleted, a custom-category membership row is deleted, and a provider
     * folder is marked in movedFromOrigin — the pager chain then drops it from that folder while
     * keeping it in All / search / recent.
     */
    fun moveToCategory(itemKey: String, itemId: Long, originKey: String, targetId: String, keepInOrigin: Boolean) {
        if (targetId == originKey) return
        viewModelScope.launch {
            val pid = currentProfileId() ?: return@launch
            customCategoryDao.appendItem(pid, MediaType.MOVIE, targetId, itemId)
            if (!keepInOrigin) {
                when {
                    originKey == ContentOrderEntity.FAV_CONTEXT -> userDataWriter.removeFavorite(pid, MediaType.MOVIE, itemId)
                    CustomizeKeys.isCustom(originKey) -> userDataWriter.removeCustomCategoryMember(pid, MediaType.MOVIE, originKey, itemId)
                    else -> customize.setItemMovedFromOrigin(pid, MediaType.MOVIE, itemKey, originKey, moved = true)
                }
            }
        }
    }

    /**
     * Category DB ids of this profile's hidden Movie categories — so hiding a category hides its
     * movies everywhere (All, search, Home rails), not just the rail folder (mirrors Live TV).
     */
    private val hiddenCategoryIds: StateFlow<Set<Long>> = ctx
        .flatMapLatest { c ->
            if (c.profileId < 0) {
                flowOf(emptySet())
            } else {
                combine(categoryDao.observe(c.sourceIds, MediaType.MOVIE), custom, profileDao.observeById(c.profileId)) { cats, cust, profile ->
                    tv.own.owntv.core.content.AdultCategoryClassifier.hiddenCategoryIds(
                        cats,
                        cust.hiddenCategories,
                        profile?.isKids == true,
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    /** Customizations + resolved hidden-category ids, bundled so the list pipeline takes one flow. */
    private data class CustState(val cust: SectionCustomizations, val hiddenCats: Set<Long>)
    private val custResolved: StateFlow<CustState?> = combine(customOnceRead, hiddenCategoryIds) { c, h -> c?.let { CustState(it, h) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** List ordering for this section (Provider order vs A–Z), persisted in DataStore. */
    val sortMode: StateFlow<SettingsRepository.SortMode> = settings.sortMovies
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.SortMode.ALPHA)

    fun setSort(mode: SettingsRepository.SortMode) {
        viewModelScope.launch { settings.setSortMovies(mode) }
    }

    val viewMode: StateFlow<SettingsRepository.VodViewMode> = settings.vodViewMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.VodViewMode.GRID)

    fun toggleViewMode() {
        viewModelScope.launch {
            settings.setVodViewMode(
                if (viewMode.value == SettingsRepository.VodViewMode.GRID) SettingsRepository.VodViewMode.LIST
                else SettingsRepository.VodViewMode.GRID,
            )
        }
    }

    private val _selected = MutableStateFlow<LiveKey>(LiveKey.All)
    val selectedKey: StateFlow<LiveKey> = _selected.asStateFlow()

    // A playlist switch can leave a category of the previous playlist selected. The rail no longer lists
    // it, so the heading fell back to the rail's first row while the titles kept coming from that old
    // category. Back to All whenever the selected folder is not on one of the playlists now shown.
    init {
        // Deleting the open custom category left it selected: the heading fell back to the first row over an
        // empty list. Judged only when the categories change, so a restore after a profile switch stands.
        viewModelScope.launch {
            customOnceRead.filterNotNull().collect { if (_selected.value.isDeletedFrom(it)) _selected.value = LiveKey.All }
        }
        viewModelScope.launch {
            ctx.filter { it.profileId >= 0L }.map { it.sourceIds }.distinctUntilChanged().drop(1).collect { ids ->
                // The hero shows the focused title until another takes focus: not one the rail no longer has.
                if (_selectedMovie.value?.sourceId?.let { it !in ids } == true) _selectedMovie.value = null
                val key = _selected.value as? LiveKey.Folder ?: return@collect
                val sourceId = categoryDao.getById(key.id)?.sourceId
                if (sourceId == null || sourceId !in ids) _selected.value = LiveKey.All
            }
        }
    }

    // Bumped after a favourite/history mutation so the pager rebuilds its (manual, non-reactive)
    // PagingSource. Without this, unfavouriting on the Favorites category (or removing from History)
    // can leave the removed movie in the paged snapshot, which breaks focus restore (the stale row
    // disposes under focus). Behaviour is intermittent because Room's invalidation timing varies.
    private val _listRefresh = MutableStateFlow(0)
    private fun refreshList() { _listRefresh.value++ }

    private val _search = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _search.asStateFlow()

    private val _selectedMovie = MutableStateFlow<MovieEntity?>(null)
    val selectedMovie: StateFlow<MovieEntity?> = _selectedMovie.asStateFlow()

    /**
     * On-demand TMDB enrichment for the focused movie (detail screens resolve lazily). Debounced
     * so scrolling fast doesn't fire a lookup per card; cached in Room so a second focus is instant. Null
     * when enrichment is off or no confident match — the UI then shows pure provider data.
     */
    /** Bumped by [refetchMovieMeta] to force the focused movie's TMDB resolve to re-run after clearing its cache. */
    private val _metaRefreshTick = MutableStateFlow(0L)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    /** TMDB details already resolved this session, by title id: shown without the focus debounce. */
    private val resolvedMeta = java.util.concurrent.ConcurrentHashMap<Long, tv.own.owntv.core.database.entity.MetadataCacheEntity>()

    val selectedMovieMeta: StateFlow<MovieMeta?> = combine(_selectedMovie, _metaRefreshTick) { m, tick -> m to tick }
        .distinctUntilChanged { a, b -> a.first?.id == b.first?.id && a.second == b.second }
        // 700 ms, not 350: sustained D-pad scrolling was firing a lookup per card it passed over, which
        // made browsing the single biggest source of metadata traffic. At 700 ms a scroll produces one
        // lookup when the user actually settles on something.
        // A title resolved once this session shows at once; only an unseen one waits the focus debounce
        // (FOCUS_DEBOUNCE_MS: scrolling past cards must cost nothing), then reads the DB cache or TMDB.
        .transformLatest { (m, _) ->
            if (m == null) { emit(null); return@transformLatest }
            resolvedMeta[m.id]?.let { emit(MovieMeta(m.id, it)); return@transformLatest }
            delay(tv.own.owntv.core.metadata.MetadataRepository.FOCUS_DEBOUNCE_MS)
            // Some Xtream panels keep a film's plot out of their list; asked once the film has settled.
            providerDetails.complete(m).takeIf { it != m }?.let { _selectedMovie.compareAndSet(m, it) }
            jellyfinProgress.refreshTitle(MediaType.MOVIE, m.id)
            val cache = runCatching { metadata.resolveMovie(m) }.getOrNull()
            if (cache != null) {
                if (resolvedMeta.size > 500) resolvedMeta.clear()
                resolvedMeta[m.id] = cache
            }
            emit(MovieMeta(m.id, cache))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** TMDB metadata tagged with the movie id it was resolved for, so the UI never shows stale meta on a
     *  different card during the debounce window. [cache] is null while resolving or on no match. */
    data class MovieMeta(val movieId: Long, val cache: tv.own.owntv.core.database.entity.MetadataCacheEntity?)

    /**
     * Poster fallback for grid/list tiles the provider gave no artwork for. Those show a placeholder
     * even once the detail pane has resolved and cached a TMDB poster for the same title — most
     * visibly under Date added, which puts a whole freshly-imported batch at the front.
     *
     * The screen reports the on-screen posterless items and gets back whatever the cache already
     * holds. Cache-only by design: a DB read, never a TMDB call, so scrolling costs no quota.
     */
    private val _posterProbe = MutableStateFlow<List<MovieEntity>>(emptyList())
    private val _cachedPosters = MutableStateFlow<Map<Long, String>>(emptyMap())
    val cachedPosters: StateFlow<Map<Long, String>> = _cachedPosters.asStateFlow()

    fun onPosterlessVisible(movies: List<MovieEntity>) { _posterProbe.value = movies }

    /** Source mode — the detail pane uses it to flip provider/TMDB field precedence. */
    val metadataMode: StateFlow<tv.own.owntv.core.metadata.MetadataMode> = settings.metadataMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), tv.own.owntv.core.metadata.MetadataMode.PROVIDER_PLUS_TMDB)

    // Observable so the player HUD's favorite toggle can reflect/act on the movie being played.
    private val _playingMovie = MutableStateFlow<MovieEntity?>(null)
    val playingMovie: StateFlow<MovieEntity?> = _playingMovie.asStateFlow()

    /**
     * What we handed the player, pinned at [play] time — the only thing a resume position may be
     * written against.
     *
     * Progress used to be matched by comparing the player's current URL against the movie's stored
     * `streamUrl`, and the profile was read at save time. Both were wrong: a Stalker playback URL is
     * minted per play and never equals the stored cmd, so those movies never saved a position at all;
     * and switching profile mid-film wrote the position into the *new* profile's Continue Watching.
     */
    private data class PlayingRef(val movie: MovieEntity, val profileId: Long, val contentKey: String?)

    private var playingRef: PlayingRef? = null
    private val resumeSaver = tv.own.owntv.core.player.ResumePositionSaver(progressDao)

    init {
        viewModelScope.clearWhenSealed(_selectedMovie, sealedCategoryIds) { it.categoryId }
        // Periodically persist resume position for the movie currently playing. This is the crash
        // backstop; the real saves happen on pause (below) and on leaving the player.
        viewModelScope.launch {
            while (isActive) {
                delay(10_000)
                saveProgressNow()
            }
        }
        // Save on pause too — otherwise pausing and walking away loses up to 10s, and everything
        // since the last tick if the app is killed while paused.
        viewModelScope.launch {
            var wasPlaying = false
            player.isPlaying.collect { playing ->
                if (wasPlaying && !playing) saveProgressNow()
                wasPlaying = playing
            }
        }
        // Resolve the poster fallback for what is on screen. Debounced so a fast scroll issues one
        // query when it settles; keyed on the refresh tick too, so a "Refetch TMDB details" that
        // dropped an entry re-reads it instead of leaving the tile blank.
        viewModelScope.launch {
            combine(_posterProbe, _metaRefreshTick) { probe, _ -> probe }
                .debounce(250)
                .collectLatest { probe ->
                    val wanted = probe.filterNot { it.id in _cachedPosters.value }
                    if (wanted.isEmpty()) return@collectLatest
                    val found = runCatching { metadata.cachedMoviePosters(wanted) }.getOrDefault(emptyMap())
                    if (found.isEmpty()) return@collectLatest
                    // Bounded: a session spent browsing a 170k catalog would otherwise grow this forever.
                    val base = if (_cachedPosters.value.size > 500) emptyMap() else _cachedPosters.value
                    _cachedPosters.value = base + found
                }
        }
    }

    val railItems: StateFlow<List<LiveRailItem>> = ctx
        .flatMapLatest { c ->
            if (c.profileId < 0) flowOf(defaultRail)
            else combine(
                categoryDao.observe(c.sourceIds, MediaType.MOVIE),
                customize.observeVisible(c.profileId, MediaType.MOVIE),
                sortMode,
                profileDao.observeById(c.profileId),
            ) { cats, cust, sort, profile ->
                // The categories follow the sort chip too (A–Z by shown name, custom categories
                // included); a category the user moved keeps its place in either sort. Custom categories
                // ride the SAME customization keys, so renames/hides/reorders apply to them too.
                val folders = cats.railCategories(
                    cust,
                    kids = profile?.isKids == true,
                    alphabetical = sort == SettingsRepository.SortMode.ALPHA,
                )
                val multiSourceNames = c.sourceNames.takeIf { it.size > 1 }.orEmpty()
                val categoriesById = cats.associateBy { it.id }
                defaultRail + folders.map { e ->
                    LiveRailItem(
                        key = e.categoryId?.let { LiveKey.Folder(it) } ?: LiveKey.Custom(e.customId!!),
                        title = e.displayName, locked = e.locked, sealed = e.sealed,
                        providerName = e.categoryId
                            ?.let(categoriesById::get)
                            ?.sourceId
                            ?.let(multiSourceNames::get),
                        sourceId = e.categoryId?.let(categoriesById::get)?.sourceId,
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), defaultRail)

    val movies: Flow<PagingData<MovieEntity>> = combine(
        _selected, ctx, _search.map { it.trim() }.debounce(300).distinctUntilChanged(), sortMode, _listRefresh,
    ) { key, c, query, sort, _ -> Args(key, c, query, sort) }
        .combine(custResolved.filterNotNull()) { args, cs -> args to cs }
        // Rebuild the pager when a folder gains/loses manual order: the fast-path plain
        // PagingSource doesn't observe content_order, so the switch must recreate it.
        .combine(orderedContexts) { p, _ -> p }
        .flatMapLatest { (args, cs) ->
            // Hidden items/categories are filtered on each fresh PagingData inside the pager chain —
            // a customization change re-creates the pager (same pattern as Live TV).
            Pager(PagingConfig(pageSize = 60, prefetchDistance = 30, initialLoadSize = 90, maxSize = 300)) {
                pagingSource(args.key, args.ctx, args.query, args.sort, cs.cust)
            }.flow.map { paging ->
                val cust = cs.cust
                val movedFrom = cust.movedFromOrigin
                if (cust.hiddenItems.isEmpty() && cust.itemNames.isEmpty() && cs.hiddenCats.isEmpty() && movedFrom.isEmpty() && cust.sealedCategories.isEmpty()) paging
                else paging.filter { m ->
                    CustomizeKeys.movie(m) !in cust.hiddenItems && !cust.seals(args.key) && !cust.sealsItemIn(m.categoryId) &&
                        (m.categoryId == null || m.categoryId !in cs.hiddenCats || cust.follows(args.key, m.categoryId)) &&
                        // Moved-out items leave ONLY their origin folder (they stay in All/search).
                        (movedFrom[CustomizeKeys.movie(m)]?.let { origin ->
                            args.key !is LiveKey.Folder || origin != folderContextKeys.value[args.key.id]
                        } ?: true)
                }.map { m ->
                    // Bulk-renamed titles (Customize items screen) show here like Live TV does.
                    cust.itemNames[CustomizeKeys.movie(m)]?.let { m.copy(name = it) } ?: m
                }
            }
        }
        .cachedIn(viewModelScope)

    private data class Args(val key: LiveKey, val ctx: Ctx, val query: String, val sort: SettingsRepository.SortMode)

    val count: StateFlow<Int> = combine(_selected, ctx, hiddenCategoryIds, sealedCategoryIds, linkedFolderIds, ::countFlow)
        .flatMapLatest { it.throttleLatest() } // Cap live COUNT re-runs during bulk sync
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** The count beside every category (Stage sheet / column): one grouped query for the folders. */
    val railCounts: StateFlow<Map<LiveKey, Int>> = combine(ctx, hiddenCategoryIds, railItems, sealedCategoryIds, linkedFolderIds) { c, hidden, items, sealed, linked ->
            val single = items.filter { it.key !is LiveKey.Folder }.map { item -> countFlow(item.key, c, hidden, sealed, linked).map { mapOf(item.key to it) } }
            val folders = movieDao.observeCountsByCategory(c.sourceIds.ifEmpty { listOf(-1L) })
                .map { rows -> rows.associate { LiveKey.Folder(it.categoryId) as LiveKey to it.itemCount } }
            combine(single + folders) { parts -> parts.fold(emptyMap<LiveKey, Int>()) { acc, m -> acc + m } }.throttleLatest()
        }
        .flatMapLatest { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Which playlist a title or category comes from (GOLD / JR), only while more than one is shown. */
    val playlistMarks: StateFlow<Map<Long, tv.own.owntv.ui.stage.PlaylistMark>> = activeProfileSources(settings, sourceDao)
        .map { aps ->
            if (aps.movieSourceIds.size < 2) emptyMap()
            else tv.own.owntv.ui.stage.PlaylistMark.forSources(aps.sources)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Whether "Remove from history" has anything to remove for [movie]. */
    suspend fun isInHistory(movie: MovieEntity): Boolean {
        val pid = currentProfileId() ?: return false
        return historyDao.exists(pid, MediaType.MOVIE, movie.id)
    }

    val favoriteIds: StateFlow<Set<Long>> = ctx
        .flatMapLatest { favoriteDao.observeFavoriteIds(it.profileId, MediaType.MOVIE) }
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    /** Resume/watched progress for the visible movies, keyed by movie id — drives the ✓ tick and the
     *  in-progress bar on posters/list rows. Only started/finished movies have a row, so this is small. */
    val movieProgress: StateFlow<Map<Long, PlaybackProgressEntity>> = ctx
        .flatMapLatest { c -> if (c.profileId < 0) flowOf(emptyList()) else progressDao.observeMovieProgress(c.profileId) }
        .map { list -> list.associateBy { it.itemId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val selectedProgress: StateFlow<PlaybackProgressEntity?> = combine(_selectedMovie, ctx) { m, c -> m to c }
        .flatMapLatest { (m, c) ->
            if (m == null) flowOf(null) else progressDao.observe(c.profileId, MediaType.MOVIE, m.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * Set while this view model is serving More -> Favourites or More -> History rather than the
     * browse section. Those screens are one folder each: the selection is theirs to fix, and it must
     * not be persisted as the remembered category.
     */
    private var lockedKey: LiveKey? = null

    /** What the browse section was showing before the pin, so [unlock] can put it back. */
    private var previousKey: LiveKey? = null

    fun lock(key: LiveKey) {
        if (lockedKey == null) previousKey = _selected.value
        lockedKey = key
        _selected.value = key
    }

    /**
     * Release the pin and put the browse section back where it was.
     *
     * **This is not optional bookkeeping.** On the television this view model is a single instance
     * shared between the browse section and the More screens, so a pin that outlived the screen that
     * took it froze the section's category rail — focusable, but every click a no-op. The screen that
     * locks therefore unlocks on dispose.
     */
    fun unlock() {
        val previous = previousKey ?: return
        lockedKey = null
        previousKey = null
        _selected.value = previous
    }

    /** The user picks [key] ([remember]); a jump to an item's own category passes false. */
    fun select(key: LiveKey, remember: Boolean = true) {
        if (lockedKey != null) return
        if (remember) categoryMemory.picked(key)
        _selected.value = key
        // Core's lazy-catalogue drain fills categories in the provider's order; tell it the user is
        // here so this one is served next. A no-op for every playlist that was not
        // lazily added, and for a category that is already complete.
        if (key is LiveKey.Folder) {
            viewModelScope.launch { runCatching { catalogPriority.requestFirst(key.id) } }
        } else {
            catalogPriority.clear()
        }
    }
    fun setSearchQuery(query: String) { _search.value = query }
    fun onMovieFocused(movie: MovieEntity) { _selectedMovie.value = movie }

    /** Search's "Go to movie": the titles scroll to [reveal] and focus it, then call [revealDone]. */
    private val _reveal = MutableStateFlow<tv.own.owntv.features.search.Reveal?>(null)
    val reveal: StateFlow<tv.own.owntv.features.search.Reveal?> = _reveal.asStateFlow()

    /** Open [movie] where it lives: its own category, or All movies when that category is not in the
     *  rail or the movie is not in it. It becomes the selected title (Cinematic's top shows it). */
    fun revealMovie(movie: MovieEntity) {
        _search.value = ""
        _selectedMovie.value = movie
        viewModelScope.launch {
            val c = ctx.first { it.profileId >= 0 }
            val sort = settings.sortMovies.first()
            val folder = movie.categoryId?.let { LiveKey.Folder(it) }
            val inRail = folder != null &&
                kotlinx.coroutines.withTimeoutOrNull(2_000) { railItems.first { list -> list.any { it.key == folder } } } != null
            for (key in listOfNotNull(folder.takeIf { inRail }, LiveKey.All)) {
                val position = pagingSource(key, c, "", sort).positionOf(movie.id, { it.id }) ?: continue
                if (lockedKey == null) select(key, remember = false) // the title was chosen, not the category
                _reveal.value = tv.own.owntv.features.search.Reveal(key, movie.id, position)
                return@launch
            }
        }
    }

    fun revealDone() { _reveal.value = null }

    /**
     * Manual "Refetch TMDB details": clear this movie's cached match/details (incl. a 7-day
     * negative cache) and re-trigger [resolveMovie] for the focused movie via the meta-refresh tick.
     */
    fun refetchMovieMeta(movie: MovieEntity) {
        viewModelScope.launch {
            runCatching { metadata.clearMovie(movie) }
            resolvedMeta.remove(movie.id)
            _cachedPosters.value = _cachedPosters.value - movie.id
            _metaRefreshTick.value++
        }
    }

    /**
     * Prefill for the "Set TMDB name" dialog: the saved override if any, else the cleaned
     * provider title. [hasOverride] drives the dialog's Clear button.
     */
    data class TmdbNamePrefill(val title: String, val year: Int?, val hasOverride: Boolean)

    suspend fun movieTmdbNamePrefill(movie: MovieEntity): TmdbNamePrefill {
        metadata.movieOverride(movie)?.let { return TmdbNamePrefill(it.title, it.year, hasOverride = true) }
        val norm = tv.own.owntv.core.metadata.TitleNormalizer.normalize(movie.name)
        return TmdbNamePrefill(norm.query, movie.year ?: norm.year, hasOverride = false)
    }

    /** Save the hand-typed override and force a re-resolve under the new query. */
    fun setMovieTmdbName(movie: MovieEntity, title: String, year: Int?) {
        viewModelScope.launch {
            runCatching { metadata.setMovieOverride(movie, title, year) }
            resolvedMeta.remove(movie.id)
            _metaRefreshTick.value++
        }
    }

    /** Remove the override and re-resolve with the cleaned provider title. */
    fun clearMovieTmdbName(movie: MovieEntity) {
        viewModelScope.launch {
            runCatching { metadata.clearMovieOverride(movie) }
            resolvedMeta.remove(movie.id)
            _metaRefreshTick.value++
        }
    }

    /** The user's resume preference (Always / Ask / Never) — the screen drives the prompt. */
    val resumeMode: StateFlow<SettingsRepository.ResumeMode> = settings.resumeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsRepository.ResumeMode.ASK)

    /** Saved resume position for [movie] (0 when none) — used by the screen to decide the prompt. */
    suspend fun savedPositionMs(movie: MovieEntity): Long =
        currentProfileId()?.let { progressDao.get(it, MediaType.MOVIE, movie.id)?.positionMs ?: 0 } ?: 0

    /** Global "External player" toggle — screens must NOT open the fullscreen in-app player when on
     *  (mounting it spins up an mpv instance even though play() branched to the external app). */
    val externalPlayerOn: StateFlow<Boolean> = settings.externalPlayerMovies
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _openFailed = kotlinx.coroutines.flow.MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    /** A film whose playable link could not be made (a Stalker portal that would not answer). */
    val openFailed: kotlinx.coroutines.flow.SharedFlow<Unit> = _openFailed

    /** Stalker movies resolve to a real URL at play time; anything else returns streamUrl as-is.
     *  Null = resolve failed (portal/auth error), already reported — the caller should not start playback. */
    private suspend fun resolvedUrlOrNull(movie: MovieEntity): String? {
        if (tv.own.owntv.core.jellyfin.isJellyfinCatalogItem(movie.streamUrl)) return null
        val source = sourceDao.getById(movie.sourceId)
        if (!streamUrlResolver.needsResolve(source)) return movie.streamUrl
        return try {
            streamUrlResolver.resolve(source!!, movie.streamUrl, vod = true, movieId = movie.remoteId)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "stalker resolve failed movieId=${movie.id}", e)
            _openFailed.tryEmit(Unit)
            null
        }
    }

    /** Long-press "Play with external player" — always external, regardless of the global toggle. */
    fun playExternal(movie: MovieEntity) {
        viewModelScope.launch {
            val pid = currentProfileId()
            if (pid != null && (!tv.own.owntv.core.content.AdultCategoryClassifier.allows(pid, movie.categoryId, profileDao, categoryDao) || customize.sealsCategory(pid, movie.categoryId))) return@launch
            Log.d(TAG, "playExternal movieId=${movie.id}")
            val url = resolvedUrlOrNull(movie) ?: return@launch
            val source = sourceDao.getById(movie.sourceId)
            externalPlayerLauncher.launch(
                url = url,
                title = movie.name,
                userAgent = source?.userAgent,
                httpHeaders = SourceOverrides.headersWithReferer(movie.httpHeaders, source),
                startPositionMs = savedPositionMs(movie),
            )
            if (pid != null && settings.savesHistory(pid, MediaType.MOVIE)) {
                runCatching {
                    historyDao.record(WatchHistoryEntity(profileId = pid, mediaType = MediaType.MOVIE, itemId = movie.id))
                }.onFailure { t -> Log.w(TAG, "external play history record failed movieId=${movie.id} profile=$pid", t) }
            }
        }
    }

    fun play(movie: MovieEntity, startPositionMs: Long = 0) {
        viewModelScope.launch {
            val pid = currentProfileId()
            if (pid != null && (!tv.own.owntv.core.content.AdultCategoryClassifier.allows(pid, movie.categoryId, profileDao, categoryDao) || customize.sealsCategory(pid, movie.categoryId))) return@launch
            // External player (global toggle): hand the stream URL to an external app and skip the
            // in-app engine entirely. History is still recorded (recently-watched); resume position
            // and the playing-movie HUD/progress tick are intentionally not — the external app owns
            // playback and OwnTV can't observe it.
            // A protected item cannot go to an external player: no standard intent extra
            // carries a licence URL, so the other app would open it and fail on the first segment.
            // Play it here instead, where the licence request can actually be made.
            val jellyfin = tv.own.owntv.core.jellyfin.isJellyfinCatalogItem(movie.streamUrl)
            if (!jellyfin && settings.externalPlayerMovies.first() && movie.drmConfig == null) {
                Log.d(TAG, "play movieId=${movie.id} -> external player")
                val url = resolvedUrlOrNull(movie) ?: return@launch
                val source = sourceDao.getById(movie.sourceId)
                externalPlayerLauncher.launch(
                    url = url,
                    title = movie.name,
                    userAgent = source?.userAgent,
                    httpHeaders = SourceOverrides.headersWithReferer(movie.httpHeaders, source),
                    startPositionMs = startPositionMs, // the screen's Resume / Start over answer
                )
                if (pid != null && settings.savesHistory(pid, MediaType.MOVIE)) {
                    runCatching {
                        historyDao.record(WatchHistoryEntity(profileId = pid, mediaType = MediaType.MOVIE, itemId = movie.id))
                    }.onFailure { t -> Log.w(TAG, "external play history record failed movieId=${movie.id} profile=$pid", t) }
                }
                return@launch
            }
            val source = sourceDao.getById(movie.sourceId)
            val sourceUa = source?.userAgent
            // Stalker: mint the playable URL right before playback (create_link, type=vod). The stored
            // streamUrl stays the cmd — it's the item's identity (engine pins, downloads, history).
            val playUrl = if (jellyfin) movie.streamUrl else resolvedUrlOrNull(movie) ?: return@launch
            Log.d(TAG, "play movieId=${movie.id} profile=$pid startPositionMs=$startPositionMs")
            val pinKey = tv.own.owntv.core.player.enginePinKey(movie.sourceId, "MOVIE", movie.remoteId)
            player.play(
                playUrl,
                title = movie.name,
                year = movie.year?.toString(),
                isLive = false,
                startPositionMs = startPositionMs,
                userAgent = sourceUa,
                httpHeaders = SourceOverrides.headersWithReferer(movie.httpHeaders, source),
                vodEngineOverride = SourceOverrides.vodEngineOf(source),
                drmConfig = movie.drmConfig,
                manifestType = movie.manifestType,
                // Engine pins key on this, not on playUrl (a Stalker playUrl is minted per play).
                contentKey = pinKey,
                jellyfinSourceId = source?.id?.takeIf { jellyfin },
                // A Stalker create_link URL dies before a long film ends; give the player a way to
                // mint a fresh one instead of retrying the expired link. Null for M3U/Xtream, which also
                // clears any provider the previous item left on the player.
                reconnectProvider = if (streamUrlResolver.needsResolve(source)) {
                    tv.own.owntv.core.stalker.ReconnectUrlProvider {
                        runCatching { streamUrlResolver.resolve(source!!, movie.streamUrl, vod = true, movieId = movie.remoteId) }
                            .onFailure { Log.w(TAG, "stalker VOD reconnect resolve failed movieId=${movie.id}", it) }
                            .getOrNull()
                    }
                } else null,
            )
            _playingMovie.value = movie
            playingRef = pid?.let { PlayingRef(movie, it, pinKey) }
            // Before any lookup: the film's downloaded subtitles are restored as soon as it has loaded.
            val subtitleItem = pid?.let { subtitleController.setMovie(it, movie, null); subtitleController.current.value }
            // The film's TMDB details, looked up after playback has started: its title art for the
            // player bar, and its tmdbId as a stronger match for the OpenSubtitles search.
            val details = runCatching { metadata.resolveMovie(movie) }.getOrNull()
            player.setTitleLogo(pinKey, tv.own.owntv.core.metadata.MetadataImages.logo(details?.logoPath))
            subtitleController.addTmdbId(subtitleItem, details?.tmdbId?.toLong())
            if (pid != null && settings.savesHistory(pid, MediaType.MOVIE)) {
                runCatching {
                    historyDao.record(WatchHistoryEntity(profileId = pid, mediaType = MediaType.MOVIE, itemId = movie.id))
                }.onFailure { t ->
                    Log.w(TAG, "play history record failed movieId=${movie.id} profile=$pid", t)
                }
            }
        }
    }

    suspend fun playByIdAsync(movieId: Long, startPositionMs: Long = 0, onInternal: () -> Unit = {}): Boolean {
        val movie = movieDao.getById(movieId) ?: return false
        play(movie, startPositionMs)
        if (!settings.externalPlayerMovies.first() || movie.drmConfig != null ||
            tv.own.owntv.core.jellyfin.isJellyfinCatalogItem(movie.streamUrl)) onInternal()
        return true
    }

    /** Download states for the currently visible movies, keyed by movie id. */
    val downloadStates: StateFlow<Map<Long, DownloadEntity>> = ctx
        .flatMapLatest { c -> if (c.profileId < 0) flowOf(emptyList()) else downloadManager.observe(c.profileId) }
        .map { list -> list.filter { it.mediaType == MediaType.MOVIE }.associateBy { it.itemId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun download(movie: MovieEntity) {
        viewModelScope.launch {
            val pid = currentProfileId() ?: return@launch
            if (!tv.own.owntv.core.content.AdultCategoryClassifier.allows(pid, movie.categoryId, profileDao, categoryDao) || customize.sealsCategory(pid, movie.categoryId)) return@launch
            downloadManager.enqueue(
                profileId = pid,
                mediaType = MediaType.MOVIE,
                itemId = movie.id,
                title = movie.name,
                posterUrl = movie.posterUrl,
                streamUrl = movie.streamUrl,
                relativeDir = MediaFolders.MOVIES,
                fileName = "${StorageAccess.sanitize(movie.name)}.${movie.containerExt ?: StorageAccess.extOf(movie.streamUrl)}",
            )
        }
    }

    /** Downloaded OpenSubtitles subtitles for this movie (long-press "Delete subtitles" popup). */
    suspend fun downloadedSubtitles(movie: MovieEntity): List<tv.own.owntv.core.database.dao.LinkedSubtitle> =
        subtitleController.downloadsForMovie(movie)

    fun deleteSubtitle(cacheId: Long) {
        viewModelScope.launch { subtitleController.deleteCached(cacheId) }
    }

    fun toggleFavorite(movie: MovieEntity) {
        viewModelScope.launch {
            val pid = currentProfileId() ?: return@launch
            if (favoriteIds.value.contains(movie.id)) userDataWriter.removeFavorite(pid, MediaType.MOVIE, movie.id)
            else favoriteDao.add(FavoriteEntity(profileId = pid, mediaType = MediaType.MOVIE, itemId = movie.id))
            refreshList() // the Favorites category uses a manual PagingSource — force a rebuild
        }
    }

    /** Hide a category by its rail key (undo via Settings → Customize). */
    fun hideCategory(key: LiveKey) {
        viewModelScope.launch {
            categoryEditor.hide(currentProfileId() ?: return@launch, MediaType.MOVIE, key)
        }
    }

    /** The content_order / movedFromOrigin context behind a rail key, or null for All / Favorites / History. */
    private fun categoryContextKey(key: LiveKey): String? = when (key) {
        is LiveKey.Folder -> folderContextKeys.value[key.id]
        is LiveKey.Custom -> key.id
        else -> null
    }

    /** What restoring [key]'s category to the playlist default would undo (empty when nothing). */
    suspend fun categoryRestorePlan(key: LiveKey): CategoryRestorePlan {
        val contextKey = categoryContextKey(key) ?: return CategoryRestorePlan()
        val pid = currentProfileId() ?: return CategoryRestorePlan()
        return planCategoryRestore(customize, contentOrderDao, pid, MediaType.MOVIE, contextKey, customCategoryDao) {
            when (key) {
                is LiveKey.Folder -> movieDao.snapshotByCategoryManual(key.id, pid, contextKey, false, Int.MAX_VALUE)
                    .mapTo(HashSet()) { CustomizeKeys.movie(it) }
                else -> customCategoryDao.allItemKeys(pid, MediaType.MOVIE, contextKey, custom.value.foldersOf(contextKey))
            }
        }
    }

    /** Back to the playlist's order and contents (see [restoreCategoryToDefault]). */
    fun restoreCategory(key: LiveKey) {
        val contextKey = categoryContextKey(key) ?: return
        viewModelScope.launch {
            val pid = currentProfileId() ?: return@launch
            restoreCategoryToDefault(customize, contentOrderDao, pid, MediaType.MOVIE, contextKey, categoryRestorePlan(key))
        }
    }

    fun enterCategoryMoveMode(key: LiveKey) {
        if (key !is LiveKey.Folder && key !is LiveKey.Custom) return
        viewModelScope.launch {
            val c = ctx.first { it.profileId >= 0 }
            _categoryMoveState.value = categoryEditor.beginMove(
                profileId = c.profileId,
                sourceIds = c.sourceIds,
                type = MediaType.MOVIE,
                alphabetical = sortMode.value == SettingsRepository.SortMode.ALPHA,
                key = key,
            )
        }
    }

    fun moveCategory(from: Int, to: Int) {
        val s = _categoryMoveState.value ?: return
        if (from !in s.rows.indices || to !in s.rows.indices || from == to) return
        val rows = s.rows.toMutableList().apply { add(to, removeAt(from)) }
        _categoryMoveState.value = s.copy(rows = rows, activeIndex = to, targetKey = rows[to].key, carried = s.carried + s.rows[from].key)
    }

    fun commitCategoryMove() {
        val s = _categoryMoveState.value ?: return
        _categoryMoveState.value = null
        viewModelScope.launch {
            val pid = currentProfileId() ?: return@launch
            customize.saveCategoryMove(pid, MediaType.MOVIE, s.keys, s.carried)
        }
    }

    fun cancelCategoryMove() {
        _categoryMoveState.value = null
    }

    /** ≥95% of duration watched = completed (mirrors SeriesViewModel.isEpisodeCompleted). */
    fun isMovieCompleted(p: PlaybackProgressEntity): Boolean =
        p.durationMs > 0 && p.positionMs >= (p.durationMs * 0.95f).toLong()

    /** Mark a movie as watched (shows ✓) without playing it — same synthetic 1ms/1ms sentinel trick used
     *  for episodes (satisfies the ≥95% completed rule while keeping Play restarting from ~0). */
    fun markMovieWatched(movie: MovieEntity) {
        viewModelScope.launch {
            val pid = currentProfileId() ?: return@launch
            progressDao.save(
                PlaybackProgressEntity(profileId = pid, mediaType = MediaType.MOVIE, itemId = movie.id, positionMs = 1L, durationMs = 1L),
            )
        }
    }

    /** Mark a movie as unwatched — clears its resume position (removes the ✓ and any progress bar). */
    fun markMovieUnwatched(movie: MovieEntity) {
        viewModelScope.launch {
            val pid = currentProfileId() ?: return@launch
            userDataWriter.clearProgress(pid, MediaType.MOVIE, movie.id)
        }
    }

    /**
     * True while the player still holds the movie [ref] was pinned for. Matches on the stable engine
     * pin key; rows with no `remoteId` have no such key and fall back to the stream URL, which for
     * those rows is exactly as stable as it always was (see `enginePinKey`).
     */
    private fun playerIsOn(ref: PlayingRef): Boolean =
        if (ref.contentKey != null) player.currentMediaContentKey == ref.contentKey
        else player.currentMediaUrl != null && player.currentMediaUrl == ref.movie.streamUrl

    /** The category of the film the player is on now, if it is one of ours. */
    fun playingCategoryId(): Long? = playingRef?.takeIf { !player.isLiveContent && playerIsOn(it) }?.movie?.categoryId

    /** Persist the resume position if the player is still on the movie we started. */
    fun saveProgressNow() {
        val ref = playingRef ?: return
        val m = ref.movie
        if (player.isLiveContent || !playerIsOn(ref)) return
        val dur = player.duration.value
        val pos = skip.savedPosition(player.position.value, dur)
        if (pos > 0 && dur > 0) {
            viewModelScope.launch {
                // The position belongs to the profile that started playback. If the user switched
                // profiles mid-film, drop it rather than writing it into the new profile's list.
                val pid = currentProfileId() ?: return@launch
                if (pid != ref.profileId) return@launch
                val moved = runCatching {
                    resumeSaver.save(
                        PlaybackProgressEntity(profileId = pid, mediaType = MediaType.MOVIE, itemId = m.id, positionMs = pos, durationMs = dur),
                    )
                }.onFailure { t ->
                    Log.w(TAG, "saveProgressNow progress save failed movieId=${m.id} profile=$pid", t)
                }.getOrDefault(true)
                if (!moved) return@launch // paused where it was last saved
                Log.d(TAG, "saveProgressNow movieId=${m.id} profile=$pid positionMs=$pos durationMs=$dur")
                launcherIntegrationRepository.publishMovieProgress(pid, m.id, pos, dur)
            }
        }
    }

    private suspend fun currentProfileId(): Long? {
        val preferred = settings.activeProfileId.first()
        return if (preferred >= 0) profileDao.resolveExistingProfileId(preferred) else null
    }

    fun enterMoveMode(movie: MovieEntity, key: LiveKey) {
        viewModelScope.launch {
            val pid = currentProfileId() ?: return@launch
            val contextKey = when (key) {
                is LiveKey.Folder -> folderContextKeys.value[key.id] ?: return@launch
                is LiveKey.Custom -> key.id
                LiveKey.Favorites -> ContentOrderEntity.FAV_CONTEXT
                else -> return@launch
            }
            val alpha = sortMode.value == SettingsRepository.SortMode.ALPHA
            val items = when (key) {
                is LiveKey.Folder -> movieDao.snapshotByCategoryManual(key.id, pid, contextKey, alpha, 5000)
                is LiveKey.Custom -> customCategoryDao.listMovies(pid, key.id, ctx.value.sourceIds.ifEmpty { listOf(-1L) }, custom.value.foldersOf(key.id), sortMode.value, 5000)
                LiveKey.Favorites -> movieDao.snapshotFavoritesManual(pid, contextKey, ctx.value.sourceIds.ifEmpty { listOf(-1L) }, 5000)
                LiveKey.History, LiveKey.All -> return@launch
            }
            val idx = items.indexOfFirst { it.id == movie.id }
            if (idx < 0) return@launch
            _moveState.value = MovieMoveState(items, idx, contextKey)
        }
    }

    /** Takes the item being moved out and puts it back at [target]; the rest close up around it. */
    /** Takes the item at [from] out and puts it back at [to]; the rest close up around it. */
    fun move(from: Int, to: Int) {
        val s = _moveState.value ?: return
        if (from !in s.items.indices || to !in s.items.indices || from == to) return
        val list = s.items.toMutableList().apply { add(to, removeAt(from)) }
        _moveState.value = s.copy(items = list, activeIndex = to, carried = s.carried + s.items[from].id)
    }

    fun commitMove() {
        val s = _moveState.value ?: return
        _moveState.value = null
        viewModelScope.launch {
            val pid = currentProfileId() ?: return@launch
            contentOrderDao.saveMove(pid, MediaType.MOVIE, s.contextKey, s.items.map { it.id }, s.carried)
        }
    }

    fun cancelMove() {
        _moveState.value = null
    }

    /** Hide the movie from all lists (undo via Settings → Customize → Hidden items). */
    fun hideMovie(movie: MovieEntity) {
        if (_selectedMovie.value?.id == movie.id) _selectedMovie.value = null
        viewModelScope.launch {
            val pid = currentProfileId() ?: return@launch
            customize.setItemHidden(pid, MediaType.MOVIE, CustomizeKeys.movie(movie), movie.name, true)
        }
    }

    fun removeFromHistory(movieId: Long) {
        viewModelScope.launch {
            val pid = currentProfileId() ?: return@launch
            userDataWriter.removeHistory(pid, MediaType.MOVIE, movieId)
            userDataWriter.clearProgress(pid, MediaType.MOVIE, movieId)
            refreshList() // the History category uses a manual PagingSource — force a rebuild
        }
    }

    private fun pagingSource(key: LiveKey, c: Ctx, query: String, sort: SettingsRepository.SortMode, cust: SectionCustomizations = custom.value): PagingSource<Int, MovieEntity> {
        val ids = c.sourceIds.ifEmpty { listOf(-1L) }
        val playlist = sort == SettingsRepository.SortMode.PLAYLIST
        val rating = sort == SettingsRepository.SortMode.RATING
        val dateAdded = sort == SettingsRepository.SortMode.DATE_ADDED
        return if (query.isBlank()) when (key) {
            // Catch-up is a Live TV-only rail (channels have archives, movies don't), but the rail model
            // is shared across all three sections — so it degrades to All here rather than existing.
            LiveKey.All, LiveKey.Catchup -> when {
                rating -> movieDao.pagingAllRating(ids)
                playlist -> movieDao.pagingAllOriginal(ids)
                dateAdded -> movieDao.pagingAllDateAdded(ids)
                else -> movieDao.pagingAll(ids)
            }
            LiveKey.Favorites -> movieDao.pagingFavoritesManual(c.profileId, ContentOrderEntity.FAV_CONTEXT, ids)
            LiveKey.History -> movieDao.pagingHistory(c.profileId, ids)
            is LiveKey.Custom -> customCategoryDao.pageMovies(c.profileId, key.id, ids, cust.foldersOf(key.id), sort)
            is LiveKey.Folder -> {
                val ctxKey = folderContextKeys.value[key.id] ?: ""
                when {
                    rating -> movieDao.pagingByCategoryRating(key.id)
                    dateAdded -> movieDao.pagingByCategoryDateAdded(key.id)
                    // Fast path: no manual order in this folder → the plain indexed query has
                    // the identical order without the join-sort.
                    ctxKey !in orderedContexts.value -> if (playlist) movieDao.pagingByCategory(key.id) else movieDao.pagingByCategoryAlpha(key.id)
                    else -> movieDao.pagingByCategoryManual(key.id, c.profileId, ctxKey, alpha = !playlist)
                }
            }
        } else when (key) {
            LiveKey.All, LiveKey.Catchup ->
                if (dateAdded) movieDao.searchAllDateAdded(nameKeyOf(query), ids)
                else movieDao.searchAll(nameKeyOf(query), ids)
            LiveKey.Favorites -> movieDao.searchFavorites(nameKeyOf(query), c.profileId, ids)
            LiveKey.History -> movieDao.searchHistory(nameKeyOf(query), c.profileId, ids)
            is LiveKey.Custom -> customCategoryDao.findMovies(query, c.profileId, key.id, ids, cust.foldersOf(key.id))
            is LiveKey.Folder ->
                if (dateAdded) movieDao.searchInCategoryDateAdded(nameKeyOf(query), key.id)
                else movieDao.searchInCategory(nameKeyOf(query), key.id)
        }
    }

    private fun countFlow(key: LiveKey, c: Ctx, hiddenCats: Set<Long>, sealedCats: Set<Long>, linked: Map<String, List<Long>>): Flow<Int> =
        movieCountFlow(key, c.profileId, c.sourceIds, hiddenCats, movieDao, customCategoryDao, { linked[it].orEmpty() }, sealedCats)

    // "Remember last category — Movies" (Settings → Browsing & lists, on by default), each profile its own.
    // Only a category the user picks is saved; the restore runs at start and again after each profile or
    // playlist switch, as this view model outlives both. Declared LAST so railItems is already assigned.
    private val categoryMemory = tv.own.owntv.features.live.LiveCategoryMemory(viewModelScope) {
        settings.setLastMoviesCategory(it.serialize())
    }

    init {
        viewModelScope.launch {
            ctx.filter { it.profileId >= 0 }
                .distinctUntilChanged { a, b -> a.profileId == b.profileId && a.sourceIds == b.sourceIds }
                .collect {
                    categoryMemory.restore(
                        stored = { if (settings.rememberCategoryMovies.first()) settings.lastMoviesCategory.first() else null },
                        // A folder of the new profile's playlists may take a moment to reach the rail.
                        rail = {
                            val wanted = parseLiveKey(settings.lastMoviesCategory.first())
                            kotlinx.coroutines.withTimeoutOrNull(RESTORE_WAIT_MS) {
                                railItems.first { list -> wanted == null || list.any { it.key == wanted } }
                            } ?: railItems.value
                        },
                        show = { key -> if (lockedKey != null) previousKey = key else _selected.value = key },
                    )
                }
        }
    }

    private companion object {
        /** How long the restore waits for the remembered folder to reach a new rail. */
        const val RESTORE_WAIT_MS = 5_000L
        const val TAG = "OwnTVHome"
        val defaultRail = listOf(
            LiveRailItem(LiveKey.Favorites, icon = OwnTVIcon.FAVORITE),
            LiveRailItem(LiveKey.History, icon = OwnTVIcon.HISTORY),
            LiveRailItem(LiveKey.All),
        )
    }
}
