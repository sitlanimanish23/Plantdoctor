package com.stwstudio.plantdoctor

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object PD {
    val bg0 = Color(0xFF020E07)
    val bg1 = Color(0xFF06261A)
    val lime = Color(0xFF9CFF57)
    val emerald = Color(0xFF1DD48A)
    val text = Color(0xFFE9FBEF)
    val muted = Color(0xFF9DBAA8)
    val amber = Color(0xFFFFC857)
    val danger = Color(0xFFFF7A7A)
    val ink = Color(0xFF03210F)
}

@Composable
fun PlantTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = PD.lime,
            onPrimary = PD.ink,
            secondary = PD.emerald,
            background = PD.bg0,
            surface = PD.bg1,
            onSurface = PD.text,
            onBackground = PD.text
        ),
        content = content
    )
}

@Composable
fun Txt(
    text: String,
    size: Int = 16,
    weight: FontWeight = FontWeight.Normal,
    color: Color = PD.text,
    modifier: Modifier = Modifier,
    align: TextAlign? = null,
    serif: Boolean = false
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = size.sp,
        fontWeight = weight,
        textAlign = align,
        lineHeight = (size * 1.35f).sp,
        fontFamily = if (serif) FontFamily.Serif else FontFamily.SansSerif
    )
}

@Composable
fun Aurora(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val t = rememberInfiniteTransition(label = "aurora")
    val a = t.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
        label = "a"
    )
    val b = t.animateFloat(
        initialValue = 1f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(13000, easing = LinearEasing), RepeatMode.Reverse),
        label = "b"
    )
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(PD.bg1, PD.bg0)))
            .drawBehind {
                val r = size.width * 0.95f
                val c1 = Offset(size.width * (0.1f + 0.7f * a.value), size.height * 0.10f)
                drawCircle(
                    brush = Brush.radialGradient(listOf(PD.emerald.copy(alpha = 0.30f), Color.Transparent), center = c1, radius = r),
                    radius = r, center = c1
                )
                val c2 = Offset(size.width * (0.2f + 0.7f * b.value), size.height * 0.92f)
                drawCircle(
                    brush = Brush.radialGradient(listOf(PD.lime.copy(alpha = 0.16f), Color.Transparent), center = c2, radius = r),
                    radius = r, center = c2
                )
            },
        content = content
    )
}

@Composable
fun Glass(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    corner: Dp = 26.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "press"
    )
    val shape = RoundedCornerShape(corner)
    var m = modifier
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clip(shape)
        .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.11f), Color.White.copy(alpha = 0.04f))))
        .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.04f))), shape)
    if (onClick != null) {
        m = m.clickable(interactionSource = src, indication = null, onClick = onClick)
    }
    Column(m.padding(18.dp), content = content)
}

@Composable
fun GlowButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "btn"
    )
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (enabled) 1f else 0.45f }
            .shadow(16.dp, shape, ambientColor = PD.lime, spotColor = PD.lime)
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(PD.lime, PD.emerald)))
            .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 15.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = PD.ink)
            Spacer(Modifier.width(10.dp))
        }
        Txt(text, 16, FontWeight.Bold, PD.ink)
    }
}

@Composable
fun SoftButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) { Txt(text, 15, FontWeight.Medium) }
}

@Composable
fun Pill(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    val fill: Brush = if (selected) {
        Brush.horizontalGradient(listOf(PD.lime, PD.emerald))
    } else {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.05f)))
    }
    Box(
        Modifier
            .clip(shape)
            .background(fill)
            .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) { Txt(text, 14, FontWeight.Medium, if (selected) PD.ink else PD.text) }
}

@Composable
fun MicOrb(listening: Boolean, orb: Dp = 84.dp, onClick: () -> Unit) {
    val t = rememberInfiniteTransition(label = "mic")
    val pulse = t.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing)),
        label = "pulse"
    )
    Box(
        Modifier
            .size(orb)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (listening) {
                for (i in 0..1) {
                    val p = (pulse.value + i * 0.5f) % 1f
                    drawCircle(
                        color = PD.lime.copy(alpha = (1f - p) * 0.35f),
                        radius = (orb.toPx() / 2f) * (1f + p * 0.9f)
                    )
                }
            }
        }
        Box(
            Modifier
                .size(orb)
                .shadow(18.dp, CircleShape, ambientColor = PD.lime, spotColor = PD.lime)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(PD.lime, PD.emerald))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (listening) Icons.Filled.GraphicEq else Icons.Filled.Mic,
                contentDescription = "Mic",
                tint = PD.ink,
                modifier = Modifier.size(orb * 0.44f)
            )
        }
    }
}

@Composable
fun Thinking(text: String) {
    val t = rememberInfiniteTransition(label = "think")
    val rot = t.animateFloat(
        initialValue = -12f, targetValue = 12f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "rot"
    )
    val sc = t.animateFloat(
        initialValue = 0.9f, targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "sc"
    )
    Column(
        Modifier.fillMaxWidth().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Filled.Eco, contentDescription = null, tint = PD.lime,
            modifier = Modifier.size(54.dp).graphicsLayer { rotationZ = rot.value; scaleX = sc.value; scaleY = sc.value }
        )
        Spacer(Modifier.height(14.dp))
        Txt(text, 16, color = PD.muted)
    }
}

@Composable
fun TopBar(title: String, onBack: (() -> Unit)?, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PD.text)
            }
        }
        Txt(
            title, 22, FontWeight.Bold,
            modifier = Modifier.weight(1f).padding(start = if (onBack == null) 12.dp else 0.dp)
        )
        trailing()
    }
}
