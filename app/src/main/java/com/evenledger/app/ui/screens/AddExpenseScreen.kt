package com.evenledger.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.evenledger.app.domain.format.MoneyFormatter
import com.evenledger.app.domain.model.CurrencyCatalog
import com.evenledger.app.domain.model.ExpenseCategory
import com.evenledger.app.domain.model.SplitMode
import com.evenledger.app.ui.components.CurrencyPickerSheet
import com.evenledger.app.ui.components.MemberAvatar
import com.evenledger.app.ui.components.categoryIcon
import com.evenledger.app.ui.theme.tabular
import com.evenledger.app.ui.viewmodel.AddExpenseUiState
import com.evenledger.app.ui.viewmodel.AddExpenseViewModel
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val expenseDateFmt = DateTimeFormatter.ofPattern("dd MMM yyyy")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseScreen(
    uiState: AddExpenseUiState,
    widthSizeClass: WindowWidthSizeClass,
    viewModel: AddExpenseViewModel,
    onNavigateBack: () -> Unit,
    onSaved: () -> Unit
) {
    val draft = uiState.draft
    val origSpec = CurrencyCatalog.of(draft.currencyCode)
    val selectedMode = runCatching { SplitMode.valueOf(draft.splitModeName) }.getOrDefault(SplitMode.EQUAL)
    val selectedCategory = runCatching { ExpenseCategory.valueOf(draft.categoryName) }.getOrDefault(ExpenseCategory.FOOD)

    var showCurrencyPicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importReceipt(uri)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Cancel")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (draft.expenseId == null) "Add Expense" else "Edit Expense",
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (uiState.groupName.isNotBlank()) {
                            Text(
                                text = uiState.groupName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    Button(
                        onClick = { viewModel.saveExpense(onSaved) },
                        enabled = !uiState.isSaving && !uiState.isLoading,
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Save")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val isTwoColumn = widthSizeClass != WindowWidthSizeClass.Compact
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            if (uiState.validationMessage != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .animateContentSize()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = uiState.validationMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { viewModel.clearValidationError() }) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Dismiss error",
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

            if (isTwoColumn) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ExpenseCoreDetailsSection(
                            uiState = uiState,
                            selectedMode = selectedMode,
                            selectedCategory = selectedCategory,
                            origSymbol = origSpec.symbol,
                            viewModel = viewModel,
                            onOpenCurrencyPicker = { showCurrencyPicker = true },
                            onOpenDatePicker = { showDatePicker = true },
                            onAttachReceipt = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ExpensePayersAndSplitsSection(
                            uiState = uiState,
                            selectedMode = selectedMode,
                            origSymbol = origSpec.symbol,
                            viewModel = viewModel
                        )
                    }
                }
            } else {
                ExpenseCoreDetailsSection(
                    uiState = uiState,
                    selectedMode = selectedMode,
                    selectedCategory = selectedCategory,
                    origSymbol = origSpec.symbol,
                    viewModel = viewModel,
                    onOpenCurrencyPicker = { showCurrencyPicker = true },
                    onOpenDatePicker = { showDatePicker = true },
                    onAttachReceipt = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
                ExpensePayersAndSplitsSection(
                    uiState = uiState,
                    selectedMode = selectedMode,
                    origSymbol = origSpec.symbol,
                    viewModel = viewModel
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showCurrencyPicker) {
        CurrencyPickerSheet(
            selectedCode = draft.currencyCode,
            onSelect = { viewModel.onCurrencySelect(it.code) },
            onDismiss = { showCurrencyPicker = false }
        )
    }

    if (showDatePicker) {
        val initialMs = LocalDate.ofEpochDay(draft.expenseDateEpochDay)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMs)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { ms ->
                        val epochDay = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                        viewModel.onDateChange(epochDay)
                    }
                    showDatePicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun ExpenseCoreDetailsSection(
    uiState: AddExpenseUiState,
    selectedMode: SplitMode,
    selectedCategory: ExpenseCategory,
    origSymbol: String,
    viewModel: AddExpenseViewModel,
    onOpenCurrencyPicker: () -> Unit,
    onOpenDatePicker: () -> Unit,
    onAttachReceipt: () -> Unit
) {
    val draft = uiState.draft
    val isForeignCurrency = !draft.currencyCode.equals(uiState.baseCurrencyCode, ignoreCase = true)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Expense Details", style = MaterialTheme.typography.titleMedium)

            OutlinedTextField(
                value = draft.title,
                onValueChange = viewModel::onTitleChange,
                label = { Text("Title") },
                placeholder = { Text("e.g., Dinner at Harbor Kitchen") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onOpenCurrencyPicker,
                    modifier = Modifier.height(56.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.CurrencyExchange, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(draft.currencyCode, fontWeight = FontWeight.Bold)
                }

                if (selectedMode != SplitMode.ITEMIZED) {
                    OutlinedTextField(
                        value = draft.amountInput,
                        onValueChange = viewModel::onAmountChange,
                        label = { Text("Total amount") },
                        prefix = { Text(origSymbol) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Calculated from items",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = MoneyFormatter.formatMinor(uiState.convertedBasePreviewMinor, uiState.baseCurrencyCode),
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (isForeignCurrency) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = draft.fxRateInput,
                        onValueChange = viewModel::onFxRateChange,
                        label = { Text("Rate: 1 ${draft.currencyCode} = ? ${uiState.baseCurrencyCode}") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (uiState.convertedBasePreviewMinor > 0L) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text("In ${uiState.baseCurrencyCode}", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = MoneyFormatter.formatMinor(
                                        uiState.convertedBasePreviewMinor,
                                        uiState.baseCurrencyCode
                                    ),
                                    style = MaterialTheme.typography.titleSmall.tabular(),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Category", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = cat == selectedCategory,
                            onClick = { viewModel.onCategorySelect(cat) },
                            label = { Text(cat.label) },
                            leadingIcon = {
                                Icon(
                                    imageVector = categoryIcon(cat),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenDatePicker,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(LocalDate.ofEpochDay(draft.expenseDateEpochDay).format(expenseDateFmt))
                }
                OutlinedButton(
                    onClick = onAttachReceipt,
                    modifier = Modifier.weight(1f),
                    enabled = !uiState.isImportingReceipt,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        when {
                            uiState.isImportingReceipt -> "Importing..."
                            draft.receiptPath != null -> "Replace Receipt"
                            else -> "Attach Receipt"
                        }
                    )
                }
            }

            if (!draft.receiptPath.isNullOrBlank()) {
                val file = remember(draft.receiptPath) { File(draft.receiptPath) }
                if (file.exists()) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = file,
                            contentDescription = "Attached receipt image",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .clickable { viewModel.removeReceipt() },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Remove receipt",
                                modifier = Modifier.padding(6.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = draft.notes,
                onValueChange = viewModel::onNotesChange,
                label = { Text("Notes (optional)") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpensePayersAndSplitsSection(
    uiState: AddExpenseUiState,
    selectedMode: SplitMode,
    origSymbol: String,
    viewModel: AddExpenseViewModel
) {
    val draft = uiState.draft

    // Payer Section
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Paid By", style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Multi-payer", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.width(6.dp))
                    Switch(
                        checked = draft.multiPayerEnabled,
                        onCheckedChange = viewModel::onMultiPayerToggle
                    )
                }
            }

            if (!draft.multiPayerEnabled) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.members.forEach { member ->
                        FilterChip(
                            selected = draft.primaryPayerId == member.id,
                            onClick = { viewModel.onPrimaryPayerSelect(member.id) },
                            label = { Text(if (member.isSelf) "${member.name} (You)" else member.name) },
                            leadingIcon = {
                                MemberAvatar(member.name, member.colorIndex, size = 22.dp)
                            }
                        )
                    }
                }
            } else {
                uiState.members.forEach { member ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MemberAvatar(member.name, member.colorIndex, size = 30.dp)
                        Text(
                            text = member.name,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = draft.payerAmounts[member.id].orEmpty(),
                            onValueChange = { viewModel.onPayerAmountChange(member.id, it) },
                            prefix = { Text(origSymbol) },
                            placeholder = { Text("0") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.width(130.dp)
                        )
                    }
                }
            }
        }
    }

    // Split Mode Section
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("How to Split", style = MaterialTheme.typography.titleMedium)

            val modes = SplitMode.entries
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                modes.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = mode == selectedMode,
                        onClick = { viewModel.onSplitModeSelect(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                        icon = {},
                        label = {
                            Text(
                                text = when (mode) {
                                    SplitMode.EQUAL -> "Equal"
                                    SplitMode.EXACT -> "Exact"
                                    SplitMode.PERCENT -> "%"
                                    SplitMode.SHARES -> "Share"
                                    SplitMode.ITEMIZED -> "Items"
                                },
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    )
                }
            }

            when (selectedMode) {
                SplitMode.EQUAL -> {
                    uiState.members.forEach { member ->
                        val checked = member.id in draft.equalSelectedIds
                        val preview = uiState.computedPreviewSharesBaseMinor[member.id] ?: 0L
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.onToggleEqualParticipant(member.id) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { viewModel.onToggleEqualParticipant(member.id) }
                            )
                            MemberAvatar(member.name, member.colorIndex, size = 28.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = member.name,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            if (checked && preview > 0L) {
                                Text(
                                    text = MoneyFormatter.formatMinor(preview, uiState.baseCurrencyCode),
                                    style = MaterialTheme.typography.bodyMedium.tabular(),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                SplitMode.EXACT -> {
                    uiState.members.forEach { member ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MemberAvatar(member.name, member.colorIndex, size = 28.dp)
                            Text(member.name, modifier = Modifier.weight(1f))
                            OutlinedTextField(
                                value = draft.exactInputs[member.id].orEmpty(),
                                onValueChange = { viewModel.onExactInputChange(member.id, it) },
                                prefix = { Text(origSymbol) },
                                placeholder = { Text("0") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.width(130.dp)
                            )
                        }
                    }
                }

                SplitMode.PERCENT -> {
                    uiState.members.forEach { member ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MemberAvatar(member.name, member.colorIndex, size = 28.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(member.name)
                                val preview = uiState.computedPreviewSharesBaseMinor[member.id] ?: 0L
                                if (preview > 0L) {
                                    Text(
                                        text = MoneyFormatter.formatMinor(preview, uiState.baseCurrencyCode),
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = draft.percentInputs[member.id].orEmpty(),
                                onValueChange = { viewModel.onPercentInputChange(member.id, it) },
                                suffix = { Text("%") },
                                placeholder = { Text("0") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.width(120.dp)
                            )
                        }
                    }
                }

                SplitMode.SHARES -> {
                    uiState.members.forEach { member ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MemberAvatar(member.name, member.colorIndex, size = 28.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(member.name)
                                val preview = uiState.computedPreviewSharesBaseMinor[member.id] ?: 0L
                                if (preview > 0L) {
                                    Text(
                                        text = MoneyFormatter.formatMinor(preview, uiState.baseCurrencyCode),
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = draft.shareInputs[member.id].orEmpty(),
                                onValueChange = { viewModel.onShareInputChange(member.id, it) },
                                suffix = { Text("x") },
                                placeholder = { Text("1") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.width(105.dp)
                            )
                        }
                    }
                }

                SplitMode.ITEMIZED -> {
                    draft.itemizedRows.forEachIndexed { idx, row ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = row.label,
                                        onValueChange = { viewModel.updateItemizedRowLabel(row.localKey, it) },
                                        label = { Text("Item ${idx + 1}") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = row.amountInput,
                                        onValueChange = { viewModel.updateItemizedRowAmount(row.localKey, it) },
                                        prefix = { Text(origSymbol) },
                                        placeholder = { Text("0") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.width(110.dp)
                                    )
                                    if (draft.itemizedRows.size > 1) {
                                        IconButton(onClick = { viewModel.removeItemizedRow(row.localKey) }) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "Remove item",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    uiState.members.forEach { member ->
                                        val included = member.id in row.participantIds
                                        FilterChip(
                                            selected = included,
                                            onClick = { viewModel.toggleItemizedParticipant(row.localKey, member.id) },
                                            label = { Text(member.name) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = viewModel::addItemizedRow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Add Line Item")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = draft.taxInput,
                            onValueChange = viewModel::onTaxInputChange,
                            label = { Text("Tax (shared prop.)") },
                            prefix = { Text(origSymbol) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = draft.tipInput,
                            onValueChange = viewModel::onTipInputChange,
                            label = { Text("Tip (shared prop.)") },
                            prefix = { Text(origSymbol) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (uiState.computedPreviewSharesBaseMinor.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Per-person itemized total", style = MaterialTheme.typography.labelMedium)
                        uiState.members.forEach { m ->
                            val share = uiState.computedPreviewSharesBaseMinor[m.id] ?: 0L
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(m.name, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    MoneyFormatter.formatMinor(share, uiState.baseCurrencyCode),
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
