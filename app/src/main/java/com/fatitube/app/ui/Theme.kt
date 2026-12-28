package com.fatitube.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val Violet = Color(0xFF7C4DFF)
val Electric = Color(0xFF2979FF)
val Cyan = Color(0xFF00E5FF)

@Composable
fun FatiTheme(dark: Boolean, content: @Composable () -> Unit) {
    val colors = if (dark) darkColorScheme(
        primary = Color(0xFFB7A1FF), secondary = Cyan,
        background = Color(0xFF100B26), surface = Color(0xFF1B1537)
    ) else lightColorScheme(
        primary = Color(0xFF5B2EE0), secondary = Electric,
        background = Color(0xFFF1EEFF), surface = Color.White
    )
    MaterialTheme(colorScheme = colors, content = content)
}

/** Cahaya warna di belakang kaca. Digambar sekali per frame, hemat RAM. */
@Composable
fun LiquidBackground(content: @Composable BoxScope.() -> Unit) {
    val base = MaterialTheme.colorScheme.background
    Box(
        Modifier.fillMaxSize().background(base).drawBehind {
            fun glow(color: Color, x: Float, y: Float) {
                val center = Offset(size.width * x, size.height * y)
                val radius = size.width * 0.8f
                drawCircle(
                    Brush.radialGradient(listOf(color.copy(alpha = 0.45f), Color.Transparent), center, radius),
                    radius, center
                )
            }
            glow(Violet, 0.05f, 0.08f)
            glow(Cyan, 1f, 0.42f)
            glow(Electric, 0.15f, 0.92f)
        },
        content = content
    )
}

/** Panel kaca: isian tembus pandang dengan pantulan cahaya di tepi. */
@Composable
fun Glass(
    modifier: Modifier = Modifier,
    corner: Dp = 26.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(corner)
    val top = Color.White.copy(alpha = if (dark) 0.14f else 0.72f)
    val bottom = Color.White.copy(alpha = if (dark) 0.05f else 0.40f)
    val rim = Color.White.copy(alpha = if (dark) 0.40f else 0.95f)
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        Column(
            modifier.clip(shape)
                .background(Brush.verticalGradient(listOf(top, bottom)))
                .border(1.dp, Brush.linearGradient(listOf(rim, Color.Transparent, rim.copy(alpha = 0.25f))), shape),
            content = content
        )
    }
}
