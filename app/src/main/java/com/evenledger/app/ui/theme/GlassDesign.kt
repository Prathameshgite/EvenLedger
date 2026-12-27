package com.evenledger.app.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Immutable
data class EvenLedgerGlassTokens(
    val isDark: Boolean,
    val backdropTop: Color,
    val backdropMid: Color,
    val backdropBottom: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbAccent: Color,
    val cardFill: Brush,
    val elevatedFill: Brush,
    val selectedCardFill: Brush,
    val dockFill: Brush,
    val innerTileFill: Brush,
    val borderBrush: Brush,
    val selectedBorderBrush: Brush,
    val topSheenColor: Color,
    val primaryButtonBrush: Brush,
    val primaryButtonContent: Color,
    val secondaryChipFill: Color,
    val secondaryChipBorder: Color,
    val shadowTint: Color
)

fun buildGlassTokens(isDark: Boolean, colorScheme: ColorScheme, useDynamicColor: Boolean): EvenLedgerGlassTokens {
    val accentPrimary = if (useDynamicColor) colorScheme.primary else Color(0xFF14996F)
    val accentSecondary = if (useDynamicColor) colorScheme.secondary else Color(0xFF3FA8E0)
    val accentWarm = if (useDynamicColor) colorScheme.tertiary else Color(0xFFE88468)

    return if (isDark) {
        EvenLedgerGlassTokens(
            isDark = true,
            backdropTop = Color(0xFF06110E),
            backdropMid = Color(0xFF091B16),
            backdropBottom = Color(0xFF06131C),
            orbPrimary = accentPrimary.copy(alpha = 0.28f),
            orbSecondary = accentSecondary.copy(alpha = 0.22f),
            orbAccent = accentWarm.copy(alpha = 0.14f),
            cardFill = Brush.verticalGradient(
                listOf(
                    Color(0xFF183029).copy(alpha = 0.72f),
                    Color(0xFF0D1D19).copy(alpha = 0.56f)
                )
            ),
            elevatedFill = Brush.verticalGradient(
                listOf(
                    Color(0xFF1D3A31).copy(alpha = 0.80f),
                    Color(0xFF10241F).copy(alpha = 0.64f)
                )
            ),
            selectedCardFill = Brush.verticalGradient(
                listOf(
                    Color(0xFF194B3C).copy(alpha = 0.86f),
                    Color(0xFF0E2D24).copy(alpha = 0.68f)
                )
            ),
            dockFill = Brush.verticalGradient(
                listOf(
                    Color(0xFF1A342C).copy(alpha = 0.88f),
                    Color(0xFF0D1C18).copy(alpha = 0.78f)
                )
            ),
            innerTileFill = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.08f),
                    Color.White.copy(alpha = 0.03f)
                )
            ),
            borderBrush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.30f),
                    Color.White.copy(alpha = 0.08f),
                    accentPrimary.copy(alpha = 0.24f)
                )
            ),
            selectedBorderBrush = Brush.linearGradient(
                colors = listOf(
                    colorScheme.primary.copy(alpha = 0.85f),
                    Color.White.copy(alpha = 0.28f)
                )
            ),
            topSheenColor = Color.White.copy(alpha = 0.18f),
            primaryButtonBrush = Brush.verticalGradient(
                listOf(
                    colorScheme.primary,
                    Color(0xFF47B892)
                )
            ),
            primaryButtonContent = colorScheme.onPrimary,
            secondaryChipFill = Color.White.copy(alpha = 0.09f),
            secondaryChipBorder = Color.White.copy(alpha = 0.20f),
            shadowTint = Color.Black.copy(alpha = 0.55f)
        )
    } else {
        EvenLedgerGlassTokens(
            isDark = false,
            backdropTop = Color(0xFFD9F2E7),
            backdropMid = Color(0xFFEEF8F4),
            backdropBottom = Color(0xFFDFECF8),
            orbPrimary = accentPrimary.copy(alpha = 0.25f),
            orbSecondary = accentSecondary.copy(alpha = 0.20f),
            orbAccent = accentWarm.copy(alpha = 0.16f),
            cardFill = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.76f),
                    Color(0xFFF5FBF9).copy(alpha = 0.54f)
                )
            ),
            elevatedFill = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.84f),
                    Color(0xFFEDF9F4).copy(alpha = 0.62f)
                )
            ),
            selectedCardFill = Brush.verticalGradient(
                listOf(
                    Color(0xFFBCF0DC).copy(alpha = 0.84f),
                    Color(0xFFE4FAF1).copy(alpha = 0.66f)
                )
            ),
            dockFill = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.88f),
                    Color(0xFFEDF8F3).copy(alpha = 0.76f)
                )
            ),
            innerTileFill = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.66f),
                    Color.White.copy(alpha = 0.40f)
                )
            ),
            borderBrush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.96f),
                    Color.White.copy(alpha = 0.42f),
                    accentPrimary.copy(alpha = 0.26f)
                )
            ),
            selectedBorderBrush = Brush.linearGradient(
                colors = listOf(
                    colorScheme.primary.copy(alpha = 0.75f),
                    Color.White.copy(alpha = 0.85f)
                )
            ),
            topSheenColor = Color.White.copy(alpha = 0.90f),
            primaryButtonBrush = Brush.verticalGradient(
                listOf(
                    Color(0xFF176E57),
                    colorScheme.primary
                )
            ),
            primaryButtonContent = Color.White,
            secondaryChipFill = Color.White.copy(alpha = 0.58f),
            secondaryChipBorder = Color.White.copy(alpha = 0.85f),
            shadowTint = Color(0xFF0F4C3C).copy(alpha = 0.14f)
        )
    }
}

