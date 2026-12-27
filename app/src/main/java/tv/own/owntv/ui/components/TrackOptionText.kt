package tv.own.owntv.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import tv.own.owntv.R
import tv.own.owntv.player.TrackLabelKind
import tv.own.owntv.player.TrackOption
import java.util.Locale

/**
 * Final player presentation for an engine-owned track row. Engines expose raw labels, language
 * codes and stable ordinals; only this Compose mapper supplies localized fallback and source words.
 */
@Composable
fun TrackOption.displayLabel(): String {
    val configuration = LocalResources.current.configuration
    val locale = if (configuration.locales.isEmpty) Locale.ENGLISH else configuration.locales[0]
    val raw = label.takeIf { it.isNotBlank() }
    val language = lang
        ?.takeIf { it.isNotBlank() && !it.equals("und", ignoreCase = true) }
        ?.let { code ->
            runCatching { Locale.forLanguageTag(code).getDisplayLanguage(locale) }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: code.uppercase(locale)
        }
    val fallback = when (labelKind) {
        TrackLabelKind.AUDIO -> stringResource(R.string.player_audio_track_number, displayNumber())
        TrackLabelKind.SUBTITLE -> stringResource(R.string.player_subtitle_track_number, displayNumber())
    }
    // External subs already carry their source in the raw label's `OS_`/`LOCAL_` prefix (see
    // SubtitleTrackLabel), so appending a source word here would state it twice on every row.
    val name = raw ?: language ?: fallback
    if (!teletext) return name
    // The same language can come twice, once for the hard of hearing.
    val teletextName = stringResource(R.string.player_teletext_track, name)
    return if (!hearingImpaired) teletextName
    else teletextName + stringResource(R.string.player_metadata_separator) + stringResource(R.string.player_subtitles_sdh)
}

/** From 1. A teletext subtitle has no place among the other tracks, only mpv's own number. */
private fun TrackOption.displayNumber(): Int = if (teletext) mpvId else (typeIndex.takeIf { it >= 0 } ?: mpvId) + 1
