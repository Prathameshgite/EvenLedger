package com.evenledger.app.ui.theme

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin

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
    val shadowTint: Color,
    val modalFill: Brush,
    val modalSurfaceColor: Color,
    val modalScrimColor: Color,
    val capsuleFill: Brush,
    val capsuleActiveFill: Brush,
    val capsuleBorderBrush: Brush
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
            shadowTint = Color.Black.copy(alpha = 0.55f),
            modalFill = Brush.verticalGradient(
                listOf(
                    Color(0xFF142A24).copy(alpha = 0.97f),
                    Color(0xFF0E1F1B).copy(alpha = 0.96f)
                )
            ),
            modalSurfaceColor = Color(0xFF11241F),
            modalScrimColor = Color.Black.copy(alpha = 0.58f),
            capsuleFill = Brush.verticalGradient(
                listOf(
                    Color(0xFF1F4A3D).copy(alpha = 0.88f),
                    Color(0xFF133329).copy(alpha = 0.78f)
                )
            ),
            capsuleActiveFill = Brush.verticalGradient(
                listOf(
                    Color(0xFF286352).copy(alpha = 0.94f),
                    Color(0xFF174034).copy(alpha = 0.86f)
                )
            ),
            capsuleBorderBrush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.52f),
                    accentPrimary.copy(alpha = 0.40f),
                    Color.White.copy(alpha = 0.16f)
                )
            )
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
            shadowTint = Color(0xFF0F4C3C).copy(alpha = 0.14f),
            modalFill = Brush.verticalGradient(
                listOf(
                    Color(0xFFFDFEFE).copy(alpha = 0.97f),
                    Color(0xFFF1F9F6).copy(alpha = 0.96f)
                )
            ),
            modalSurfaceColor = Color(0xFFF6FCFA),
            modalScrimColor = Color(0xFF0B241E).copy(alpha = 0.36f),
            capsuleFill = Brush.verticalGradient(
                listOf(
                    Color(0xFFC5F2DF).copy(alpha = 0.90f),
                    Color(0xFFE5FBF2).copy(alpha = 0.78f)
                )
            ),
            capsuleActiveFill = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.96f),
                    Color(0xFFD0F6E6).copy(alpha = 0.86f)
                )
            ),
            capsuleBorderBrush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.98f),
                    colorScheme.primary.copy(alpha = 0.38f),
                    Color.White.copy(alpha = 0.65f)
                )
            )
        )
    }
}

val LocalGlassTokens = staticCompositionLocalOf {
    buildGlassTokens(isDark = false, colorScheme = androidx.compose.material3.lightColorScheme(), useDynamicColor = false)
}

@Composable
fun AmbientGlassBackdrop(
    modifier: Modifier = Modifier,
    parallaxFraction: Float = 0f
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
        val p = parallaxFraction.coerceIn(-0.4f, 1.4f)
        // Soft atmospheric light orbs refracting with subtle horizontal parallax behind glass
        val c1 = Offset(size.width * (0.16f + 0.16f * p), size.height * (0.12f + 0.03f * p))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tokens.orbPrimary, Color.Transparent),
                center = c1,
                radius = size.maxDimension * 0.50f
            ),
            center = c1,
            radius = size.maxDimension * 0.50f
        )
        val c2 = Offset(size.width * (0.86f - 0.18f * p), size.height * (0.24f - 0.04f * p))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tokens.orbSecondary, Color.Transparent),
                center = c2,
                radius = size.maxDimension * 0.45f
            ),
            center = c2,
            radius = size.maxDimension * 0.45f
        )
        val c3 = Offset(size.width * (0.22f + 0.14f * p), size.height * (0.72f - 0.03f * p))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tokens.orbAccent, Color.Transparent),
                center = c3,
                radius = size.maxDimension * 0.44f
            ),
            center = c3,
            radius = size.maxDimension * 0.44f
        )
        val c4 = Offset(size.width * (0.82f - 0.12f * p), size.height * (0.86f + 0.02f * p))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tokens.orbPrimary.copy(alpha = tokens.orbPrimary.alpha * 0.78f), Color.Transparent),
                center = c4,
                radius = size.maxDimension * 0.46f
            ),
            center = c4,
            radius = size.maxDimension * 0.46f
        )
    }
}

fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.97f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pressScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun ModalBlurBackdropContainer(
    isBlurred: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalGlassTokens.current
    val blurRadius by animateDpAsState(
        targetValue = if (isBlurred) 20.dp else 0.dp,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "modalBlurRadius"
    )
    val scrimAlpha by animateFloatAsState(
        targetValue = if (isBlurred) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "modalScrimAlpha"
    )
    val contentScale by animateFloatAsState(
        targetValue = if (isBlurred) 0.985f else 1f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "modalBackScale"
    )

    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurRadius > 0.dp) {
        Modifier.blur(radius = blurRadius, edgeTreatment = BlurredEdgeTreatment.Rectangle)
    } else {
        Modifier
    }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = contentScale
                    scaleY = contentScale
                }
                .then(blurModifier)
        ) {
            content()
        }
        if (scrimAlpha > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tokens.modalScrimColor.copy(alpha = tokens.modalScrimColor.alpha * scrimAlpha))
            )
        }
    }
}

@Composable
fun GlassModalCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalGlassTokens.current
    Box(
        modifier = modifier
            .shadow(
                elevation = 20.dp,
                shape = shape,
                ambientColor = tokens.shadowTint,
                spotColor = tokens.shadowTint
            )
            .clip(shape)
            .background(brush = tokens.modalFill, shape = shape)
            .border(width = 1.2.dp, brush = tokens.borderBrush, shape = shape)
            .drawWithContent {
                drawContent()
                drawLine(
                    color = tokens.topSheenColor,
                    start = Offset(size.width * 0.08f, 1.2f),
                    end = Offset(size.width * 0.92f, 1.2f),
                    strokeWidth = 1.6f
                )
            }
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            content()
        }
    }
}

@Immutable
data class LiquidSegmentItem(
    val label: String,
    val icon: ImageVector? = null,
    val contentDescription: String = label
)

