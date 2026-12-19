package com.example.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.IndigoHeroEnd
import com.example.ui.theme.IndigoHeroStart
import com.example.ui.theme.IndigoLight
import com.example.ui.theme.Mint400
import com.example.ui.theme.Mint500

@Composable
fun SpendWiseWalletLogo(
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height

                val leafPath = Path().apply {
                    moveTo(w * 0.44f, h * 0.30f)
                    cubicTo(w * 0.40f, h * 0.08f, w * 0.62f, h * 0.04f, w * 0.72f, h * 0.14f)
                    cubicTo(w * 0.68f, h * 0.28f, w * 0.56f, h * 0.32f, w * 0.44f, h * 0.30f)
                    close()
                }
                val leafBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFF43E8A8), Mint500),
                    start = Offset(w * 0.42f, h * 0.06f),
                    end = Offset(w * 0.70f, h * 0.32f)
                )
                val flapBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFF4A90FF), IndigoHeroStart),
                    start = Offset(w * 0.22f, h * 0.22f),
                    end = Offset(w * 0.80f, h * 0.48f)
                )
                val bodyBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFF7B4BFF), IndigoHeroStart, IndigoHeroEnd),
                    start = Offset(w * 0.10f, h * 0.30f),
                    end = Offset(w * 0.90f, h * 0.90f)
                )
                val claspBrush = Brush.linearGradient(colors = listOf(IndigoLight, IndigoHeroStart))

                onDrawBehind {
                    drawPath(path = leafPath, brush = leafBrush)
                    drawRoundRect(
                        brush = flapBrush,
                        topLeft = Offset(w * 0.18f, h * 0.24f),
                        size = Size(w * 0.64f, h * 0.22f),
                        cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
                    )
                    drawRoundRect(
                        brush = bodyBrush,
                        topLeft = Offset(w * 0.10f, h * 0.32f),
                        size = Size(w * 0.80f, h * 0.58f),
                        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
                    )
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(w * 0.62f, h * 0.52f),
                        size = Size(w * 0.30f, h * 0.19f),
                        cornerRadius = CornerRadius(w * 0.095f, w * 0.095f)
                    )
                    drawCircle(
                        brush = claspBrush,
                        radius = w * 0.055f,
                        center = Offset(w * 0.72f, h * 0.615f)
                    )
                }
            }
    )
}

@Composable
fun MintWalletBadge(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height

                val bodyBrush = Brush.linearGradient(
                    colors = listOf(Mint400, Color(0xFF0BB579)),
                    start = Offset(0f, h * 0.26f),
                    end = Offset(w, h * 0.92f)
                )

                onDrawBehind {
                    drawRoundRect(
                        color = Color(0xFF0A8F61),
                        topLeft = Offset(w * 0.18f, h * 0.16f),
                        size = Size(w * 0.64f, h * 0.24f),
                        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
                    )
                    drawRoundRect(
                        brush = bodyBrush,
                        topLeft = Offset(w * 0.08f, h * 0.28f),
                        size = Size(w * 0.84f, h * 0.60f),
                        cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
                    )
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(w * 0.60f, h * 0.49f),
                        size = Size(w * 0.34f, h * 0.20f),
                        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
                    )
                    drawCircle(
                        color = Mint500,
                        radius = w * 0.06f,
                        center = Offset(w * 0.71f, h * 0.59f)
                    )
                }
            }
    )
}

@Composable
fun SpendWiseWordmark(
    fontSize: TextUnit = 30.sp,
    modifier: Modifier = Modifier
) {
    Text(
        text = buildAnnotatedString {
            withStyle(
                SpanStyle(
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
            ) {
                append("Spend")
            }
            withStyle(
                SpanStyle(
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            ) {
                append("Wise")
            }
        },
        fontSize = fontSize,
        letterSpacing = (-0.6).sp,
        modifier = modifier
    )
}

@Composable
fun LavenderWaveBackdrop(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height

            val topWaveColor = if (isDark) Color(0xFF282266).copy(alpha = 0.70f) else Color(0xFFDDD8FC).copy(alpha = 0.85f)
            val topWaveAccent = if (isDark) Color(0xFF3E31A8).copy(alpha = 0.45f) else Color(0xFFC5BEFB).copy(alpha = 0.55f)
            val bottomWaveColor = if (isDark) Color(0xFF241E5C).copy(alpha = 0.65f) else Color(0xFFDDD9FC).copy(alpha = 0.75f)

            val topLeftWave = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.62f, 0f)
                cubicTo(w * 0.46f, h * 0.14f, w * 0.24f, h * 0.12f, 0f, h * 0.26f)
                close()
            }
            val topRightWave = Path().apply {
                moveTo(w * 0.48f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.24f)
                cubicTo(w * 0.78f, h * 0.19f, w * 0.62f, h * 0.10f, w * 0.48f, 0f)
                close()
            }
            val bottomWave = Path().apply {
                moveTo(0f, h * 0.86f)
                cubicTo(w * 0.28f, h * 0.78f, w * 0.65f, h * 0.96f, w, h * 0.84f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }

            onDrawBehind {
                drawPath(topLeftWave, color = topWaveColor)
                drawPath(topRightWave, color = topWaveAccent)
                drawPath(bottomWave, color = bottomWaveColor)
            }
        }
    )
}
