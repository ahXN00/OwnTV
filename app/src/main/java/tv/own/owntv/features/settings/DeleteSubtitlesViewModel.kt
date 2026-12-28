package tv.own.owntv.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import tv.own.owntv.core.database.dao.LinkedSubtitle
import tv.own.owntv.core.settings.SettingsRepository
import tv.own.owntv.core.subtitles.SubtitleController

/** Backs the "Delete subtitles" screen: downloaded subs per Movies/Series, with delete. */
class DeleteSubtitlesViewModel(
    private val controller: SubtitleController,
    settings: SettingsRepository,
) : ViewModel() {

    enum class Section(val mediaType: String) {
        MOVIES("MOVIE"), SERIES("SERIES")
    }

    private val _section = MutableStateFlow(Section.MOVIES)
    val section: StateFlow<Section> = _section.asStateFlow()

    private val _items = MutableStateFlow<List<LinkedSubtitle>>(emptyList())
    val items: StateFlow<List<LinkedSubtitle>> = _items.asStateFlow()

    /** Counts per section for the toggle labels + empty states. */
    private val _movieCount = MutableStateFlow(0)
    val movieCount: StateFlow<Int> = _movieCount.asStateFlow()
    private val _seriesCount = MutableStateFlow(0)
    val seriesCount: StateFlow<Int> = _seriesCount.asStateFlow()

    private var loadJob: Job? = null

    init {
        // Again on every profile change: this view model outlives a switch, and the list is per profile.
        viewModelScope.launch {
            settings.activeProfileId.distinctUntilChanged().collect {
                _items.value = emptyList()
                _movieCount.value = 0
                _seriesCount.value = 0
                refresh()
            }
        }
    }

    fun selectSection(section: Section) {
        _section.value = section
        refresh()
    }

    fun deleteOne(item: LinkedSubtitle) {
        viewModelScope.launch {
            controller.deleteCached(item.cacheId)
            refresh()
        }
    }

    fun deleteAll() {
        viewModelScope.launch { controller.deleteAllDownloads(); refresh() }
    }

    fun deleteAllMovies() {
        viewModelScope.launch { controller.deleteAllForType(Section.MOVIES.mediaType); refresh() }
    }

    fun deleteAllSeries() {
        viewModelScope.launch { controller.deleteAllForType(Section.SERIES.mediaType); refresh() }
    }

    private fun refresh() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _movieCount.value = controller.downloadsForType(Section.MOVIES.mediaType).size
            _seriesCount.value = controller.downloadsForType(Section.SERIES.mediaType).size
            _items.value = controller.downloadsForType(_section.value.mediaType)
        }
    }
}