@Composable
fun LiquidGlassSegmentedBar(
    items: List<LiquidSegmentItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    positionFraction: Float? = null,
    isDock: Boolean = false,
    height: Dp = if (isDock) 64.dp else 44.dp,
    onDragStart: (() -> Unit)? = null,
    onDragDeltaPx: ((deltaPx: Float, containerWidthPx: Float) -> Unit)? = null,
    onDragEnd: ((velocityPxPerSec: Float) -> Unit)? = null
) {
    if (items.isEmpty()) return
    val tokens = LocalGlassTokens.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = 380f
        ),
        label = "liquidPillIndex"
    )
    val rawPosition = (positionFraction ?: animatedIndex).coerceIn(0f, (items.size - 1).toFloat())
    var isDragging by remember { mutableStateOf(false) }

    // Haptic tick when sliding capsule crosses a midpoint between items
    var lastRoundedIndex by remember { mutableIntStateOf(floor(rawPosition + 0.5f).toInt()) }
    LaunchedEffect(rawPosition, isDragging, positionFraction) {
        val rounded = floor(rawPosition + 0.5f).toInt().coerceIn(0, items.lastIndex)
        if (rounded != lastRoundedIndex) {
            if (isDragging || positionFraction != null) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            lastRoundedIndex = rounded
        }
    }

    val motionWave = sin((rawPosition - floor(rawPosition)) * Math.PI).toFloat().coerceIn(0f, 1f)
    val liftAmount by animateFloatAsState(
        targetValue = if (isDragging) 1f else motionWave * 0.7f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
        label = "liquidPillLift"
    )

    val outerShape = RoundedCornerShape(if (isDock) 32.dp else 22.dp)
    val pillShape = RoundedCornerShape(if (isDock) 26.dp else 18.dp)
    val innerPad = if (isDock) 5.dp else 4.dp

    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragDelta by rememberUpdatedState(onDragDeltaPx)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)

    BoxWithConstraints(
        modifier = modifier
            .height(height)
            .shadow(
                elevation = if (isDock) 16.dp else 6.dp,
                shape = outerShape,
                ambientColor = tokens.shadowTint,
                spotColor = tokens.shadowTint
            )
            .clip(outerShape)
            .background(brush = if (isDock) tokens.dockFill else tokens.cardFill, shape = outerShape)
            .border(width = 1.dp, brush = tokens.borderBrush, shape = outerShape)
            .drawWithContent {
                drawContent()
                drawLine(
                    color = tokens.topSheenColor,
                    start = Offset(size.width * 0.08f, 1f),
                    end = Offset(size.width * 0.92f, 1f),
                    strokeWidth = 1.4f
                )
            }
            .padding(innerPad)
    ) {
        val innerWidthPx = with(density) { (maxWidth - innerPad * 2).toPx() }.coerceAtLeast(1f)
        val segmentWidth = maxWidth / items.size
        val segmentWidthPx = with(density) { segmentWidth.toPx() }.coerceAtLeast(1f)

        val dragModifier = if (onDragDeltaPx != null) {
            var accumulatedVelocity = 0f
            var lastDragTimeNs = 0L
            Modifier.pointerInput(items.size, innerWidthPx) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        isDragging = true
                        accumulatedVelocity = 0f
                        lastDragTimeNs = System.nanoTime()
                        currentOnDragStart?.invoke()
                    },
                    onDragEnd = {
                        isDragging = false
                        currentOnDragEnd?.invoke(accumulatedVelocity)
                    },
                    onDragCancel = {
                        isDragging = false
                        currentOnDragEnd?.invoke(0f)
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val now = System.nanoTime()
                        val dtSec = ((now - lastDragTimeNs) / 1_000_000_000f).coerceAtLeast(0.004f)
                        accumulatedVelocity = dragAmount / dtSec
                        lastDragTimeNs = now
                        currentOnDragDelta?.invoke(dragAmount, innerWidthPx)
                    }
                )
            }
        } else {
            Modifier
        }

        Box(modifier = Modifier.fillMaxSize().then(dragModifier)) {
            // Single physical sliding liquid-glass capsule underneath labels
            Box(
                modifier = Modifier
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        translationX = rawPosition * segmentWidthPx
                        scaleX = 1f + (if (isDock) 0.07f else 0.04f) * liftAmount
                        scaleY = 1f + (if (isDock) 0.05f else 0.03f) * liftAmount
                    }
                    .shadow(
                        elevation = (if (isDock) 6.dp else 3.dp) + (3.dp * liftAmount),
                        shape = pillShape,
                        ambientColor = tokens.shadowTint,
                        spotColor = tokens.shadowTint
                    )
                    .clip(pillShape)
                    .background(
                        brush = if (liftAmount > 0.25f) tokens.capsuleActiveFill else tokens.capsuleFill,
                        shape = pillShape
                    )
                    .border(
                        width = (1f + 0.4f * liftAmount).dp,
                        brush = tokens.capsuleBorderBrush,
                        shape = pillShape
                    )
                    .drawWithContent {
                        drawContent()
                        drawLine(
                            color = Color.White.copy(alpha = (if (tokens.isDark) 0.30f else 0.92f)),
                            start = Offset(size.width * 0.14f, 1.5f),
                            end = Offset(size.width * 0.86f, 1.5f),
                            strokeWidth = 1.6f
                        )
                    }
            )

            Row(modifier = Modifier.fillMaxSize()) {
                items.forEachIndexed { index, item ->
                    val distance = abs(rawPosition - index).coerceIn(0f, 1f)
                    val activeFraction = 1f - distance
                    val fg = if (activeFraction > 0.45f) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val itemInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(pillShape)
                            .pressScale(itemInteraction, pressedScale = 0.95f)
                            .semantics {
                                role = Role.Tab
                                selected = index == selectedIndex
                            }
                            .clickable(
                                interactionSource = itemInteraction,
                                indication = null,
                                onClick = { onSelect(index) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isDock && item.icon != null) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.contentDescription,
                                    tint = fg,
                                    modifier = Modifier.size(21.dp)
                                )
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (activeFraction > 0.45f) FontWeight.Bold else FontWeight.Medium,
                                    color = fg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                if (item.icon != null) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = fg,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (activeFraction > 0.45f) FontWeight.SemiBold else FontWeight.Medium,
                                    color = fg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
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

    val interactionSource = remember { MutableInteractionSource() }
    val clickModifier = if (onClick != null) {
        Modifier
            .pressScale(interactionSource, pressedScale = 0.975f)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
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
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .pressScale(interactionSource, pressedScale = 0.96f)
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
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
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
    val shimmerProgress = remember { Animatable(-0.6f) }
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
            shimmerProgress.animateTo(1.6f, tween(650, easing = FastOutSlowInEasing))
        }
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
                    )
                    .drawWithContent {
                        drawContent()
                        val sx = shimmerProgress.value * size.width
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.40f),
                                    Color.Transparent
                                ),
                                start = Offset(sx - size.width * 0.25f, 0f),
                                end = Offset(sx + size.width * 0.25f, size.height)
                            )
                        )
                    },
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
