package com.evenledger.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.LocalGroceryStore
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.evenledger.app.domain.format.MoneyFormatter
import com.evenledger.app.domain.model.CurrencyCatalog
import com.evenledger.app.domain.model.CurrencySpec
import com.evenledger.app.domain.model.ExpenseCategory
import com.evenledger.app.domain.model.GroupIcon
import com.evenledger.app.ui.theme.CategoryChartColors
import com.evenledger.app.ui.theme.GlassCard
import com.evenledger.app.ui.theme.LocalGlassTokens
import com.evenledger.app.ui.theme.LocalLedgerColors
import com.evenledger.app.ui.theme.MemberSwatches
import com.evenledger.app.ui.theme.tabular

@Composable
fun GroupIconBadge(
    icon: GroupIcon,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val vector = when (icon) {
        GroupIcon.TRIP -> Icons.Outlined.FlightTakeoff
        GroupIcon.HOME -> Icons.Outlined.Home
        GroupIcon.COUPLE -> Icons.Outlined.FavoriteBorder
        GroupIcon.DINING -> Icons.Outlined.Restaurant
        GroupIcon.EVENT -> Icons.Outlined.Celebration
        GroupIcon.ROADTRIP -> Icons.Outlined.DirectionsCar
    }
    val tokens = LocalGlassTokens.current
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    )
                )
            )
            .border(1.dp, tokens.borderBrush, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = vector,
            contentDescription = icon.label,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(size * 0.54f)
        )
    }
}

fun categoryIcon(category: ExpenseCategory): ImageVector = when (category) {
    ExpenseCategory.FOOD -> Icons.Outlined.Restaurant
    ExpenseCategory.GROCERIES -> Icons.Outlined.LocalGroceryStore
    ExpenseCategory.TRANSPORT -> Icons.Outlined.DirectionsCar
    ExpenseCategory.STAY -> Icons.Outlined.Hotel
    ExpenseCategory.UTILITIES -> Icons.Outlined.WaterDrop
    ExpenseCategory.ENTERTAINMENT -> Icons.Outlined.BeachAccess
    ExpenseCategory.SHOPPING -> Icons.Outlined.ShoppingBag
    ExpenseCategory.OTHER -> Icons.AutoMirrored.Outlined.ReceiptLong
}

@Composable
fun MemberAvatar(
    name: String,
    colorIndex: Int,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val bgColor = MemberSwatches[colorIndex.mod(MemberSwatches.size)]
    val initials = remember(name) {
        name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "?" }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor)
            .semantics { contentDescription = "Member $name" },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
fun NetBalanceBadge(
    netMinor: Long,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    val ledgerColors = LocalLedgerColors.current
    val (label, amountText, fg, bg) = when {
        netMinor > 0L -> Quad(
            "You get back",
            MoneyFormatter.formatMinor(netMinor, currencyCode, showPlusSign = true),
            ledgerColors.owedToYou,
            ledgerColors.owedToYouContainer
        )
        netMinor < 0L -> Quad(
            "You owe",
            MoneyFormatter.formatMinor(netMinor, currencyCode, showPlusSign = true),
            ledgerColors.youOwe,
            ledgerColors.youOweContainer
        )
        else -> Quad(
            "Settled",
            MoneyFormatter.formatMinor(0L, currencyCode),
            ledgerColors.settled,
            ledgerColors.settledContainer
        )
    }

    val tokens = LocalGlassTokens.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        bg.copy(alpha = 0.88f),
                        bg.copy(alpha = 0.66f)
                    )
                )
            )
            .border(1.dp, tokens.borderBrush, RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg
            )
            AnimatedContent(
                targetState = amountText,
                transitionSpec = {
                    (fadeIn(tween(180)) + slideInVertically { it / 3 }) togetherWith
                        (fadeOut(tween(140)) + slideOutVertically { -it / 3 })
                },
                label = "netBalanceAmount"
            ) { value ->
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall.tabular(),
                    fontWeight = FontWeight.Bold,
                    color = fg
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun GlassSearchBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        elevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Outlined.Clear,
                    contentDescription = "Clear search",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { onQueryChange("") }
                )
            }
        }
    }
}

@Composable
fun GlassFilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val tokens = LocalGlassTokens.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (tokens.isDark) 0.80f else 0.90f)
        } else {
            tokens.secondaryChipFill
        },
        label = "glassChipBg"
    )
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    } else {
        tokens.secondaryChipBorder
    }
    val fg = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = fg,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    primaryAction: (@Composable () -> Unit)? = null,
    secondaryAction: (@Composable () -> Unit)? = null
) {
    val tokens = LocalGlassTokens.current
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(28.dp),
        elevated = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.60f)
                            )
                        )
                    )
                    .border(1.2.dp, tokens.borderBrush, RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(34.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (primaryAction != null || secondaryAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    primaryAction?.invoke()
                    secondaryAction?.invoke()
                }
            }
        }
    }
}