val LocalGlassTokens = staticCompositionLocalOf {
    buildGlassTokens(isDark = false, colorScheme = androidx.compose.material3.lightColorScheme(), useDynamicColor = false)
}

@Composable
fun AmbientGlassBackdrop(
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    tokens.backdropTop,
                    tokens.backdropMid,
                    tokens.backdropBottom
                )
            )
        )
        // Soft atmospheric light orbs refracting behind frosted glass surfaces
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tokens.orbPrimary, Color.Transparent),
                center = Offset(size.width * 0.18f, size.height * 0.12f),
                radius = size.maxDimension * 0.50f
            ),
            center = Offset(size.width * 0.18f, size.height * 0.12f),
            radius = size.maxDimension * 0.50f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tokens.orbSecondary, Color.Transparent),
                center = Offset(size.width * 0.86f, size.height * 0.24f),
                radius = size.maxDimension * 0.45f
            ),
            center = Offset(size.width * 0.86f, size.height * 0.24f),
            radius = size.maxDimension * 0.45f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tokens.orbAccent, Color.Transparent),
                center = Offset(size.width * 0.24f, size.height * 0.72f),
                radius = size.maxDimension * 0.44f
            ),
            center = Offset(size.width * 0.24f, size.height * 0.72f),
            radius = size.maxDimension * 0.44f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tokens.orbPrimary.copy(alpha = tokens.orbPrimary.alpha * 0.78f), Color.Transparent),
                center = Offset(size.width * 0.82f, size.height * 0.86f),
                radius = size.maxDimension * 0.46f
            ),
            center = Offset(size.width * 0.82f, size.height * 0.86f),
            radius = size.maxDimension * 0.46f
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    elevated: Boolean = false,
    selected: Boolean = false,
    fillOverride: Brush? = null,
    borderOverride: Brush? = null,
    elevation: Dp = if (elevated) 10.dp else 4.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalGlassTokens.current
    val fill = fillOverride ?: when {
        selected -> tokens.selectedCardFill
        elevated -> tokens.elevatedFill
        else -> tokens.cardFill
    }
    val border = borderOverride ?: if (selected) tokens.selectedBorderBrush else tokens.borderBrush
    val borderWidth = if (selected) 1.5.dp else 1.dp

    val clickModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else Modifier

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = tokens.shadowTint,
                spotColor = tokens.shadowTint
            )
            .clip(shape)
            .background(brush = fill, shape = shape)
            .border(width = borderWidth, brush = border, shape = shape)
            .then(clickModifier)
            .drawWithContent {
                drawContent()
                // Crisp iOS top specular highlight sheen
                drawLine(
                    color = tokens.topSheenColor,
                    start = Offset(size.width * 0.08f, 1f),
                    end = Offset(size.width * 0.92f, 1f),
                    strokeWidth = 1.5f
                )
            }
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onSurface
        ) {
            content()
        }
    }
}

