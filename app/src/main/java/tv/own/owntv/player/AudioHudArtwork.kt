package tv.own.owntv.player

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.ui.theme.StagePalette
import tv.own.owntv.ui.theme.animationsOn
import tv.own.owntv.ui.theme.drawEllipticalGlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun AudioHudBackdrop(accent: Color, modifier: Modifier = Modifier) {
    val palette = StagePalette.Dark
    val center = lerp(palette.glassTint, accent, 0.21f)
    val motion = if (animationsOn) {
        rememberInfiniteTransition().animateFloat(-1f, 1f, infiniteRepeatable(tween(40_000), RepeatMode.Reverse))
    } else null
    Canvas(modifier.fillMaxSize().background(palette.page)) {
        val drift = motion?.value ?: 0f
        drawEllipticalGlow(
            listOf(center, palette.glassTint, Color.Transparent),
            listOf(0f, 0.49f, 1f),
            Offset(size.width * 0.30f + 16.dp.toPx() * drift, size.height * 0.38f + 10.dp.toPx() * drift),
            size.width * 0.83f,
            size.height * 0.92f,
        )
    }
}

@Composable
internal fun AudioHudDeck(artwork: Bitmap?, accent: Color, playing: Boolean, modifier: Modifier = Modifier) {
    val motion = if (playing && animationsOn) {
        rememberInfiniteTransition().animateFloat(0f, 360f, infiniteRepeatable(tween(6000, easing = LinearEasing)))
    } else null
    val armAngle by animateFloatAsState(if (playing) 24f else -9f, tween(800))
    val art = remember(artwork) { artwork?.asImageBitmap() }
    Box(modifier.size(268.dp)) {
        if (art != null) Image(
            art, null, Modifier.offset(x = (-26).dp, y = 14.dp).size(240.dp)
                .shadow(18.dp, RoundedCornerShape(10.dp)).clip(RoundedCornerShape(10.dp)),
            contentScale = ContentScale.Crop,
        )
        Canvas(Modifier.offset(x = 40.dp, y = 10.dp).size(248.dp)) {
            for (index in 0 until 24) {
                val angle = index * PI / 12
                val direction = Offset(cos(angle).toFloat(), sin(angle).toFloat())
                val length = motion?.value?.let { 12f + sin(index * 2.4 + it * PI / 28).toFloat() * 8f } ?: 4f
                drawLine(accent.copy(alpha = if (playing) 0.70f else 0.35f),
                    center + direction * 128.dp.toPx(), center + direction * (128 + length).dp.toPx(),
                    3.dp.toPx(), StrokeCap.Round)
            }
        }
        Box(
            Modifier.offset(x = 40.dp, y = 10.dp).size(248.dp).shadow(14.dp, CircleShape)
                .clip(CircleShape).background(Color(0xFF0D0D0D)),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                for (ring in 1..30) {
                    drawCircle(Color(0xFF171717), (ring * 4).dp.toPx(), style = Stroke(2.dp.toPx()))
                }
                drawCircle(
                    Brush.sweepGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.08f),
                        Color.Transparent, Color.Transparent, Color.White.copy(alpha = 0.06f), Color.Transparent)),
                )
                drawCircle(Color(0xFF050505), radius = size.minDimension / 2 - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
            }
            Box(
                Modifier.size(89.dp).shadow(3.dp, CircleShape).clip(CircleShape)
                    .background(StagePalette.Dark.glassTint),
                contentAlignment = Alignment.Center,
            ) {
                if (art != null) {
                    Image(art, null, Modifier.fillMaxSize().graphicsLayer { rotationZ = motion?.value ?: 0f }, contentScale = ContentScale.Crop)
                    Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF0B0B0B)))
                } else {
                    OwnTVIcon(OwnTVIcon.AUDIO, accent, Modifier.size(35.dp))
                }
            }
        }
        Canvas(Modifier.offset(x = 268.dp, y = (-6).dp).size(22.dp, 174.dp)) {
            val pivot = Offset(center.x, 8.dp.toPx())
            rotate(armAngle, pivot) {
                drawCircle(Color.Black.copy(alpha = 0.5f), 9.dp.toPx(), pivot + Offset(1.dp.toPx(), 2.dp.toPx()))
                drawCircle(Color(0xFFCFCFCF), 8.dp.toPx(), pivot)
                drawLine(Color(0xFFD4D4D4), pivot, Offset(pivot.x, 160.dp.toPx()), 4.dp.toPx(), StrokeCap.Round)
                drawRoundRect(
                    Color(0xFF2B2B2B), Offset(4.dp.toPx(), 152.dp.toPx()), Size(14.dp.toPx(), 22.dp.toPx()),
                    CornerRadius(3.dp.toPx()),
                )
            }
        }
    }
}
