package tv.own.owntv.features.setup

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.em
import androidx.tv.material3.Text
import kotlinx.coroutines.launch
import tv.own.owntv.R
import tv.own.owntv.core.theme.UiZoom
import tv.own.owntv.features.live.edgeScrollSpec
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.ui.stage.StageFocus
import tv.own.owntv.ui.stage.StageKeyHints
import tv.own.owntv.ui.stage.StagePill
import tv.own.owntv.ui.stage.StageSurface
import tv.own.owntv.ui.stage.stageBackground
import tv.own.owntv.ui.stage.stageGlass
import tv.own.owntv.ui.theme.StageColors
import tv.own.owntv.ui.theme.mpx
import tv.own.owntv.ui.theme.stageAccent
import tv.own.owntv.ui.theme.stageText

/** One footer button of a wizard step: its label and what OK on it does. */
internal class WizardAction(val label: String, val onClick: () -> Unit, val focus: FocusRequester? = null, val enabled: Boolean = true)

/** The five steps the dots show: which one a page belongs to. */
internal enum class WizardStep { LANGUAGE, DISPLAY, PROFILE, PLAYLIST, READY }

/**
 * Every setup step's frame: the Stage background, the OwnTV lockup top left, the step
 * dots top right, one glass panel (1040 wide, centred, from y 170) with a 42 px title, 19 px text and the
 * step's rows or cards, then [back] bottom-left and [next] bottom-right, and the key hints at the bottom.
 * Title, text and rows scroll when the screen is short and fade out where they go on; the buttons never
 * scroll, so they are always on screen. The gaps around the panel shrink with the screen (see [WizardFit]).
 * Back on the remote calls [back] (or [onBack] where the step has no Back button).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun WizardFrame(
    step: WizardStep,
    title: String,
    sub: String?,
    back: WizardAction?,
    next: WizardAction?,
    onBack: (() -> Unit)? = back?.onClick,
    width: Dp = 1040.mpx,
    /** More buttons beside Back (the display step's Reset). */
    extraLeft: List<WizardAction> = emptyList(),
    body: @Composable ColumnScope.() -> Unit = {},
) {
    if (onBack != null) BackHandler { onBack() }
    val a = stageAccent
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    BoxWithConstraints(Modifier.fillMaxSize().stageBackground(a.accent)) {
        // From the pixels at today's density: after a zoom change the scope's own Dp values are still the old ones.
        val density = LocalDensity.current
        val screenHeight = with(density) { constraints.maxHeight.toDp() }
        val screenWidth = with(density) { constraints.maxWidth.toDp() }
        val roomy = WizardFit.roominess(screenHeight / 1.mpx)
        fun gap(short: Int, full: Int) = (short + (full - short) * roomy).mpx
        val panelTop = gap(96, 170)
        val panelBottom = gap(64, 120)
        val inset = gap(24, 44)
        val hasButtons = back != null || next != null || extraLeft.isNotEmpty()
        // The OwnTV lockup: the play mark on its cream tile, the name beside it.
        Row(
            Modifier.padding(start = 64.mpx, top = gap(28, 56)),
            horizontalArrangement = Arrangement.spacedBy(14.mpx),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(44.mpx).background(LockupTile, RoundedCornerShape(12.mpx)), contentAlignment = Alignment.Center) {
                OwnTVIcon(OwnTVIcon.PLAY, LockupMark, Modifier.size(22.mpx))
            }
            Text(stringResource(R.string.app_name), style = stageText(24, 800), color = StageColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        StepDots(step, Modifier.align(Alignment.TopEnd).padding(end = 64.mpx, top = gap(38, 66)))

        Column(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = panelTop, bottom = panelBottom)
                .width(width.coerceAtMost(screenWidth - 128.mpx))
                .heightIn(max = screenHeight - panelTop - panelBottom)
                .stageGlass(32.mpx)
                // Up and Down move the focus; with nothing to focus that way (a page of text) they scroll.
                .onKeyEvent { e ->
                    val up = e.key == Key.DirectionUp
                    if (scroll.maxValue == 0 || e.type != KeyEventType.KeyDown || (!up && e.key != Key.DirectionDown)) return@onKeyEvent false
                    if (focus.moveFocus(if (up) FocusDirection.Up else FocusDirection.Down)) return@onKeyEvent true
                    if (up && !scroll.canScrollBackward || !up && !scroll.canScrollForward) return@onKeyEvent false
                    scope.launch { scroll.animateScrollBy(scroll.viewportSize * 0.6f * if (up) -1 else 1) }
                    true
                }
                .focusGroup(),
        ) {
            CompositionLocalProvider(LocalBringIntoViewSpec provides edgeScrollSpec) {
                Column(
                    Modifier
                        .weight(1f, fill = false)
                        .fadeScrollEdges(scroll)
                        .focusGroup()
                        .verticalScroll(scroll)
                        .padding(start = 48.mpx, end = 48.mpx, top = inset, bottom = if (hasButtons) 12.mpx else inset),
                ) {
                    Text(title, style = stageText(42, 800, (-1f / 46f).em), color = StageColors.Text)
                    if (!sub.isNullOrBlank()) {
                        Text(sub, style = stageText(19, 500).copy(lineHeight = 29.5f.mpxLine()), color = StageColors.Muted, modifier = Modifier.padding(top = 10.mpx))
                    }
                    Column(Modifier.padding(top = gap(18, 28)), verticalArrangement = Arrangement.spacedBy(6.mpx), content = body)
                }
            }
            if (hasButtons) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 48.mpx, end = 48.mpx, top = gap(8, 18), bottom = inset),
                    horizontalArrangement = Arrangement.spacedBy(12.mpx),
                ) {
                    (listOfNotNull(back) + extraLeft).forEach { b ->
                        StagePill(b.label, onClick = b.onClick, enabled = b.enabled, modifier = b.focus?.let { Modifier.focusRequester(it) } ?: Modifier)
                    }
                    Spacer(Modifier.weight(1f))
                    if (next != null) {
                        StagePill(
                            next.label, onClick = next.onClick, trailingIcon = OwnTVIcon.CHEVRON, enabled = next.enabled,
                            modifier = next.focus?.let { Modifier.focusRequester(it) } ?: Modifier,
                        )
                    }
                }
            }
        }
        StageKeyHints(
            listOf(
                stringResource(R.string.common_ok) to stringResource(R.string.content_key_select),
                stringResource(R.string.common_back) to stringResource(R.string.setup_key_previous_step),
            ),
            Modifier.align(Alignment.BottomCenter).padding(bottom = gap(18, 44)),
            textSize = 15,
        )
    }
}