@Composable
fun GlassGradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(50),
    content: @Composable () -> Unit
) {
    val tokens = LocalGlassTokens.current
    Box(
        modifier = modifier
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = tokens.shadowTint,
                spotColor = tokens.shadowTint
            )
            .clip(shape)
            .background(brush = tokens.primaryButtonBrush, shape = shape)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.45f),
                        Color.White.copy(alpha = 0.12f)
                    )
                ),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.ProvideTextStyle(
            MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                color = tokens.primaryButtonContent
            )
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides tokens.primaryButtonContent
            ) {
                content()
            }
        }
    }
}

@Composable
fun EvenLedgerLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension / 108f
        val r = 5f * s

        // Frosted ivory ledger card
        drawRoundRect(
            color = Color(0xFFF5FBF8),
            topLeft = Offset(26f * s, 26f * s),
            size = Size(56f * s, 56f * s),
            cornerRadius = CornerRadius(r, r)
        )
        // Center split spine
        drawRect(
            color = Color(0xFF124E41),
            topLeft = Offset(52.5f * s, 33f * s),
            size = Size(3f * s, 42f * s)
        )
        // Left lines
        drawRect(color = Color(0xFF124E41), topLeft = Offset(34f * s, 42f * s), size = Size(13f * s, 5f * s))
        drawRect(color = Color(0xFF124E41), topLeft = Offset(34f * s, 53f * s), size = Size(13f * s, 5f * s))
        drawRect(color = Color(0xFF1D8A68), topLeft = Offset(34f * s, 64f * s), size = Size(13f * s, 4f * s))
        // Right lines
        drawRect(color = Color(0xFF1D8A68), topLeft = Offset(61f * s, 42f * s), size = Size(13f * s, 5f * s))
        drawRect(color = Color(0xFF124E41), topLeft = Offset(61f * s, 53f * s), size = Size(13f * s, 5f * s))
        drawRect(color = Color(0xFFE07A5F), topLeft = Offset(61f * s, 64f * s), size = Size(13f * s, 4f * s))
    }
}

@Composable
fun AnimatedBrandIntro(
    onFinished: () -> Unit
) {
    val logoScale = remember { Animatable(0.84f) }
    val logoAlpha = remember { Animatable(0.85f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(18f) }
    val subtitleAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            logoAlpha.animateTo(1f, tween(220))
        }
        delay(120)
        launch {
            textAlpha.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
        }
        launch {
            textOffsetY.animateTo(0f, tween(300, easing = FastOutSlowInEasing))
        }
        delay(140)
        subtitleAlpha.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
        delay(420)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A2E26),
                        Color(0xFF0F3D33),
                        Color(0xFF092329)
                    )
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF2FE0A5).copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.44f),
                    radius = size.minDimension * 0.65f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.44f),
                radius = size.minDimension * 0.65f
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .graphicsLayer {
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                        alpha = logoAlpha.value
                    }
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.18f),
                                Color.White.copy(alpha = 0.06f)
                            )
                        )
                    )
                    .border(
                        width = 1.2.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.55f),
                                Color.White.copy(alpha = 0.12f)
                            )
                        ),
                        shape = RoundedCornerShape(28.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                EvenLedgerLogoMark(size = 86.dp)
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "EvenLedger",
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFFF5FBF8),
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textOffsetY.value * density
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .graphicsLayer { alpha = subtitleAlpha.value }
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(50)
                    )
                    .padding(horizontal = 16.dp, vertical = 7.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Offline  •  ₹ INR  •  Private",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFA7EED4)
                    )
                }
            }
        }
    }
}
