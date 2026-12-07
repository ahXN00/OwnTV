package tv.own.owntv.features.files

import android.graphics.Bitmap
import android.text.format.Formatter
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import tv.own.owntv.R
import tv.own.owntv.core.files.AudioDetails
import tv.own.owntv.core.files.AudioTags
import tv.own.owntv.core.files.LocalFile
import tv.own.owntv.core.files.LocalFileKind
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.ui.stage.StageButton
import tv.own.owntv.ui.stage.StageFocus
import tv.own.owntv.ui.stage.StageSurface
import tv.own.owntv.ui.stage.stageGlass
import tv.own.owntv.ui.theme.StageColors
import tv.own.owntv.ui.theme.mpx
import tv.own.owntv.ui.theme.stageAccent
import tv.own.owntv.ui.theme.stageText

@Composable
internal fun FilesCard(
    file: LocalFile,
    media: FilesMediaPreview,
    grid: Boolean,
    selected: Boolean,
    folderCover: LocalFile?,
    onlineCovers: Boolean,
    badge: String?,
    onSelectedArtwork: (Bitmap) -> Unit,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val radius = 16.mpx
    val shape = RoundedCornerShape(radius)
    val idle = if (selected) {
        Modifier.background(stageAccent.accent.copy(alpha = .14f), shape)
    } else {
        Modifier.stageGlass(radius)
    }
    val context = LocalContext.current
    val bitmap = key(file, folderCover, onlineCovers) {
        produceState<Bitmap?>(null) {
            value = if (file.kind == LocalFileKind.AUDIO) {
                val tags = AudioDetails.tags(context, file)
                media.audioArtwork(context, tags, folderCover, onlineCovers)
                    ?: media.thumbnail(file)
            } else {
                media.thumbnail(file)
            }
        }
    }.value
    if (selected && file.kind == LocalFileKind.AUDIO && bitmap != null) {
        SideEffect { onSelectedArtwork(bitmap) }
    }
    StageSurface(
        onClick = onClick,
        radius = radius,
        modifier = modifier.fillMaxWidth(),
        focusStyle = StageFocus.FX,
        idle = idle,
        onLongClick = onLongClick,
    ) { focused ->
        val text = if (focused) StageColors.FxText else StageColors.Text
        val muted = if (focused) StageColors.FxText.copy(alpha = .82f) else StageColors.Muted
        if (grid) {
            Column(Modifier.fillMaxWidth().padding(5.mpx)) {
                FilesArtwork(file, bitmap, Modifier.fillMaxWidth().aspectRatio(2f), showFormat = true)
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.mpx, vertical = 13.mpx),
                    horizontalArrangement = Arrangement.spacedBy(8.mpx),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(file.name, Modifier.weight(1f), color = text, style = stageText(23, 650),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    badge?.let {
                        Text(it, Modifier.weight(0.35f, fill = false), color = muted, style = stageText(16, 650),
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        } else {
            Row(
                Modifier.fillMaxWidth().height(84.mpx).padding(horizontal = 10.mpx),
                horizontalArrangement = Arrangement.spacedBy(14.mpx),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilesArtwork(file, bitmap, Modifier.width(92.mpx).height(57.mpx), compact = true)
                Text(file.name, Modifier.weight(1f), color = text, style = stageText(23, 650),
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                val detail = badge ?: file.sizeBytes?.let { Formatter.formatFileSize(context, it) }
                detail?.let {
                    Text(it, color = muted, style = stageText(18, 550),
                        modifier = Modifier.padding(end = 9.mpx), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
internal fun FilesDetails(
    file: LocalFile,
    media: FilesMediaPreview,
    sidecarSubtitles: Boolean,
    audioArtwork: Bitmap?,
    onOpen: () -> Unit,
    onActions: () -> Unit,
    openFocus: FocusRequester,
    fileFocus: FocusRequester,
    modifier: Modifier = Modifier,
) = key(file) {
    val context = LocalContext.current
    val directory = file.kind == LocalFileKind.FOLDER
    val audio = file.kind == LocalFileKind.AUDIO
    val details by produceState<FilesMediaDetails?>(null, file) {
        if (!directory && !audio) {
            delay(150)
            value = media.details(file)
        }
    }
    val tags by produceState<AudioTags?>(null, file) {
        if (audio) {
            delay(150)
            value = AudioDetails.tags(context, file)
        }
    }
    val resolution = details?.let {
        val width = it.width ?: return@let null
        val height = it.height ?: return@let null
        buildString {
            append(width)
            append('×')
            append(height)
        }
    }
    val fields = listOfNotNull(
        file.extension.uppercase().takeIf { !directory && it.isNotEmpty() },
        resolution,
        (tags?.durationMs ?: details?.durationMs)?.let { android.text.format.DateUtils.formatElapsedTime(it / 1000) },
        file.sizeBytes?.let { Formatter.formatFileSize(context, it) },
    )
    val kindLabel = when (file.kind) {
        LocalFileKind.VIDEO -> R.string.player_stream_video
        LocalFileKind.AUDIO -> R.string.player_stream_audio
        else -> null
    }
    val separator = stringResource(R.string.sync_counts_separator)
    val title = tags?.title ?: file.name
    val artistAlbum = listOfNotNull(tags?.artist, tags?.album).joinToString(separator)
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    Column(modifier.stageGlass(30.mpx).padding(20.mpx)) {
        if (!directory && !audio) {
            FilesArtwork(file, media, Modifier.fillMaxWidth().aspectRatio(16f / 9f))
        }
        Column(
            Modifier.fillMaxWidth().padding(top = if (!directory && !audio) 16.mpx else 0.mpx),
            verticalArrangement = Arrangement.spacedBy(9.mpx),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.mpx)) {
                if (directory || audio) {
                    FilesArtwork(file, audioArtwork, Modifier.size(if (audio) 96.mpx else 70.mpx), compact = true)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.mpx)) {
                    kindLabel?.let { Text(stringResource(it), color = stageAccent.accent, style = stageText(17, 650)) }
                    Text(title, color = StageColors.Text, style = stageText(30, 800),
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (artistAlbum.isNotEmpty()) {
                        Text(artistAlbum, color = StageColors.Muted, style = stageText(18, 550),
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (fields.isNotEmpty()) {
                Text(fields.joinToString(separator), color = StageColors.Muted, style = stageText(18, 550),
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (title != file.name) Text(file.name, color = StageColors.Muted, style = stageText(16, 500),
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (sidecarSubtitles || details?.hasSubtitles == true) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.mpx), verticalAlignment = Alignment.CenterVertically) {
                    OwnTVIcon(OwnTVIcon.SUBTITLE, StageColors.Muted, Modifier.size(20.mpx))
                    Text(stringResource(R.string.player_tool_subtitles), color = StageColors.Muted, style = stageText(18, 550))
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 5.mpx),
                horizontalArrangement = Arrangement.spacedBy(10.mpx),
            ) {
                StageButton(
                    stringResource(if (directory) R.string.settings_key_open else R.string.content_play),
                    onOpen, modifier = Modifier.weight(1f).focusRequester(openFocus).focusProperties {
                        if (isLtr) left = fileFocus else right = fileFocus
                    }, height = 50.mpx, textSize = 19,
                    icon = if (directory) OwnTVIcon.FOLDER else OwnTVIcon.PLAY, tinted = true,
                )
                if (!directory) {
                    StageButton(stringResource(R.string.settings_key_actions), onActions,
                        modifier = Modifier.weight(1f), height = 50.mpx, textSize = 19)
                }
            }
        }
    }
}

@Composable
private fun FilesArtwork(
    file: LocalFile,
    media: FilesMediaPreview,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    showFormat: Boolean = false,
) = key(file) {
    val bitmap by produceState<Bitmap?>(null, file) { value = media.thumbnail(file) }
    FilesArtwork(file, bitmap, modifier, compact, showFormat)
}

@Composable
private fun FilesArtwork(
    file: LocalFile,
    bitmap: Bitmap?,
    modifier: Modifier,
    compact: Boolean = false,
    showFormat: Boolean = false,
) {
    val accent = stageAccent.accent
    val muted = StageColors.Muted
    val wash = StageColors.ControlFill
    val (icon, tint) = when (file.kind) {
        LocalFileKind.FOLDER -> OwnTVIcon.FOLDER to accent
        LocalFileKind.AUDIO -> OwnTVIcon.EQ to Color(0xFFAD8CDF)
        else -> OwnTVIcon.VIDEO to Color(0xFF79BBD6)
    }
    val shape = RoundedCornerShape(if (compact) 8.mpx else 12.mpx)
    Box(modifier.clip(shape).background(wash)) {
        if (bitmap != null) {
            Image(bitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.matchParentSize(),
                contentScale = if (file.kind == LocalFileKind.AUDIO) ContentScale.Fit else ContentScale.Crop)
        } else {
            Box(
                Modifier.matchParentSize().background(Brush.linearGradient(listOf(tint.copy(alpha = .27f), wash))),
                contentAlignment = Alignment.Center,
            ) {
                OwnTVIcon(icon, muted, Modifier.size(if (compact) 26.mpx else 53.mpx))
            }
        }
        if (showFormat && file.kind != LocalFileKind.FOLDER && file.extension.isNotEmpty()) {
            Box(
                Modifier.align(Alignment.BottomEnd).padding(8.mpx)
                    .background(Color.Black.copy(alpha = .74f), RoundedCornerShape(6.mpx))
                    .padding(horizontal = 8.mpx, vertical = 4.mpx),
            ) {
                Text(file.extension.uppercase(), color = Color.White, style = stageText(15, 700))
            }
        }
    }
}