/**
 * How the wizard fits a short screen, a car display above all. Its height is counted in design pixels
 * (1080 on a TV at the default zoom); a large zoom leaves fewer of them.
 */
internal object WizardFit {
    /** Below this height the panel would show little more than its buttons, so the zoom stops here. */
    const val MIN_HEIGHT = 640f
    private const val FULL_HEIGHT = 1080f

    /** The density the wizard is drawn at: [density], lowered until [heightPx] holds [MIN_HEIGHT]. */
    fun density(density: Float, heightPx: Int): Float =
        if (heightPx <= 0) density else minOf(density, heightPx / MIN_HEIGHT.mpx.value)

    /** The largest zoom step that still changes the wizard on a screen of [heightPx] at [screenDensity]. */
    fun maxZoom(screenDensity: Float, heightPx: Int): Int {
        val percent = density(Float.MAX_VALUE, heightPx) / screenDensity * 100f + 0.01f // a limit exactly on a step must not round below it
        return UiZoom.clamp((percent / UiZoom.STEP).coerceAtMost(UiZoom.MAX.toFloat()).toInt() * UiZoom.STEP)
    }

    /** 0 on the shortest screen the wizard is drawn for .. 1 from the full TV height on. */
    fun roominess(height: Float): Float = ((height - MIN_HEIGHT) / (FULL_HEIGHT - MIN_HEIGHT)).coerceIn(0f, 1f)
}

