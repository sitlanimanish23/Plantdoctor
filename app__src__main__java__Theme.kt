package com.stwstudio.plantdoctor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object PD {
    val cream = Color(0xFFFFF7EA)
    val ink = Color(0xFF0D0D0D)
    val text = ink
    val muted = Color(0xFF5B564C)
    val yellow = Color(0xFFFFE500)
    val cyan = Color(0xFF5CE1E6)
    val pink = Color(0xFFFF8FB1)
    val red = Color(0xFFFF4F6D)
    val green = Color(0xFF8DF53A)
    val purple = Color(0xFFC4B1FF)
    val blue = Color(0xFF2B3AE0)
    // text/icon accents that must stay readable on cream
    val lime = Color(0xFF0B7A3B)
    val emerald = Color(0xFF0E9F6E)
    val amber = Color(0xFFB45309)
    val danger = Color(0xFFD01F45)
}

val DisplayFont = FontFamily(Font(R.font.archivo_black, FontWeight.Black))
val BodyFont = FontFamily(
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_bold, FontWeight.Bold)
)

@Composable
fun PlantTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = PD.ink,
            onPrimary = Color.White,
            secondary = PD.green,
            background = PD.cream,
            surface = Color.White,
            onSurface = PD.ink,
            onBackground = PD.ink
        ),
        content = content
    )
}

@Composable
fun rememberHaptic(): () -> Unit {
    val h = LocalHapticFeedback.current
    return { h.performHapticFeedback(HapticFeedbackType.LongPress) }
}

/** serif = true ka matlab ab "display" (bhaari Archivo Black) font. */
@Composable
fun Txt(
    text: String,
    size: Int = 16,
    weight: FontWeight = FontWeight.Normal,
    color: Color = PD.text,
    modifier: Modifier = Modifier,
    align: TextAlign? = null,
    serif: Boolean = false,
    caps: Boolean = false
) {
    Text(
        text = if (caps) text.uppercase() else text,
        modifier = modifier,
        color = color,
        fontSize = size.sp,
        fontWeight = if (serif) FontWeight.Black else weight,
        textAlign = align,
        lineHeight = (size * (if (serif) 1.15f else 1.4f)).sp,
        letterSpacing = if (serif) (-0.3).sp else 0.sp,
        fontFamily = if (serif) DisplayFont else BodyFont
    )
}

/** Cream kaagaz par halka grid. */
@Composable
fun Aurora(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier
            .fillMaxSize()
            .background(PD.cream)
            .drawBehind {
                val step = 28.dp.toPx()
                val c = Color.Black.copy(alpha = 0.05f)
                var x = 0f
                while (x < size.width) {
                    drawLine(c, Offset(x, 0f), Offset(x, size.height), 1f)
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(c, Offset(0f, y), Offset(size.width, y), 1f)
                    y += step
                }
            },
        content = content
    )
}

/** Neo-brutalism ka buniyaadi dabba: moti kaali border + kathor offset shadow. Dabane par card shadow mein ghus jaata hai. */
@Composable
fun NeoBox(
    modifier: Modifier = Modifier,
    fill: Color = Color.White,
    corner: Dp = 20.dp,
    shadow: Dp = 5.dp,
    border: Dp = 3.dp,
    pad: PaddingValues = PaddingValues(16.dp),
    align: Alignment.Horizontal = Alignment.Start,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val press by animateDpAsState(targetValue = if (pressed) shadow else 0.dp, animationSpec = tween(70), label = "neo")
    val shape = RoundedCornerShape(corner)
    var m = modifier
        .padding(end = shadow, bottom = shadow)
        .drawBehind {
            drawRoundRect(Color.Black, Offset(shadow.toPx(), shadow.toPx()), size, CornerRadius(corner.toPx()))
        }
        .graphicsLayer { translationX = press.toPx(); translationY = press.toPx() }
        .clip(shape)
        .background(fill)
        .border(border, Color.Black, shape)
    if (onClick != null) {
        m = m.clickable(interactionSource = src, indication = null, onClick = onClick)
    }
    Column(m.padding(pad), horizontalAlignment = align, content = content)
}

@Composable
fun Glass(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    corner: Dp = 26.dp,
    fill: Color = Color.White,
    content: @Composable ColumnScope.() -> Unit
) {
    NeoBox(modifier, fill, corner, onClick = onClick, content = content)
}

