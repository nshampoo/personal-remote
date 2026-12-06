package com.shampoe.remote

import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

// Clip, a buzz on touch-down, and a brief lighten while pressed, like a physical key.
// The system haptic (performHapticFeedback) never reached this phone's motor, and the motor has
// no strength control, so we run it directly for a fixed time.
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.press(
    shape: Shape,
    label: String? = null,
    role: Role = Role.Button,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val vibrator = LocalContext.current.getSystemService(Vibrator::class.java)
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    // Watch press events, not `pressed`: a quick tap flips it on and off within one frame.
    LaunchedEffect(source) {
        source.interactions.collect {
            if (it is PressInteraction.Press) vibrator?.vibrate(VibrationEffect.createOneShot(TAP_MILLIS, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }
    clip(shape)
        .drawWithContent {
            drawContent()
            if (pressed) drawRect(Color.White.copy(alpha = 0.16f))
        }
        .combinedClickable(
            interactionSource = source,
            indication = null,
            role = role,
            onLongClick = onLongClick,
            onClick = onClick,
        )
        .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier)
}

private const val TAP_MILLIS = 70L

// A category-colored card with a faint circle in one corner for depth.
@Composable
fun Tile(
    colors: List<Color>,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    padding: Int = 18,
    blob: Alignment = Alignment.TopEnd,
    content: @Composable ColumnScope.() -> Unit,
) {
    val right = blob == Alignment.TopEnd || blob == Alignment.BottomEnd
    val top = blob == Alignment.TopEnd || blob == Alignment.TopStart
    Box(
        modifier.clip(shape).background(gradient(colors)).drawBehind {
            val r = 85.dp.toPx()
            val x = if (right) size.width - r + 60.dp.toPx() else r - 60.dp.toPx()
            val y = if (top) r - 70.dp.toPx() else size.height - r + 70.dp.toPx()
            drawCircle(Color.White.copy(alpha = 0.14f), r, Offset(x, y))
        },
    ) {
        Column(Modifier.padding(padding.dp), content = content)
    }
}

@Composable
fun Label(text: String, color: Color = TileMuted, modifier: Modifier = Modifier) =
    Text(text, color = color, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = modifier)

@Composable
fun Chip(modifier: Modifier = Modifier, horizontal: Int = 12, vertical: Int = 7, content: @Composable () -> Unit) {
    Row(
        modifier.clip(CircleShape).background(ChipBg).padding(horizontal = horizontal.dp, vertical = vertical.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) { content() }
}

@Composable
fun RouteBullet(route: String, size: Int, ring: Boolean = false) {
    Box(
        Modifier.size(size.dp)
            .drawBehind { if (ring) drawCircle(Color.White.copy(alpha = 0.9f), this.size.minDimension / 2 + 4.dp.toPx()) }
            .background(MtaRed, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(route, color = Color.White, fontSize = (size * 0.56f).sp, fontWeight = FontWeight.Bold)
    }
}

// A number that rolls to its new value instead of jumping.
@Composable
fun Rolling(text: String, style: TextStyle) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (slideInVertically(tween(300)) { it } + fadeIn(tween(300))) togetherWith
                (slideOutVertically(tween(300)) { -it } + fadeOut(tween(300)))
        },
        label = "rolling",
    ) { Text(it, style = style) }
}

fun big(size: TextUnit, weight: FontWeight = FontWeight.Bold, color: Color = Ink) =
    TextStyle(color = color, fontSize = size, fontWeight = weight, lineHeight = size)

// A sheet over a dimmed scrim. Closes on a tap outside, a swipe down on the grabber, or back.
@Composable
fun Sheet(visible: Boolean, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    AnimatedVisibility(visible, enter = fadeIn(tween(250)), exit = fadeOut(tween(200))) {
        Box(Modifier.fillMaxSize().background(Color(0x99050310)).clickable(interactionSource = null, indication = null, onClick = onClose))
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            visible,
            enter = slideInVertically(tween(250)) { it },
            exit = slideOutVertically(tween(200)) { it },
        ) {
            var drag by remember { mutableFloatStateOf(0f) }
            val maxHeight = LocalConfiguration.current.screenHeightDp.dp * 0.9f
            Column(
                Modifier.fillMaxWidth().heightIn(max = maxHeight)
                    .offset { IntOffset(0, drag.roundToInt()) }
                    .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)).background(Bg)
                    .clickable(interactionSource = null, indication = null) {},
            ) {
                // The scrolling content takes vertical drags, so the swipe-down handle is the top strip.
                Box(
                    Modifier.fillMaxWidth().height(36.dp).pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = { if (drag > 100.dp.toPx()) onClose(); drag = 0f },
                            onDragCancel = { drag = 0f },
                        ) { _, dy -> drag = (drag + dy).coerceAtLeast(0f) }
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(44.dp, 5.dp).background(Surface2, CircleShape))
                }
                Column(
                    Modifier.verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 30.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    content = content,
                )
            }
        }
    }
}

// A plain square-ish key in the surface color.
@Composable
fun Key(
    modifier: Modifier,
    background: Brush = SolidColor(Surface2),
    shape: Shape = RoundedCornerShape(22.dp),
    label: String? = null,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.press(shape, label, onClick = onClick).background(background), contentAlignment = Alignment.Center, content = content)
}

fun solid(color: Color) = SolidColor(color)