@Composable
fun CategoryBreakdownChart(
    categoryTotals: Map<ExpenseCategory, Long>,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    val entries = remember(categoryTotals) {
        categoryTotals.entries
            .filter { it.value > 0L }
            .sortedByDescending { it.value }
    }
    val total = remember(entries) { entries.sumOf { it.value } }
    if (entries.isEmpty() || total <= 0L) return

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevated = true
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Spending by Category",
                style = MaterialTheme.typography.titleMedium
            )
            val chartDesc = entries.joinToString(", ") {
                "${it.key.label} ${MoneyFormatter.formatMinor(it.value, currencyCode)}"
            }
            val donutContent: @Composable () -> Unit = {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .semantics { contentDescription = "Category chart: $chartDesc" },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(116.dp)) {
                        val strokeWidth = 18.dp.toPx()
                        val diameter = size.minDimension - strokeWidth
                        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                        var startAngle = -90f
                        entries.forEachIndexed { idx, entry ->
                            val sweep = (entry.value.toFloat() / total.toFloat()) * 360f
                            val gap = if (entries.size > 1) 2.5f else 0f
                            drawArc(
                                color = CategoryChartColors[idx.mod(CategoryChartColors.size)],
                                startAngle = startAngle,
                                sweepAngle = (sweep - gap).coerceAtLeast(1f),
                                useCenter = false,
                                topLeft = topLeft,
                                size = Size(diameter, diameter),
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                            )
                            startAngle += sweep
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Total",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = MoneyFormatter.formatMinor(total, currencyCode),
                            style = MaterialTheme.typography.labelLarge.tabular(),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            val legendContent: @Composable (Modifier) -> Unit = { legendModifier ->
                Column(
                    modifier = legendModifier,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    entries.forEachIndexed { idx, (category, amount) ->
                        val color = CategoryChartColors[idx.mod(CategoryChartColors.size)]
                        val pct = ((amount * 100.0) / total).toInt()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                                Text(
                                    text = category.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "$pct%  ${MoneyFormatter.formatMinor(amount, currencyCode)}",
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                if (maxWidth < 360.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        donutContent()
                        legendContent(Modifier.fillMaxWidth())
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        donutContent()
                        legendContent(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyPickerSheet(
    selectedCode: String,
    onSelect: (CurrencySpec) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) CurrencyCatalog.commonCurrencies
        else CurrencyCatalog.commonCurrencies.filter {
            it.code.lowercase().contains(q) ||
                it.name.lowercase().contains(q) ||
                it.symbol.lowercase().contains(q)
        }
    }

    val tokens = LocalGlassTokens.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.modalSurfaceColor,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Select Currency",
                style = MaterialTheme.typography.titleLarge
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search USD, INR, EUR, JPY...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
            ) {
                items(filtered, key = { it.code }) { spec ->
                    val isSelected = spec.code.equals(selectedCode, ignoreCase = true)
                    ListItem(
                        headlineContent = {
                            Text("${spec.code} — ${spec.name}")
                        },
                        supportingContent = {
                            Text("Symbol: ${spec.symbol} • ${spec.minorDigits} decimals")
                        },
                        trailingContent = {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        modifier = Modifier.clickable {
                            onSelect(spec)
                            onDismiss()
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@Composable
fun BudgetProgressBar(
    spentMinor: Long,
    budgetMinor: Long,
    currencyCode: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (budgetMinor <= 0L) return
    val tokens = LocalGlassTokens.current
    val ledgerColors = LocalLedgerColors.current
    val ratio = (spentMinor.toFloat() / budgetMinor.toFloat()).coerceAtLeast(0f)
    val animatedFill by animateFloatAsState(
        targetValue = ratio.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "budgetBarFill"
    )
    val pct = (ratio * 100f).toInt()
    val barColor = when {
        ratio >= 1f -> ledgerColors.youOwe
        ratio >= 0.85f -> if (tokens.isDark) Color(0xFFF2B866) else Color(0xFFD98B1E)
        else -> ledgerColors.owedToYou
    }
    val statusText = if (spentMinor > budgetMinor) {
        "${MoneyFormatter.formatMinor(spentMinor - budgetMinor, currencyCode)} over budget"
    } else {
        "$pct% of ${MoneyFormatter.formatMinor(budgetMinor, currencyCode)}"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (compact) "Budget" else "Group Budget",
                style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = statusText,
                style = (if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium).tabular(),
                fontWeight = FontWeight.SemiBold,
                color = if (ratio >= 0.85f) barColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 6.dp else 8.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    if (tokens.isDark) Color.White.copy(alpha = 0.12f)
                    else Color.Black.copy(alpha = 0.08f)
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFill)
                    .height(if (compact) 6.dp else 8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(barColor)
            )
        }
    }
}