@Composable
fun GlowButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    fill: Color = PD.green,
    onClick: () -> Unit
) {
    val tick = rememberHaptic()
    NeoBox(
        modifier.graphicsLayer { alpha = if (enabled) 1f else 0.45f },
        fill = fill, corner = 16.dp, shadow = 5.dp, border = 3.dp,
        pad = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        align = Alignment.CenterHorizontally,
        onClick = if (enabled) ({ tick(); onClick() }) else null
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = PD.ink)
                Spacer(Modifier.width(8.dp))
            }
            Txt(text, 15, FontWeight.Bold, caps = true)
        }
    }
}

@Composable
fun SoftButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    NeoBox(
        modifier, fill = Color.White, corner = 14.dp, shadow = 3.dp, border = 2.5.dp,
        pad = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        align = Alignment.CenterHorizontally, onClick = onClick
    ) { Txt(text, 14, FontWeight.Medium) }
}

@Composable
fun Pill(text: String, selected: Boolean, onClick: () -> Unit) {
    NeoBox(
        fill = if (selected) PD.yellow else Color.White, corner = 50.dp, shadow = 3.dp, border = 2.5.dp,
        pad = PaddingValues(horizontal = 14.dp, vertical = 8.dp), onClick = onClick
    ) { Txt(text, 14, FontWeight.Medium) }
}

@Composable
fun Tag(text: String, fill: Color = PD.yellow) {
    NeoBox(
        fill = fill, corner = 50.dp, shadow = 2.dp, border = 2.dp,
        pad = PaddingValues(horizontal = 10.dp, vertical = 3.dp)
    ) { Txt(text, 10, FontWeight.Bold, caps = true) }
}

@Composable
fun IconBadge(icon: ImageVector, fill: Color = PD.yellow, box: Dp = 44.dp) {
    Box(
        Modifier
            .size(box)
            .drawBehind {
                drawCircle(Color.Black, size.minDimension / 2f, center + Offset(3.dp.toPx(), 3.dp.toPx()))
            }
            .clip(CircleShape)
            .background(fill)
            .border(2.5.dp, Color.Black, CircleShape),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = null, tint = PD.ink, modifier = Modifier.size(box * 0.5f)) }
}

@Composable
fun StatBox(value: String, label: String, fill: Color, modifier: Modifier = Modifier) {
    NeoBox(modifier, fill = fill, corner = 18.dp, shadow = 4.dp, border = 3.dp, pad = PaddingValues(12.dp)) {
        Txt(value, 28, serif = true)
        Txt(label, 10, FontWeight.Bold, caps = true)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Ticker(text: String) {
    NeoBox(
        Modifier.fillMaxWidth(), fill = PD.yellow, corner = 12.dp, shadow = 3.dp, border = 2.5.dp,
        pad = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = text,
            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, velocity = 50.dp),
            maxLines = 1,
            softWrap = false,
            fontFamily = BodyFont,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            letterSpacing = 1.sp,
            color = PD.ink
        )
    }
}

@Composable
fun MicOrb(listening: Boolean, orb: Dp = 84.dp, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val tick = rememberHaptic()
    val t = rememberInfiniteTransition(label = "mic")
    val pulse = if (listening) t.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing)),
        label = "pulse"
    ) else null
    Box(
        modifier
            .size(orb)
            .drawBehind {
                if (listening) {
                    for (i in 0..1) {
                        val p = ((pulse?.value ?: 0f) + i * 0.5f) % 1f
                        drawCircle(
                            color = Color.Black.copy(alpha = (1f - p) * 0.6f),
                            radius = (size.minDimension / 2f) * (1f + p * 0.8f),
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }
                drawCircle(Color.Black, size.minDimension / 2f, center + Offset(4.dp.toPx(), 4.dp.toPx()))
            }
            .clip(CircleShape)
            .background(if (listening) PD.red else PD.pink)
            .border(3.dp, Color.Black, CircleShape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { tick(); onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            if (listening) Icons.Filled.GraphicEq else Icons.Filled.Mic,
            contentDescription = "Mic", tint = PD.ink, modifier = Modifier.size(orb * 0.46f)
        )
    }
}

@Composable
fun ShimmerBar(modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "shimmer")
    val x = t.animateFloat(
        initialValue = -1f, targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "x"
    )
    Box(
        modifier
            .height(14.dp)
            .clip(RoundedCornerShape(7.dp))
            .border(2.dp, Color.Black, RoundedCornerShape(7.dp))
            .drawBehind {
                val w = size.width
                drawRect(
                    Brush.horizontalGradient(
                        listOf(Color.Black.copy(alpha = 0.04f), Color.Black.copy(alpha = 0.22f), Color.Black.copy(alpha = 0.04f)),
                        startX = w * (x.value - 0.5f), endX = w * (x.value + 0.5f)
                    )
                )
            }
    )
}

@Composable
fun Thinking(text: String) {
    val t = rememberInfiniteTransition(label = "think")
    val rot = t.animateFloat(
        initialValue = -14f, targetValue = 14f,
        animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "rot"
    )
    Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.graphicsLayer { rotationZ = rot.value }) { IconBadge(Icons.Filled.Eco, PD.green, 68.dp) }
        Spacer(Modifier.height(16.dp))
        Txt(text, 15, FontWeight.Bold, caps = true)
        Spacer(Modifier.height(18.dp))
        ShimmerBar(Modifier.fillMaxWidth(0.9f))
        Spacer(Modifier.height(10.dp))
        ShimmerBar(Modifier.fillMaxWidth(0.7f))
        Spacer(Modifier.height(10.dp))
        ShimmerBar(Modifier.fillMaxWidth(0.5f))
    }
}

