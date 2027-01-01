package tv.own.owntv.player

import tv.own.owntv.ui.theme.hudAccent
import tv.own.owntv.ui.theme.hudShade
import tv.own.owntv.ui.theme.hudInk
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import tv.own.owntv.R
import tv.own.owntv.core.player.PlayerControl
import tv.own.owntv.core.player.ControlCluster
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.ui.theme.OwnTVTheme
import tv.own.owntv.ui.theme.animationsOn

/**
 * The HUD's chrome: the top strip, the channel/direct-tune OSD cards, the centre transport and the
 * bottom bar. Split out of [PlayerHud] — behaviour unchanged; these are `internal` rather than
 * file-private only because [PlayerHud] now lives in a sibling file.
 */

// ---------------- Top bar ----------------

@Composable
internal fun TopBar(
    player: PlaybackEngine, isLive: Boolean, chips: List<String>, duration: Long,
    onBack: () -> Unit, modifier: Modifier = Modifier,
    // Live only: the Now/Next guide, rendered at the far end of the same strip.
    trailing: (@Composable () -> Unit)? = null,
    // The clock. Rendered between two equal-weight halves so it lands on the true centre of the screen
    // whatever the channel name and guide card happen to be doing on either side of it.
    centre: (@Composable () -> Unit)? = null,
    // Live: one more line under the channel name (a Sports match's score).
    below: (@Composable () -> Unit)? = null,
) {
    // Reactive meta so the title row updates instantly on a channel zap (the plain vars aren't observed).
    val meta by player.currentMeta.collectAsStateWithLifecycle()
    val displayTitle = meta.title?.takeIf { it.isNotBlank() }
        ?: meta.episodeNumber?.let { stringResource(R.string.player_episode_number, it) }
        ?: ""
    val localizedSubtitle = meta.localizedSubtitle()
    // Films and series: the title art in place of the name, once it has arrived and loaded.
    val titleArt = meta.titleLogoUrl.takeUnless { isLive }
    var titleArtFailed by remember(titleArt) { mutableStateOf(false) }
    val showTitleArt = titleArt != null && !titleArtFailed
    // An episode carries its show's name as the subtitle; a film's name is the title.
    val episode = meta.seasonNumber != null || meta.episodeNumber != null
    val res by player.videoRes.collectAsStateWithLifecycle()
    val ultraHdBadge = !isLive && isUltraHd(res)
    val vodSubtitle = if (isLive) {
        meta.subtitle
    } else {
        buildList {
            localizedSubtitle?.takeIf { it.isNotBlank() && !(showTitleArt && episode) }?.let(::add)
            meta.seasonNumber?.let { add(stringResource(R.string.player_season_number, it)) }
        }.joinToString(stringResource(R.string.content_metadata_separator)).ifBlank { null }
    }
    Row(modifier = modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.Top) {
      // Left half. Equal weight to the right half, so [centre] sits on the real midpoint of the screen
      // rather than the midpoint of whatever space the title happened to leave over.
      Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
        CircleButton(OwnTVIcon.BACK, size = 40, onClick = onBack)
        Spacer(Modifier.width(14.dp))
        // Live: the channel logo sits with the channel NAME (identity), not with the programme — so the
        // whole "which channel am I on" group reads as one unit however wide the TV is.
        if (isLive) {
            ChannelLogo(meta.logoUrl, displayTitle, size = 46)
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            val chipRow: @Composable () -> Unit = {
                // One line: a chip that does not fit is left out whole. In a Row the last one was
                // squeezed instead and broke mid-word ("STERE" / "O") when a long channel's chips
                // outgrew the left half.
                FlowRow(
                    maxLines = 1,
                    itemVerticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (ultraHdBadge) res?.let { UltraHdBadge(it) }
                    val durMin = (duration / 60000)
                    val parts = buildList {
                        meta.year?.takeIf { it.isNotBlank() }?.let { add(it) }
                        if (!isLive && durMin > 0) add(stringResource(R.string.player_duration_minutes, durMin))
                        // aspect · resolution · fps · audio — 4K already stands in its badge
                        addAll(if (ultraHdBadge) chips.filterNot { it == res } else chips)
                    }
                    parts.forEachIndexed { i, label ->
                        // The dot travels with the chip after it, so a dropped chip never leaves one behind.
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (i > 0) Box(Modifier.size(3.dp).clip(CircleShape).background(hudInk.copy(alpha = 0.3f)))
                            Text(label, style = tv.own.owntv.ui.theme.stageText(22, 700), color = hudInk.copy(alpha = 0.5f), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    // The LIVE badge has left the top bar: live status belongs beside the timeline that
                    // describes it, so it is now the stateful badge at the right end of the dock's band A.
                }
            }
            // Live stacks the technical chips ABOVE the channel name; VOD keeps title-then-chips.
            if (isLive) {
                chipRow()
                Spacer(Modifier.height(2.dp))
                // Channel number ahead of the name — this is where you look to learn the number of a
                // channel you arrived at by zapping. meta.subtitle carries it ("#123") only while the
                // "Channel numbers" setting is on, so an off setting leaves the name alone.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    meta.subtitle?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            it,
                            style = tv.own.owntv.ui.theme.stageText(32, 600),
                            color = hudInk.copy(alpha = 0.45f),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(displayTitle, style = tv.own.owntv.ui.theme.stageText(32, 600), color = hudInk, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                below?.invoke()
            } else {
                if (showTitleArt) {
                    tv.own.owntv.ui.stage.StageTitleArt(
                        url = titleArt,
                        contentDescription = if (episode) meta.subtitle else displayTitle,
                        onFailed = { titleArtFailed = true },
                        modifier = Modifier.padding(bottom = 4.dp).widthIn(max = 420.dp).fillMaxWidth().height(72.dp),
                    )
                }
                vodSubtitle?.let {
                    Text(it, style = tv.own.owntv.ui.theme.stageText(22, 700), color = hudInk.copy(alpha = 0.45f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                // A film's art is its name; an episode keeps its own name under the show's art.
                if (!showTitleArt || episode) {
                    Text(displayTitle, style = tv.own.owntv.ui.theme.stageText(32, 600), color = hudInk, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(2.dp))
                chipRow()
            }
        }
      } // end left half
      if (centre != null) {
          Spacer(Modifier.width(20.dp))
          centre()
          Spacer(Modifier.width(20.dp))
      }
      // Right half, pushed to the far edge. Same weight as the left, hence the true centring above.
      Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.Top) {
          if (trailing != null) trailing()
      }
    }
}

/** The 4K badge of a film or episode: the engine's own resolution label, on gold. */
@Composable
private fun UltraHdBadge(label: String) {
    Text(
        label,
        style = tv.own.owntv.ui.theme.stageText(18, 800),
        color = Color(0xFF1A1300),
        modifier = Modifier.clip(RoundedCornerShape(5.dp)).background(Color(0xFFE2B23C)).padding(horizontal = 8.dp, vertical = 1.dp),
    )
}

/** The channel logo tile, falling back to the first letters of the channel name. */
@Composable
private fun ChannelLogo(logoUrl: String?, title: String?, size: Int, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF004F46)),
        contentAlignment = Alignment.Center,
    ) {
        if (!logoUrl.isNullOrBlank()) AsyncImage(model = logoUrl, contentDescription = null, modifier = Modifier.fillMaxSize())
        else Text((title ?: "?").take(3).uppercase(), style = tv.own.owntv.ui.theme.stageText(22, 700), color = Color(0xFF6FF8E4), fontWeight = FontWeight.Bold)
    }
}

/** The player's channel OSD: channel logo beside its name and number. */
@Composable
internal fun ChannelOsdCard(
    title: String?,
    subtitle: String?,
    logoUrl: String?,
    modifier: Modifier = Modifier,
    /** Now/next under the name on a zap; null (or a channel with no guide) keeps it name-only. */
    guide: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.widthIn(max = if (guide != null) 420.dp else 340.dp).clip(RoundedCornerShape(14.dp)).background(hudShade(0.55f)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF004F46)), contentAlignment = Alignment.Center) {
            if (!logoUrl.isNullOrBlank()) AsyncImage(model = logoUrl, contentDescription = null, modifier = Modifier.fillMaxSize())
            else Text((title ?: "?").take(3).uppercase(), style = tv.own.owntv.ui.theme.stageText(22, 700), color = Color(0xFF6FF8E4), fontWeight = FontWeight.Bold)
        }
        Column {
            Text(title ?: "", style = tv.own.owntv.ui.theme.stageText(25, 500), color = hudInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
            subtitle?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = tv.own.owntv.ui.theme.stageText(20, 500), color = hudInk.copy(alpha = 0.5f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            guide?.invoke()
        }
    }
}

@Composable
internal fun ChannelCard(player: PlaybackEngine, modifier: Modifier = Modifier, guide: (@Composable () -> Unit)? = null) {
    // Collect the reactive meta so the card refreshes the instant a zap changes the channel.
    val meta by player.currentMeta.collectAsStateWithLifecycle()
    val displayTitle = meta.title?.takeIf { it.isNotBlank() }
        ?: meta.episodeNumber?.let { stringResource(R.string.player_episode_number, it) }
        ?: ""
    ChannelOsdCard(title = displayTitle, subtitle = meta.localizedSubtitle(), logoUrl = meta.logoUrl, modifier = modifier, guide = guide)
}

/** Direct-tune entry OSD: the number as it's typed, on the same surface (position, radius, scrim) the
 *  channel card uses, so a resolved number simply becomes that card. A blinking caret says "still
 *  accepting digits" and the bar along the bottom drains over the auto-submit window, so the wait is
 *  visible instead of mysterious. [error] turns it into the failure readout for the same number. */
@Composable
internal fun ChannelNumberCard(digits: String, modifier: Modifier = Modifier, error: String? = null) {
    // Animations Off: a steady caret, with no infinite transition started (never a 0 ms one).
    val caretAlpha = if (!animationsOn) 1f else {
        val caret = rememberInfiniteTransition(label = "tuneCaret")
        val blink by caret.animateFloat(
            initialValue = 1f, targetValue = 0f,
            animationSpec = infiniteRepeatable(tween(600, easing = LinearEasing), RepeatMode.Reverse),
            label = "tuneCaretAlpha",
        )
        blink
    }
    val countdown = remember { Animatable(0f) }
    // Captured before the draw lambda: a DrawScope is not a composable, so it can't read the theme.
    val accent = hudAccent
    LaunchedEffect(digits, error) {
        if (error != null) { countdown.snapTo(0f); return@LaunchedEffect }
        countdown.snapTo(1f)
        countdown.animateTo(0f, tween(DIRECT_TUNE_TIMEOUT_MS.toInt(), easing = LinearEasing))
    }
    val track = hudInk.copy(alpha = 0.08f)
    Column(
        modifier.widthIn(min = 148.dp, max = 340.dp).clip(RoundedCornerShape(14.dp)).background(hudShade(0.55f))
            // Painted, not laid out: a real bar would fillMaxWidth and stretch the card to its max width.
            .drawWithContent {
                drawContent()
                val barHeight = 3.dp.toPx()
                val top = Offset(0f, size.height - barHeight)
                drawRect(track, topLeft = top, size = Size(size.width, barHeight))
                drawRect(accent, topLeft = top, size = Size(size.width * countdown.value, barHeight))
            }
            .padding(bottom = 3.dp),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 20.dp, top = 12.dp, bottom = 12.dp)) {
            Text(
                stringResource(R.string.player_channel_label),
                style = tv.own.owntv.ui.theme.stageText(20, 500), color = accent, fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    digits,
                    style = tv.own.owntv.ui.theme.stageText(43, 400), color = hudInk, fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp,
                )
                if (error == null) {
                    Box(
                        Modifier.padding(start = 4.dp, bottom = 4.dp).width(3.dp).height(22.dp)
                            .clip(RoundedCornerShape(2.dp)).background(accent.copy(alpha = caretAlpha)),
                    )
                }
            }
            error?.let {
                Text(it, style = tv.own.owntv.ui.theme.stageText(22, 700), color = Color(0xFFFF8A80), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// ---------------- Center transport ----------------

@Composable
internal fun CenterControls(
    player: PlaybackEngine, nav: NavState, isLive: Boolean,
    onRewindLive: (() -> Unit)?, onForwardLive: (() -> Unit)?, timeshiftOffset: () -> Int?,
    playFocus: FocusRequester, modifier: Modifier = Modifier,
) {
    val seekStep by player.seekStepMs.collectAsStateWithLifecycle() // Settings -> Seek step
    val rewindMode = onRewindLive != null // this is a catch-up-capable Live channel
    // Read here, not in the HUD root: it ticks every second while rewound.
    val timeshiftOffsetSec = timeshiftOffset()
    val timeshifting = timeshiftOffsetSec != null
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (timeshifting) {
            // Counts down as the archive catches up to the live edge; grows if you pause.
            Text(
                if (timeshiftOffsetSec <= 1) stringResource(R.string.player_at_live_edge) else stringResource(R.string.player_behind_live, mmss(timeshiftOffsetSec)),
                style = tv.own.owntv.ui.theme.stageText(25, 600),
                color = hudAccent,
            )
            Spacer(Modifier.height(12.dp))
        }
        TransportCapsule {
            if (nav.hasPrev) CircleButton(OwnTVIcon.SKIP_PREVIOUS, size = 44) { player.previous() }
            when {
                rewindMode -> CircleButton(OwnTVIcon.REWIND, size = 44) { onRewindLive() } // step back into the archive
                !isLive -> CircleButton(OwnTVIcon.REWIND, size = 44) { player.seekBy(-seekStep) }
            }
            CircleButton(if (rememberPlayRequested(player)) OwnTVIcon.PAUSE else OwnTVIcon.PLAY, size = 64, primary = true, modifier = Modifier.focusRequester(playFocus)) { player.togglePlayPause() }
            when {
                rewindMode && timeshifting -> CircleButton(OwnTVIcon.FORWARD, size = 44) { onForwardLive?.invoke() } // toward live
                !isLive && !rewindMode -> CircleButton(OwnTVIcon.FORWARD, size = 44) { player.seekBy(seekStep) }
            }
            // "Go to live" is no longer a transport button: it is the Go Live pill at the head of the
            // dock's left cluster, beside the timeline it acts on.
            if (nav.hasNext) CircleButton(OwnTVIcon.SKIP_NEXT, size = 44) { player.next() }
        }
    }
}

// ---------------- Bottom bar ----------------

@Composable
internal fun BottomBar(
    player: PlaybackEngine, isLive: Boolean, position: () -> Long, duration: Long,
    volume: Int, audioCount: Int, subCount: Int, zoomMode: ZoomMode, speedLabel: String,
    onScrubLive: ((Int) -> Unit)?, timeshiftOffset: () -> Int?, goLive: HudGoLive?, onOpenJumpBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    // The catch-up button opens the channel's archive page rather than the "Go back to…" list, and says so.
    jumpBackIsArchive: Boolean = false,
    liveProgrammes: List<LiveProgramme> = emptyList(),
    liveGaps: () -> List<LongRange> = { emptyList() },
    compatMode: Boolean?, onToggleCompatMode: (() -> Unit)?,
    vodOnExo: Boolean?, onToggleVodEngine: (() -> Unit)?,
    onInfo: (() -> Unit)? = null, infoOn: Boolean = false, onReport: (() -> Unit)? = null,
    favorite: Boolean = false, onToggleFavorite: (() -> Unit)? = null,
    onPreviousChannel: (() -> Unit)? = null,
    onOtherChannels: (() -> Unit)? = null, otherChannelsCount: Int = 0,
    hasSources: Boolean = false,
    onOpenDialog: (HudDialog) -> Unit, onPip: (() -> Unit)?, onAudioMode: (() -> Unit)?,
    onMultiview: (() -> Unit)? = null, onRecordThis: (() -> Unit)? = null, recordingThis: Boolean = false,
    /** Given to whichever timeline is drawn, so Left/Right with the controls hidden can land on it. */
    seekFocus: FocusRequester? = null,
    /** The skip button, while it shows: Up from a film's timeline goes to it. */
    seekUpFocus: FocusRequester? = null,
    /** The row of tools, which remembers the one a menu was opened from. */
    toolsFocus: FocusRequester,
    onBack: () -> Unit,
) {
    // Changes only while rewound into the archive. The film position is read lower still, by
    // [VodTimeline], so the tool buttons do not redraw every second.
    val timeshiftOffsetSec = timeshiftOffset()
    val behindLive = collectBehindLive(goLive)
    val besideGoLive = remember { FocusRequester() }
    // Only whether one runs: the countdown itself ticks every second, and this bar must not.
    val sleepLeft = org.koin.compose.koinInject<SleepTimer>().remainingMs.collectAsStateWithLifecycle()
    val sleepRunning by androidx.compose.runtime.remember { androidx.compose.runtime.derivedStateOf { sleepLeft.value != null } }
    Dock(modifier = modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 20.dp)) {
        // Band A — the instrument. The times are the bar's own end caps now; the separate time row is
        // gone, and on live the right cap is the state badge instead of a clock.
        when {
            // Catch-up live channel → a scrubbable live timeline (last LIVE_WINDOW up to the live edge).
            onScrubLive != null -> {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        // The live edge is now; the offset says how far behind it the picture is.
                        LiveTimelineBar(
                            offsetSec = timeshiftOffsetSec ?: 0,
                            programmes = liveProgrammes,
                            liveEdgeMs = System.currentTimeMillis(),
                            onScrub = onScrubLive,
                            focusRequester = seekFocus,
                            gaps = liveGaps,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    LiveDelayBadge(timeshiftOffsetSec, behindLive)
                }
                Spacer(Modifier.height(10.dp))
            }
            !isLive && duration > 0 -> {
                VodTimeline(player, position, duration, seekFocus, seekUpFocus)
                Spacer(Modifier.height(10.dp))
            }
            // A live channel with no archive has no timeline to scrub, but it still has a state to
            // report — and the badge no longer lives in the top bar.
            isLive -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { LiveDelayBadge(timeshiftOffsetSec, behindLive) }
                Spacer(Modifier.height(10.dp))
            }
        }
        // Band B — the tools. Each cluster hugs its own screen edge and the gap between them is the
        // slack a focused button expands into, so growth is always toward the centre: the left cluster
        // pushes only the buttons to its right, the right cluster only those to its left. Walk either
        // cluster outward-in and nothing you have already passed ever moves.
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().focusRequester(toolsFocus).focusGroup()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                // The ORDER comes from core's canonical list, not from the order these lines
                // happen to be written in. Each control keeps its own composable and its own
                // condition; only the sequence is shared, which is what makes this bar and the
                // phone's read alike. The `when` is exhaustive, so a control added to the shared
                // list cannot be silently missing here.
                PlayerControl.clusterFor(tv = true, cluster = ControlCluster.MEDIA).forEach { control ->
                    when (control) {
                        // Go Live leads the media cluster, but only while there is actually a live
                        // edge to go back to: at the edge it is absent and the tools sit flush left,
                        // and falling behind inserts it and pushes them right.
                        PlayerControl.GO_LIVE -> if (goLive != null) {
                            GoLiveButton(goLive, timeshiftOffsetSec, behindLive, besideGoLive)
                        }
                        PlayerControl.VOLUME ->
                            CtrlButton(modifier = Modifier.focusRequester(besideGoLive), icon = volumeIcon(volume), label = stringResource(R.string.player_tool_volume)) { onOpenDialog(HudDialog.VOLUME) }
                        PlayerControl.SPEED ->
                            SpeedButton(label = speedLabel, active = speedLabel != stringResource(R.string.player_speed_normal_short), toolLabel = stringResource(R.string.player_tool_speed)) { onOpenDialog(HudDialog.SPEED) }
                        PlayerControl.SUBTITLES ->
                            CtrlButton(OwnTVIcon.SUBTITLE, badge = subCount.takeIf { it > 0 }, label = stringResource(R.string.player_tool_subtitles)) { onOpenDialog(HudDialog.SUBS) }
                        PlayerControl.AUDIO ->
                            CtrlButton(OwnTVIcon.AUDIO, badge = audioCount.takeIf { it > 1 }, label = stringResource(R.string.player_tool_audio)) { onOpenDialog(HudDialog.AUDIO) }
                        // Favorite the current channel/movie/series without leaving the stream (coral
                        // heart = on, the same colour the marker has on posters and in browse rows).
                        PlayerControl.FAVOURITE -> if (onToggleFavorite != null) {
                            CtrlButton(OwnTVIcon.FAVORITE, active = favorite, activeTint = OwnTVTheme.colors.favorite, label = stringResource(R.string.player_tool_favorite)) { onToggleFavorite() }
                        }
                        // "Go back to…" — jump straight to a time in this channel's archive. Only on
                        // catch-up channels. CATCHUP (a TV with a replay loop): REWIND is already the
                        // transport button beside it, and a plain clock would not say which of the
                        // two time controls this is.
                        PlayerControl.CATCH_UP -> if (onOpenJumpBack != null) {
                            CtrlButton(OwnTVIcon.CATCHUP, label = stringResource(if (jumpBackIsArchive) R.string.content_channel_archive else R.string.player_tool_catchup)) { onOpenJumpBack() }
                        }
                        // Back to the channel watched before; present only once there is one.
                        PlayerControl.PREVIOUS_CHANNEL -> if (onPreviousChannel != null) {
                            CtrlButton(OwnTVIcon.HISTORY, label = stringResource(R.string.player_previous_channel)) { onPreviousChannel() }
                        }
                        // Sports Hub: only for a channel started from a match.
                        PlayerControl.OTHER_CHANNELS -> if (onOtherChannels != null) {
                            CtrlButton(OwnTVIcon.LIST, label = stringResource(R.string.sports_other_channels_count, otherChannelsCount)) { onOtherChannels() }
                        }
                        // Not shown on the TV: Back from the player already returns to the match page.
                        PlayerControl.MATCH -> Unit
                        // The same channel in another quality, category or playlist. Live only; the
                        // list is read when it opens.
                        PlayerControl.SOURCES -> if (hasSources) {
                            CtrlButton(OwnTVIcon.PLAYLIST, label = stringResource(R.string.player_tool_sources)) { onOpenDialog(HudDialog.SOURCES) }
                        }
                        // Belongs to the tools cluster; `clusterFor` never hands them to this loop.
                        PlayerControl.BRIGHTNESS, PlayerControl.CHANNEL_LIST, PlayerControl.ENGINE,
                        PlayerControl.ASPECT, PlayerControl.QUALITY, PlayerControl.MINI_PLAYER, PlayerControl.AUDIO_ONLY,
                        PlayerControl.MULTIVIEW, PlayerControl.RECORD, PlayerControl.SLEEP_TIMER,
                        PlayerControl.INFO, PlayerControl.REPORT,
                        -> Unit
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                // The ORDER is core's, exactly as in the media cluster above. Each control
                // keeps its own composable and condition; only the sequence is shared.
                PlayerControl.clusterFor(tv = true, cluster = ControlCluster.TOOLS).forEach { control ->
                    when (control) {
                        PlayerControl.ENGINE -> {
                            // Live "compatibility mode" (Live TV + channels opened from the Guide):
                            // pin this channel to mpv. The pill shows the active engine and flips on
                            // click (teal while pinned to mpv).
                            if (onToggleCompatMode != null) {
                                EngineToggle(label = stringResource(if (compatMode == true) R.string.player_engine_mpv else R.string.player_engine_exo), active = compatMode == true, toolLabel = stringResource(R.string.player_tool_engine)) { onToggleCompatMode() }
                            }
                            // VOD engine toggle (Movies/Series): flip THIS movie/episode between mpv
                            // and ExoPlayer. The pill shows the active engine (teal while ExoPlayer
                            // owns playback).
                            if (onToggleVodEngine != null) {
                                EngineToggle(label = stringResource(if (vodOnExo == true) R.string.player_engine_exo else R.string.player_engine_mpv), active = vodOnExo == true, toolLabel = stringResource(R.string.player_tool_engine)) { onToggleVodEngine() }
                            }
                        }
                        // Aspect/zoom works in every mode now — direct mode resizes the surface view
                        // itself (see MpvVideoSurface), GL mode scales internally.
                        // A press steps to the next mode (named beside the label, so each press shows
                        // where it landed); OK held opens the whole list.
                        PlayerControl.ASPECT ->
                            CtrlButton(
                                OwnTVIcon.ASPECT,
                                active = zoomMode != ZoomMode.FIT,
                                label = stringResource(R.string.player_tool_aspect),
                                value = stringResource(zoomMode.labelRes),
                                onLongClick = { onOpenDialog(HudDialog.ZOOM) },
                            ) { player.setZoomModeByUser(ZoomMode.entries[(zoomMode.ordinal + 1) % ZoomMode.entries.size]) }
                        // Only when this stream offers several; tinted while a pick overrides Auto.
                        PlayerControl.QUALITY -> {
                            val qualities by player.videoQualities.collectAsStateWithLifecycle()
                            val pick by player.videoQualityPick.collectAsStateWithLifecycle()
                            if (qualities.isNotEmpty()) {
                                CtrlButton(OwnTVIcon.VIDEO, active = pick != null, label = stringResource(R.string.player_tool_quality)) { onOpenDialog(HudDialog.QUALITY) }
                            }
                        }
                        PlayerControl.MINI_PLAYER -> if (onPip != null) {
                            CtrlButton(OwnTVIcon.PIP, label = stringResource(R.string.player_tool_mini)) { onPip() }
                        }
                        PlayerControl.AUDIO_ONLY -> if (onAudioMode != null) {
                            CtrlButton(OwnTVIcon.HEADPHONES, label = stringResource(R.string.player_tool_audio_only)) { onAudioMode() }
                        }
                        // Live only, and only once the user has switched Multiview on: four tiles
                        // from the channel already playing. Next to the mini-player button, which is
                        // its nearest relative.
                        PlayerControl.MULTIVIEW -> if (onMultiview != null) {
                            CtrlButton(OwnTVIcon.LIST_GRID, label = stringResource(R.string.multiview_button)) { onMultiview() }
                        }
                        // Record what is already on screen. Present only when the setting is on, so
                        // it never needs to explain itself here — the trade-off was accepted when it
                        // was enabled. Tinted while running, and the label flips, because
                        // "Record" on a button that is already recording is the kind of thing that
                        // loses an hour of somebody's evening.
                        PlayerControl.RECORD -> if (onRecordThis != null) {
                            CtrlButton(
                                OwnTVIcon.LIVE_TV,
                                active = recordingThis,
                                activeTint = androidx.compose.ui.graphics.Color(0xFFEF4444),
                                label = stringResource(
                                    if (recordingThis) R.string.recording_stop else R.string.recording_record,
                                ),
                            ) { onRecordThis() }
                        }
                        // Stop after a while; tinted while a countdown is running.
                        PlayerControl.SLEEP_TIMER ->
                            CtrlButton(OwnTVIcon.BEDTIME, active = sleepRunning, label = stringResource(R.string.player_sleep_timer)) { onOpenDialog(HudDialog.SLEEP_TIMER) }
                        // Stream technical info (codec/res/HDR/bitrate/decoder/audio/buffer) —
                        // toggles the overlay. Parked at the far right, where the redundant
                        // exit-fullscreen button used to sit (Back already leaves the player, so
                        // that button never did anything the remote couldn't).
                        PlayerControl.INFO -> if (onInfo != null) {
                            CtrlButton(OwnTVIcon.INFO, active = infoOn, label = stringResource(R.string.player_tool_info)) { onInfo() }
                        }
                        // "Report this stream": copies the readout the user is looking at into the
                        // playback log, so a "this channel judders" complaint carries the
                        // codec/decoder/bitrate that caused it. Only offered while the info overlay
                        // is open — there is nothing to report otherwise, and the bar stays as short
                        // as it was for everyone who never needs this. That is the rule on both
                        // apps.
                        PlayerControl.REPORT -> if (infoOn && onReport != null) {
                            CtrlButton(OwnTVIcon.SHARE, label = stringResource(R.string.player_tool_report)) { onReport() }
                        }
                        // Belongs to the media cluster; `clusterFor` never hands them to this loop.
                        PlayerControl.GO_LIVE, PlayerControl.VOLUME, PlayerControl.BRIGHTNESS,
                        PlayerControl.SPEED, PlayerControl.SUBTITLES, PlayerControl.AUDIO,
                        PlayerControl.FAVOURITE, PlayerControl.CATCH_UP, PlayerControl.PREVIOUS_CHANNEL,
                        PlayerControl.OTHER_CHANNELS, PlayerControl.MATCH, PlayerControl.SOURCES, PlayerControl.CHANNEL_LIST,
                        -> Unit
                    }
                }
            }
        }
    }
}

