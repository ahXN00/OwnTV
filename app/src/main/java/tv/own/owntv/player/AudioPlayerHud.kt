package tv.own.owntv.player

import android.graphics.Bitmap
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import org.koin.compose.koinInject
import tv.own.owntv.R
import tv.own.owntv.core.files.AudioDetails
import tv.own.owntv.core.files.AudioLyrics
import tv.own.owntv.core.files.AudioTags
import tv.own.owntv.core.files.AudioWaveform
import tv.own.owntv.core.settings.SettingsRepository
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.ui.components.formatTimestamp
import tv.own.owntv.ui.format.localizedDecimal
import tv.own.owntv.ui.theme.OwnTVTheme
import tv.own.owntv.ui.theme.StagePalette
import tv.own.owntv.ui.theme.animationsOn
import kotlin.math.PI
import kotlin.math.sin

private val HudText = StagePalette.Dark.text
private val HudMuted = StagePalette.Dark.muted
private val HudDim = StagePalette.Dark.dim
private val HudBody = StagePalette.Dark.body

private enum class AudioTab { LYRICS, QUEUE, INFO }

@Composable
internal fun AudioPlayerHud(player: OwnTVPlayer, onMinimize: () -> Unit, onClose: () -> Unit) {
    val meta by player.currentMeta.collectAsStateWithLifecycle()
    val nav by player.nav.collectAsStateWithLifecycle()
    val queue by player.audioQueue.collectAsStateWithLifecycle()
    val shuffle by player.audioShuffle.collectAsStateWithLifecycle()
    val repeat by player.audioRepeat.collectAsStateWithLifecycle()
    val position by player.position.collectAsStateWithLifecycle()
    val duration by player.duration.collectAsStateWithLifecycle()
    val playing by player.isPlaying.collectAsStateWithLifecycle()
    val playRequested = rememberPlayRequested(remember(player) { MpvPlaybackEngine(player) })
    val engine by player.engineChip.collectAsStateWithLifecycle()
    val failure by player.errorInfo.collectAsStateWithLifecycle()
    val speed by player.speed.collectAsStateWithLifecycle()
    val sleepTimer = koinInject<SleepTimer>()
    val sleepRemaining by sleepTimer.remainingMs.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    val settings = koinInject<SettingsRepository>()
    val onlineLyrics by settings.onlineLyrics.collectAsStateWithLifecycle(null)
    val onlineCovers by settings.onlineCovers.collectAsStateWithLifecycle(null)
    val file = meta.localFile
    val track = meta.jellyfinTrack
    val http = koinInject<okhttp3.OkHttpClient>()
    val tags by produceState<AudioTags?>(null, file, track) {
        value = null
        value = player.audioTags(meta)
    }
    val artwork by produceState<Bitmap?>(null, file, track, tags, onlineCovers) {
        value = null
        value = player.audioArtwork(meta, tags, onlineCovers == true, http)
    }
    val lyrics by produceState<AudioLyrics?>(null, file, track, tags, onlineLyrics) {
        value = null
        value = player.audioLyrics(meta, tags, onlineLyrics == true, http)
    }
    val waveform by produceState(emptyList<Float>(), file) {
        value = emptyList()
        file?.let { value = AudioWaveform.load(context, it) }
    }
    val accent = OwnTVTheme.colors.accentOnVideo
    val focusColor = if (OwnTVTheme.colors.isDark) OwnTVTheme.colors.focusBorder else accent
    val currentLine = lyrics?.currentLine(position) ?: -1
    val title = tags?.title ?: meta.title.orEmpty()
    var chosenTab by remember(file) { mutableStateOf<AudioTab?>(null) }
    val tab = chosenTab ?: if (lyrics != null) AudioTab.LYRICS else AudioTab.QUEUE
    val streamInfo by produceState(emptyList<StreamInfoRow>(), file, engine, playing, tab) {
        value = emptyList()
        value = player.streamInfo()
    }
    val format = file?.extension?.uppercase()
    val audio = streamInfo.firstNotNullOfOrNull { it.value as? StreamInfoValue.Audio }
    val quality = audio?.sampleRateHz?.let { rate ->
        stringResource(R.string.player_stream_khz, localizedDecimal(rate / 1000.0))
    }
    val synced = lyrics?.lines?.any { it.timestampMs != null } == true
    val hasModes = queue.items.isNotEmpty() && queue.items.all { it.kind == MediaKind.AUDIO }
    var activity by remember { mutableIntStateOf(0) }
    var ambient by remember { mutableStateOf(false) }
    var quiet by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf(HudDialog.NONE) }
    var dialogReturnFocus by remember { mutableStateOf<FocusRequester?>(null) }
    val playFocus = remember { FocusRequester() }
    val ambientFocus = remember { FocusRequester() }
    val minimizeFocus = remember { FocusRequester() }
    val seekFocus = remember { FocusRequester() }
    val trackFocus = remember { FocusRequester() }
    val speedFocus = remember { FocusRequester() }
    val timerFocus = remember { FocusRequester() }
    val tabFocus = remember { AudioTab.entries.associateWith { FocusRequester() } }
    LaunchedEffect(activity, playing, dialog) {
        quiet = false
        if (!playing || dialog != HudDialog.NONE) return@LaunchedEffect
        delay(5_000)
        quiet = true
        delay(55_000)
        ambient = true
    }
    LaunchedEffect(ambient, dialog) {
        if (ambient) ambientFocus.requestFocus()
        else if (dialog == HudDialog.NONE) {
            (dialogReturnFocus ?: playFocus).requestFocus()
            dialogReturnFocus = null
        }
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(StagePalette.Dark.page).pointerInput(ambient) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.changes.any { it.pressed && !it.previousPressed }) {
                        activity++
                        if (ambient) {
                            ambient = false
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
            }
        }.onPreviewKeyEvent {
            if (it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            activity++
            if (ambient) {
                ambient = false
                true
            } else when (it.key) {
                Key.MediaPlayPause -> { player.togglePlayPause(); true }
                Key.MediaNext -> { player.next(); true }
                Key.MediaPrevious -> { player.previous(); true }
                else -> false
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        val scale = minOf(constraints.maxWidth / 1180f, constraints.maxHeight / (1180f * 9 / 16)).coerceAtLeast(0.01f)
        val fontScale = LocalDensity.current.fontScale
        CompositionLocalProvider(LocalDensity provides Density(scale, fontScale)) {
            Box(Modifier.size(1180.dp, (1180f * 9 / 16).dp).clip(RoundedCornerShape(0.dp))) {
                AudioHudBackdrop(accent)
                if (ambient) {
                    AudioAmbient(
                        title, tags?.artist, artwork, accent, lyrics, currentLine,
                        position, duration, Modifier.focusRequester(ambientFocus).focusable(),
                    )
                } else {
                    val controlAlpha by animateFloatAsState(if (quiet) 0.62f else 1f, tween(400))
                    Row(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            Row(
                                Modifier.align(Alignment.TopStart).padding(start = 30.dp, top = 22.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                engine?.let { label ->
                                    var focused by remember { mutableStateOf(false) }
                                    Box(
                                        Modifier.onFocusChanged { focused = it.isFocused }
                                            .clip(CircleShape).background(Color.White.copy(alpha = 0.92f))
                                            .then(if (focused) Modifier.border(2.dp, focusColor, CircleShape) else Modifier)
                                            .clickable(onClick = player::toggleVodEngine).padding(horizontal = 10.dp, vertical = 4.dp),
                                    ) { HudLabel(label, 10, color = Color(0xFF111111), weight = FontWeight.ExtraBold, letterSpacing = 0.8f) }
                                }
                                format?.let { AudioChip(it) }
                                quality?.let { AudioChip(it) }
                                if (lyrics != null) {
                                    val label = stringResource(if (synced) R.string.audio_lyrics_synced else R.string.audio_lyrics)
                                    AudioChip(label.uppercase(), accent = accent)
                                }
                            }
                            Row(
                                Modifier.align(Alignment.TopEnd).padding(top = 18.dp, end = 18.dp)
                                    .graphicsLayer { alpha = controlAlpha },
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                AudioRoundControl(stringResource(R.string.audio_minimize), OwnTVIcon.PIP, 34.dp,
                                    modifier = Modifier.focusRequester(minimizeFocus).focusProperties { down = seekFocus },
                                    onClick = onMinimize)
                                AudioRoundControl(stringResource(R.string.content_close), OwnTVIcon.CLOSE, 34.dp,
                                    modifier = Modifier.focusProperties { down = seekFocus; right = tabFocus.getValue(tab) },
                                    onClick = onClose)
                            }
                            Column(
                                Modifier.align(Alignment.CenterStart).padding(start = 46.dp, end = 46.dp, top = 30.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(44.dp), verticalAlignment = Alignment.CenterVertically) {
                                    AudioHudDeck(artwork, accent, playing)
                                    Column(Modifier.weight(1f)) {
                                        HudLabel(title, 30, weight = FontWeight.Bold, maxLines = 2)
                                        if (tags?.artist != null) {
                                            Spacer(Modifier.height(4.dp))
                                            HudLabel(tags?.artist.orEmpty(), 16, color = HudBody, maxLines = 2)
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            val divider = stringResource(R.string.content_epg_bits_separator)
                                            val number = if (queue.items.isEmpty()) null else
                                                stringResource(R.string.player_time_progress, (queue.index + 1).toString(), queue.items.size.toString())
                                            HudLabel(listOfNotNull(tags?.album, number).joinToString(divider), 12, color = HudMuted, modifier = Modifier.weight(1f, fill = false))
                                            AudioEqualizer(accent, playing)
                                        }
                                    }
                                }
                                if (failure != null) HudLabel(stringResource(R.string.player_playback_error), 12, color = StagePalette.Dark.danger)
                                AudioSeek(position, duration, waveform, accent, player::seekBy,
                                    modifier = Modifier.fillMaxWidth(0.94f),
                                    focusModifier = Modifier.focusRequester(seekFocus).focusProperties {
                                        up = minimizeFocus
                                        down = playFocus
                                    })
                                Row(
                                    Modifier.graphicsLayer { alpha = controlAlpha }.onPreviewKeyEvent {
                                        it.type == KeyEventType.KeyDown && it.key == Key.DirectionUp && minimizeFocus.requestFocus()
                                    },
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AudioRoundControl(stringResource(R.string.audio_shuffle), OwnTVIcon.SWAP, 34.dp,
                                        enabled = hasModes, mark = accent.takeIf { shuffle }, onClick = player::toggleAudioShuffle)
                                    AudioRoundControl(stringResource(R.string.settings_remote_button_previous), OwnTVIcon.SKIP_PREVIOUS, 42.dp,
                                        enabled = nav.hasPrev, onClick = player::previous)
                                    AudioRoundControl(
                                        stringResource(if (playRequested) R.string.content_downloads_pause else R.string.content_play),
                                        if (playRequested) OwnTVIcon.PAUSE else OwnTVIcon.PLAY, 62.dp,
                                        modifier = Modifier.focusRequester(playFocus), primary = accent, onClick = player::togglePlayPause,
                                    )
                                    AudioRoundControl(stringResource(R.string.settings_remote_button_next), OwnTVIcon.SKIP_NEXT, 42.dp,
                                        enabled = nav.hasNext, onClick = player::next)
                                    AudioRoundControl(
                                        stringResource(R.string.audio_repeat), OwnTVIcon.REFRESH, 34.dp, enabled = hasModes,
                                        mark = accent.takeIf { repeat != AudioRepeat.OFF },
                                        description = stringResource(repeat.labelRes), onClick = player::cycleAudioRepeat,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    AudioRoundControl(stringResource(R.string.player_tool_speed), null, 34.dp,
                                        modifier = Modifier.focusRequester(speedFocus), value = formatSpeed(speed), onClick = {
                                            dialogReturnFocus = speedFocus
                                            dialog = HudDialog.SPEED
                                        })
                                    AudioRoundControl(stringResource(R.string.player_sleep_timer), OwnTVIcon.BEDTIME, 34.dp,
                                        modifier = Modifier.focusRequester(timerFocus), mark = accent.takeIf { sleepRemaining != null }, onClick = {
                                            dialogReturnFocus = timerFocus
                                            dialog = HudDialog.SLEEP_TIMER
                                        })
                                    AudioRoundControl(stringResource(R.string.audio_track), OwnTVIcon.AUDIO, 34.dp,
                                        modifier = Modifier.focusRequester(trackFocus).focusProperties { right = tabFocus.getValue(tab) },
                                        onClick = {
                                            dialogReturnFocus = trackFocus
                                            dialog = HudDialog.AUDIO
                                        })
                                }
                            }
                        }
                        Column(
                            Modifier.width(380.dp).fillMaxHeight().background(StagePalette.Dark.glassTint.copy(alpha = 0.78f))
                                .drawWithCache {
                                    val stroke = 1.dp.toPx()
                                    onDrawWithContent {
                                        drawContent()
                                        drawRect(Color.White.copy(alpha = 0.07f), size = Size(stroke, size.height))
                                    }
                                }
                                .padding(horizontal = 22.dp, vertical = 22.dp).focusGroup(),
                        ) {
                            Row(Modifier.padding(top = 34.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (item in AudioTab.entries) {
                                    val label = when (item) {
                                        AudioTab.LYRICS -> R.string.audio_lyrics
                                        AudioTab.QUEUE -> R.string.audio_up_next
                                        AudioTab.INFO -> R.string.player_tool_info
                                    }
                                    AudioPanelTab(stringResource(label), tab == item, accent,
                                        Modifier.focusRequester(tabFocus.getValue(item)).focusProperties {
                                            if (item == AudioTab.LYRICS) left = trackFocus
                                            else left = tabFocus.getValue(AudioTab.entries[item.ordinal - 1])
                                            if (item != AudioTab.INFO) right = tabFocus.getValue(AudioTab.entries[item.ordinal + 1])
                                        }) { chosenTab = item }
                                }
                            }
                            when (tab) {
                                AudioTab.LYRICS -> LyricsPanel(lyrics, currentLine, player::seekTo)
                                AudioTab.QUEUE -> AudioQueuePanel(queue, artwork, accent, playing, player::playAudioQueueItem)
                                AudioTab.INFO -> {
                                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        tags?.album?.let { AudioDetail(stringResource(R.string.audio_album), it) }
                                        if (queue.items.isNotEmpty()) AudioDetail(
                                            stringResource(R.string.audio_track),
                                            stringResource(R.string.player_time_progress, (queue.index + 1).toString(), queue.items.size.toString()),
                                        )
                                        val formatText = streamInfo.firstOrNull { it.label == StreamInfoLabel.AUDIO }
                                            ?.value?.displayText(resources) ?: format
                                        formatText?.let { AudioDetail(stringResource(R.string.player_stream_format), it) }
                                        streamInfo.firstOrNull { it.label == StreamInfoLabel.BITRATE }?.let {
                                            AudioDetail(stringResource(it.label.titleRes), it.value.displayText(resources))
                                        }
                                        file?.location?.let { AudioDetail(stringResource(R.string.audio_file), it) }
                                        streamInfo.firstOrNull { it.label == StreamInfoLabel.AUDIO_OUTPUT }?.let {
                                            AudioDetail(stringResource(it.label.titleRes), it.value.displayText(resources))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        // The shared dialogs keep their normal TV sizing, independently of the playback layout.
        when (dialog) {
            HudDialog.SPEED -> SpeedDialog(speed, { player.setSpeed(it); dialog = HudDialog.NONE }, { dialog = HudDialog.NONE })
            HudDialog.SLEEP_TIMER -> SleepTimerDialog(sleepTimer, null) { dialog = HudDialog.NONE }
            HudDialog.AUDIO -> TrackDialog(
                stringResource(R.string.player_audio_track), player.audioTracks(),
                onSelect = { player.selectAudio(it.mpvId); dialog = HudDialog.NONE }, onOff = null,
                onDismiss = { dialog = HudDialog.NONE },
            )
            else -> Unit
        }
    }
}

@Composable
private fun HudLabel(
    label: String,
    fontSize: Int,
    modifier: Modifier = Modifier,
    color: Color = HudText,
    weight: FontWeight = FontWeight.Normal,
    maxLines: Int = 1,
    letterSpacing: Float = 0f,
) {
    Text(label, modifier, color = color, fontSize = fontSize.sp, fontFamily = FontFamily.SansSerif,
        fontWeight = weight, letterSpacing = letterSpacing.sp, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun AudioChip(label: String, accent: Color? = null) {
    Box(Modifier.clip(CircleShape).background(accent?.copy(alpha = 0.20f) ?: Color.White.copy(alpha = 0.10f))
        .padding(horizontal = 10.dp, vertical = 4.dp)) {
        HudLabel(label, 10, color = if (accent != null) HudText else HudBody,
            weight = if (accent != null) FontWeight.Bold else FontWeight.Normal, letterSpacing = 0.8f)
    }
}

@Composable
private fun AudioRoundControl(
    label: String,
    icon: OwnTVIcon?,
    size: Dp,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    value: String? = null,
    primary: Color? = null,
    mark: Color? = null,
    description: String? = null,
    onClick: () -> Unit,
) {
    var focus by remember { mutableStateOf(false) }
    val theme = OwnTVTheme.colors
    val focusColor = if (theme.isDark) theme.focusBorder else theme.accentOnVideo
    val fill = when {
        primary != null -> primary
        focus -> theme.accentOnVideo
        else -> Color.White.copy(alpha = 0.12f)
    }
    val accessibleLabel = listOfNotNull(label, description).joinToString(stringResource(R.string.content_epg_bits_separator))
    val foreground = if (focus || primary != null) theme.onAccentOnVideo else mark ?: HudText
    val shape = if (value == null) CircleShape else RoundedCornerShape(percent = 50)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier.then(if (value == null) Modifier.size(size) else Modifier.height(size).widthIn(min = 45.dp))
                .onFocusChanged { focus = it.isFocused }
                .shadow(if (primary != null || focus) 8.dp else 0.dp, shape,
                    ambientColor = primary ?: Color.Black, spotColor = primary ?: Color.Black)
                .clip(shape).background(fill.copy(alpha = if (enabled) fill.alpha else fill.alpha * 0.5f))
                .then(if (focus) Modifier.border(2.dp, focusColor, shape) else Modifier)
                .semantics { contentDescription = accessibleLabel }
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (value != null) HudLabel(value, 12, color = foreground, weight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 13.dp))
            if (icon != null) OwnTVIcon(icon, foreground.copy(alpha = if (enabled) 1f else 0.33f),
                Modifier.size(if (primary != null) 23.dp else 15.dp), filled = icon == OwnTVIcon.PLAY)
            if (mark != null) Box(Modifier.align(Alignment.BottomCenter).offset(y = (-2).dp).size(4.dp).clip(CircleShape).background(mark))
        }
        Spacer(Modifier.height(5.dp))
        HudLabel(label, 9, color = HudMuted, letterSpacing = 0.3f)
    }
}

@Composable
private fun AudioPanelTab(label: String, selected: Boolean, accent: Color, modifier: Modifier, onSelect: () -> Unit) {
    var focus by remember { mutableStateOf(false) }
    val theme = OwnTVTheme.colors
    val focusColor = if (theme.isDark) theme.focusBorder else accent
    Box(
        modifier.onFocusChanged {
            focus = it.isFocused
            if (focus) onSelect()
        }.clip(CircleShape)
            .background(if (selected) accent else Color.White.copy(alpha = 0.06f))
            .then(if (focus) Modifier.border(2.dp, focusColor, CircleShape) else Modifier)
            .clickable(role = Role.Tab, onClick = onSelect).padding(horizontal = 13.dp, vertical = 6.dp),
    ) {
        HudLabel(label, 12, color = if (selected) theme.onAccentOnVideo else HudMuted,
            weight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
private fun AudioSeek(
    position: Long, duration: Long, waveform: List<Float>, accent: Color,
    onSeekBy: (Long) -> Unit, modifier: Modifier = Modifier, focusModifier: Modifier = Modifier,
) {
    val fraction = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    var focus by remember { mutableStateOf(false) }
    Column(modifier) {
        Canvas(
            focusModifier.fillMaxWidth().height(34.dp)
                .onFocusChanged { focus = it.isFocused }
                .onKeyEvent {
                    if (it.type != KeyEventType.KeyDown || duration <= 0) return@onKeyEvent false
                    when (it.key) {
                        Key.DirectionLeft -> { onSeekBy(-5_000); true }
                        Key.DirectionRight -> { onSeekBy(5_000); true }
                        else -> false
                    }
                }
                .focusable(),
        ) {
            if (waveform.isEmpty()) {
                val thickness = 5.dp.toPx()
                val top = center.y - thickness / 2
                val radius = CornerRadius(3.dp.toPx())
                drawRoundRect(Color.White.copy(alpha = 0.16f), Offset(0f, top), Size(size.width, thickness), radius)
                drawRoundRect(accent, Offset(0f, top), Size(size.width * fraction, thickness), radius)
            } else {
                val slot = size.width / waveform.size
                val gap = minOf(2.dp.toPx(), slot * 0.42f)
                waveform.forEachIndexed { index, peak ->
                    val x = index * slot
                    val height = (0.12f + peak * 0.88f) * size.height
                    drawRoundRect(
                        if (x + slot / 2 <= size.width * fraction) accent else Color.White.copy(alpha = 0.22f),
                        Offset(x, center.y - height / 2), Size(slot - gap, height), CornerRadius(2.dp.toPx()),
                    )
                }
            }
            if (focus || waveform.isEmpty()) drawCircle(
                Color.White, (if (focus) 7 else 5).dp.toPx(), Offset(size.width * fraction, center.y),
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            HudLabel(formatTimestamp(position), 11, color = HudMuted)
            HudLabel(formatTimestamp(duration), 11, color = HudMuted)
        }
    }
}

@Composable
private fun ColumnScope.LyricsPanel(lyrics: AudioLyrics?, currentLine: Int, onSeek: (Long) -> Unit) {
    if (lyrics == null) {
        HudLabel(stringResource(R.string.audio_no_lyrics), 13, color = HudMuted)
        return
    }
    val scroll = rememberLazyListState()
    var manualFocus by remember { mutableStateOf(false) }
    LaunchedEffect(lyrics, currentLine, manualFocus) {
        if (currentLine >= 0 && !manualFocus) scroll.animateScrollToItem((currentLine - 3).coerceAtLeast(0))
    }
    LazyColumn(
        Modifier.weight(1f).fillMaxWidth().onFocusChanged { manualFocus = it.hasFocus }.focusGroup()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                val mask = Brush.verticalGradient(
                    0f to Color.Transparent, 0.18f to Color.Black, 0.78f to Color.Black, 1f to Color.Transparent,
                )
                onDrawWithContent {
                    drawContent()
                    if (!manualFocus) drawRect(mask, blendMode = BlendMode.DstIn)
                }
            },
        state = scroll,
        contentPadding = PaddingValues(top = 23.dp, bottom = 38.dp),
    ) {
        itemsIndexed(lyrics.lines) { index, line ->
            val time = line.timestampMs
            var focus by remember { mutableStateOf(false) }
            val color = when {
                index == currentLine || focus -> Color.White
                currentLine >= 0 && index < currentLine -> Color.White.copy(alpha = 0.22f)
                time != null -> Color.White.copy(alpha = 0.34f)
                else -> HudBody
            }
            HudLabel(
                line.text, if (index == currentLine) 22 else 17, color = color, weight = FontWeight.SemiBold, maxLines = 3,
                modifier = Modifier.fillMaxWidth().onFocusChanged { focus = it.isFocused }
                    .clip(RoundedCornerShape(5.dp))
                    .then(if (focus) Modifier.border(2.dp, Color.White.copy(alpha = 0.72f), RoundedCornerShape(5.dp)) else Modifier)
                    .then(if (time != null && line.text.isNotBlank()) Modifier.clickable { onSeek(time) } else Modifier.focusable(time == null))
                    .padding(vertical = 7.dp),
            )
        }
    }
    HudLabel(stringResource(lyrics.source.labelRes), 10, color = HudDim, modifier = Modifier.padding(top = 10.dp), letterSpacing = 0.3f)
}

@Composable
private fun AudioQueuePanel(queue: AudioQueue, artwork: Bitmap?, accent: Color, playing: Boolean, onPlay: (Int) -> Unit) {
    val context = LocalContext.current
    val scroll = rememberLazyListState()
    LaunchedEffect(queue.index, queue.items) {
        if (queue.items.isNotEmpty()) scroll.scrollToItem((queue.index - 2).coerceAtLeast(0))
    }
    LazyColumn(state = scroll) {
        itemsIndexed(queue.items) { index, item ->
            val details by produceState<AudioTags?>(null, item.localFile) {
                value = item.localFile?.let { AudioDetails.tags(context, it) }
            }
            val thumbnail = details?.artwork ?: artwork
            val selected = index == queue.index
            var focus by remember { mutableStateOf(false) }
            val shape = RoundedCornerShape(9.dp)
            Row(
                Modifier.fillMaxWidth().onFocusChanged { focus = it.isFocused }.clip(shape)
                    .background(if (selected) accent.copy(alpha = 0.20f) else Color.White.copy(alpha = if (focus) 0.10f else 0f))
                    .then(if (focus) Modifier.border(2.dp, Color.White, shape) else Modifier)
                    .clickable { onPlay(index) }.padding(horizontal = 9.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                HudLabel((index + 1).toString(), 11, color = HudDim, modifier = Modifier.width(16.dp))
                Box(Modifier.size(30.dp).clip(RoundedCornerShape(5.dp)).background(Color.White.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center) {
                    if (thumbnail != null) Image(thumbnail.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else OwnTVIcon(OwnTVIcon.AUDIO, accent, Modifier.size(15.dp))
                }
                HudLabel(details?.title ?: item.title.orEmpty(), 13, color = if (selected) accent else HudBody,
                    weight = if (selected) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.weight(1f))
                if (selected) AudioEqualizer(accent, playing)
                details?.durationMs?.let { HudLabel(formatTimestamp(it), 11, color = HudDim) }
            }
        }
    }
}

@Composable
private fun AudioDetail(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HudLabel(label, 13, color = HudMuted, modifier = Modifier.width(102.dp), maxLines = 2)
        HudLabel(value, 13, color = HudBody, modifier = Modifier.weight(1f), maxLines = 4)
    }
}

@Composable
private fun AudioEqualizer(accent: Color, playing: Boolean) {
    val motion = if (playing && animationsOn) {
        rememberInfiniteTransition().animateFloat(0f, 2f, infiniteRepeatable(tween(1000)))
    } else null
    Canvas(Modifier.size(21.dp, 16.dp)) {
        val phase = motion?.value
        for (index in 0..3) {
            val height = size.height * (phase?.let { 0.58f + 0.38f * sin((it + index * 0.28) * PI).toFloat() } ?: 0.18f)
            drawRoundRect(accent, Offset(index * 6.dp.toPx(), size.height - height),
                Size(3.dp.toPx(), height), CornerRadius(2.dp.toPx()))
        }
    }
}

@Composable
private fun AudioAmbient(
    title: String, artist: String?, artwork: Bitmap?, accent: Color, lyrics: AudioLyrics?, line: Int,
    position: Long, duration: Long, modifier: Modifier,
) {
    val transition = rememberInfiniteTransition()
    val drift = transition.animateFloat(-7f, 7f, infiniteRepeatable(tween(40_000), RepeatMode.Reverse)).value
    Box(modifier.fillMaxSize()) {
        Row(
            Modifier.align(Alignment.BottomStart).padding(start = 70.dp, end = 70.dp, bottom = 80.dp)
                .offset(x = drift.dp, y = (drift * 0.6f).dp),
            horizontalArrangement = Arrangement.spacedBy(36.dp), verticalAlignment = Alignment.Bottom,
        ) {
            if (artwork != null) Image(
                artwork.asImageBitmap(), null,
                Modifier.size(150.dp).shadow(16.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    val label = listOfNotNull(title, artist).joinToString(stringResource(R.string.content_epg_bits_separator))
                    HudLabel(label, if (lyrics != null) 15 else 30, color = HudBody, modifier = Modifier.weight(1f, fill = false), maxLines = 2)
                    AudioEqualizer(accent, true)
                }
                lyrics?.lines?.getOrNull(line)?.text?.takeIf(String::isNotBlank)?.let {
                    HudLabel(it, 44, color = Color.White, weight = FontWeight.ExtraBold, maxLines = 2, letterSpacing = -0.5f)
                }
                lyrics?.lines?.getOrNull(line + 1)?.text?.takeIf(String::isNotBlank)?.let {
                    HudLabel(it, 24, color = Color.White.copy(alpha = 0.32f), weight = FontWeight.Bold, maxLines = 2)
                }
            }
        }
        val fraction = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
        Box(Modifier.align(Alignment.BottomCenter).height(4.dp).fillMaxWidth().background(Color.White.copy(alpha = 0.08f))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(accent))
        }
    }
}