@Composable
fun Appear(content: @Composable () -> Unit) {
    var on by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { on = true }
    AnimatedVisibility(visible = on, enter = fadeIn(tween(300)) + expandVertically(tween(300))) { content() }
}

@Composable
fun TopBar(title: String, onBack: (() -> Unit)?, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            NeoBox(
                fill = Color.White, corner = 14.dp, shadow = 3.dp, border = 2.5.dp,
                pad = PaddingValues(8.dp), onClick = onBack
            ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PD.ink) }
            Spacer(Modifier.width(12.dp))
        }
        Txt(title, 22, serif = true, caps = true, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
fun ScanHero(onClick: () -> Unit) {
    val t = rememberInfiniteTransition(label = "hero")
    val sweep = t.animateFloat(
        initialValue = 0.12f, targetValue = 0.88f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "sweep"
    )
    val breathe = t.animateFloat(
        initialValue = 0.94f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe"
    )
    NeoBox(
        Modifier.fillMaxWidth(), fill = PD.cyan, corner = 30.dp, shadow = 7.dp, border = 3.5.dp,
        pad = PaddingValues(14.dp), onClick = onClick
    ) {
        Box(Modifier.fillMaxWidth().height(210.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                val edge = 6.dp.toPx()
                val len = 34.dp.toPx()
                val sw = 4.dp.toPx()
                fun corner(cx: Float, cy: Float, dx: Float, dy: Float) {
                    drawLine(Color.Black, Offset(cx, cy), Offset(cx + dx * len, cy), sw, StrokeCap.Round)
                    drawLine(Color.Black, Offset(cx, cy), Offset(cx, cy + dy * len), sw, StrokeCap.Round)
                }
                corner(edge, edge, 1f, 1f)
                corner(size.width - edge, edge, -1f, 1f)
                corner(edge, size.height - edge, 1f, -1f)
                corner(size.width - edge, size.height - edge, -1f, -1f)
                val sy = size.height * sweep.value
                drawLine(Color.Black, Offset(edge, sy), Offset(size.width - edge, sy), 3.dp.toPx())
            }
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.graphicsLayer { scaleX = breathe.value; scaleY = breathe.value }) {
                    IconBadge(Icons.Filled.Eco, Color.White, 64.dp)
                }
                Spacer(Modifier.height(14.dp))
                Txt("Paudha pehchano", 25, serif = true, caps = true)
                Spacer(Modifier.height(10.dp))
                Row {
                    Tag("2 photo", PD.yellow)
                    Spacer(Modifier.width(6.dp))
                    Tag("AI + PlantNet", PD.pink)
                }
            }
        }
    }
}

@Composable
fun RowScope.DockItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        Modifier
            .weight(1f)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = PD.ink)
        Txt(label, 10, FontWeight.Bold, caps = true)
    }
}

@Composable
fun Dock(modifier: Modifier = Modifier, onPlants: () -> Unit, onMic: () -> Unit, onDoctor: () -> Unit) {
    Box(modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 12.dp)) {
        NeoBox(
            Modifier.fillMaxWidth(), fill = Color.White, corner = 26.dp, shadow = 5.dp,
            pad = PaddingValues(vertical = 10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                DockItem(Icons.Filled.Grass, "Paudhe", onPlants)
                Spacer(Modifier.width(92.dp))
                DockItem(Icons.Filled.LocalHospital, "Doctor", onDoctor)
            }
        }
        MicOrb(false, 70.dp, Modifier.align(Alignment.TopCenter).offset(y = (-26).dp), onMic)
    }
}