/** Fades the content out at an edge it continues past: the sign that there is more to scroll to. */
private fun Modifier.fadeScrollEdges(scroll: ScrollState): Modifier = this
    // A layer of its own only while there is something to fade: it costs fill rate.
    .graphicsLayer { compositingStrategy = if (scroll.maxValue > 0) CompositingStrategy.Offscreen else CompositingStrategy.Auto }
    .drawWithContent {
        drawContent()
        val fade = 44.mpx.toPx()
        if (scroll.canScrollBackward) {
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black), 0f, fade), size = Size(size.width, fade), blendMode = BlendMode.DstIn)
        }
        if (scroll.canScrollForward) {
            val top = size.height - fade
            drawRect(
                Brush.verticalGradient(listOf(Color.Black, Color.Transparent), top, size.height),
                topLeft = Offset(0f, top), size = Size(size.width, fade), blendMode = BlendMode.DstIn,
            )
        }
    }

/** The dots: past steps accent, the current one a 26 px accent bar with its name, later ones white 18%. */
@Composable
private fun StepDots(current: WizardStep, modifier: Modifier) {
    val a = stageAccent
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(14.mpx), verticalAlignment = Alignment.CenterVertically) {
        WizardStep.entries.forEach { s ->
            val on = s == current
            val reached = s.ordinal <= current.ordinal
            Row(horizontalArrangement = Arrangement.spacedBy(8.mpx), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(width = if (on) 26.mpx else 10.mpx, height = 10.mpx)
                        .background(if (reached) a.accent else StageColors.Ink.copy(alpha = 0.18f), RoundedCornerShape(5.mpx)),
                )
                if (on) Text(stringResource(s.labelRes), style = stageText(15, 700), color = StageColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private val WizardStep.labelRes: Int get() = when (this) {
    WizardStep.LANGUAGE -> R.string.settings_language
    WizardStep.DISPLAY -> R.string.setup_step_display
    WizardStep.PROFILE -> R.string.settings_group_profile
    WizardStep.PLAYLIST -> R.string.setup_step_playlist
    WizardStep.READY -> R.string.setup_step_ready
}

/** One choice card of a step (`.tile2`): icon, 23 px title, 16 px line; focused = FX. */
internal class WizardCard(val icon: OwnTVIcon, val title: String, val line: String, val onClick: () -> Unit)

/**
 * The cards side by side, equal widths and heights, 16 apart; the first takes [firstFocus]. Each card is
 * as tall as the tallest and starts its icon at the top, so a one-line card lines up with a two-line one.
 */
@Composable
internal fun WizardCards(cards: List<WizardCard>, firstFocus: FocusRequester? = null) {
    Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(16.mpx)) {
        cards.forEachIndexed { i, card ->
            StageSurface(
                onClick = card.onClick,
                radius = 22.mpx,
                focusStyle = StageFocus.FX,
                idle = Modifier.background(StageColors.Ink.copy(alpha = 0.05f), RoundedCornerShape(22.mpx)),
                contentAlignment = Alignment.TopStart,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 170.mpx)
                    .then(if (i == 0 && firstFocus != null) Modifier.focusRequester(firstFocus) else Modifier),
            ) { focused ->
                Column(Modifier.fillMaxWidth().padding(24.mpx)) {
                    OwnTVIcon(card.icon, if (focused) StageColors.Text else StageColors.Muted, Modifier.size(30.mpx))
                    Text(card.title, style = stageText(23, 800), color = StageColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 18.mpx))
                    Text(card.line, style = stageText(16, 500).copy(lineHeight = 23.mpxLine()), color = StageColors.Muted, modifier = Modifier.padding(top = 6.mpx))
                }
            }
        }
    }
}

private val LockupTile = Color(0xFFEFE6D2)
private val LockupMark = Color(0xFF14535C)

@Composable
private fun Float.mpxLine() = with(LocalDensity.current) { this@mpxLine.mpx.toSp() }

@Composable
private fun Int.mpxLine() = toFloat().mpxLine()