private fun volumeIcon(volume: Int): OwnTVIcon = when {
    volume == 0 -> OwnTVIcon.VOLUME_MUTE
    volume < 50 -> OwnTVIcon.VOLUME_LOW
    else -> OwnTVIcon.VOLUME_HIGH
}

/** A film's seek bar and its two time caps — the only part of the dock that needs the position, so the
 *  only part that recomposes as it ticks. */
@Composable
private fun VodTimeline(player: PlaybackEngine, position: () -> Long, duration: Long, seekFocus: FocusRequester?, upFocus: FocusRequester?) {
    val seekStep by player.seekStepMs.collectAsStateWithLifecycle() // Settings -> Seek step
    val buffered by player.bufferedMs.collectAsStateWithLifecycle()
    val pos = position()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TimeCap(formatTime(pos), Alignment.Start)
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f)) {
            SeekBar(positionMs = pos, durationMs = duration, bufferedMs = buffered, stepMs = seekStep, onSeek = { player.seekBy(it) }, focusRequester = seekFocus, upFocus = upFocus)
        }
        Spacer(Modifier.width(12.dp))
        TimeCap(stringResource(R.string.player_time_remaining, formatTime((duration - pos).coerceAtLeast(0))), Alignment.End)
    }
}

/** Next-episode countdown card: "Next episode in Ns" + title, with Play now / Cancel. Play now advances
 *  immediately; Cancel suppresses the automatic advance for the current item. [seconds] is read inside,
 *  so the countdown redraws this card rather than the whole HUD. */
@Composable
internal fun NextEpisodeCard(
    seconds: () -> Int,
    title: String,
    playFocus: FocusRequester,
    onPlayNow: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    /** At the start of the end credits, staying means watching them: "Watch credits" instead of Cancel. */
    atCredits: Boolean = false,
) {
    Column(
        modifier = modifier
            .widthIn(max = 360.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(hudShade(0.82f))
            .padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Text(
            stringResource(R.string.player_next_episode, seconds()),
            style = tv.own.owntv.ui.theme.stageText(25, 600),
            color = hudAccent,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            title,
            style = tv.own.owntv.ui.theme.stageText(25, 500),
            color = hudInk,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            tv.own.owntv.ui.stage.StageButton(
                stringResource(R.string.player_play_now),
                onClick = onPlayNow,
                modifier = Modifier.focusRequester(playFocus),
                icon = OwnTVIcon.PLAY,
                tinted = true,
            )
            tv.own.owntv.ui.stage.StageButton(
                stringResource(if (atCredits) R.string.player_watch_credits else R.string.common_cancel),
                onClick = onCancel,
                icon = OwnTVIcon.CLOSE,
            )
        }
    }
}

/** The skip button: "Skip intro", "Skip credits", "Next episode"… — one press does what it says. */
@Composable
internal fun SkipPill(
    action: tv.own.owntv.player.SkipAction,
    focus: FocusRequester,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    tv.own.owntv.ui.stage.StageButton(
        stringResource(
            when (action) {
                tv.own.owntv.player.SkipAction.SKIP_INTRO -> R.string.player_skip_intro
                tv.own.owntv.player.SkipAction.SKIP_RECAP -> R.string.player_skip_recap
                tv.own.owntv.player.SkipAction.SKIP_CREDITS -> R.string.player_skip_credits
                tv.own.owntv.player.SkipAction.SKIP_PREVIEW -> R.string.player_skip_preview
                tv.own.owntv.player.SkipAction.NEXT_EPISODE -> R.string.content_action_next_episode
            },
        ),
        onClick = onSkip,
        modifier = modifier.focusRequester(focus),
        icon = OwnTVIcon.SKIP_NEXT,
        tinted = true,
    )
}

/** The 3-second notice at the end credits when they are skipped automatically: any key stays on them. */
@Composable
internal fun NextEpisodeNotice(title: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .widthIn(max = 360.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(hudShade(0.82f))
            .padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Text(
            stringResource(R.string.content_action_next_episode),
            style = tv.own.owntv.ui.theme.stageText(25, 600),
            color = hudAccent,
            fontWeight = FontWeight.Bold,
        )
        if (title.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                title,
                style = tv.own.owntv.ui.theme.stageText(25, 500),
                color = hudInk,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.player_keep_credits), style = tv.own.owntv.ui.theme.stageText(20, 500), color = hudInk)
    }
}
