package com.evenledger.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.evenledger.app.data.repository.MemberDraft
import com.evenledger.app.domain.format.MoneyFormatter
import com.evenledger.app.domain.model.CurrencyCatalog
import com.evenledger.app.domain.model.Group
import com.evenledger.app.domain.model.GroupIcon
import com.evenledger.app.domain.model.Member
import com.evenledger.app.ui.components.CurrencyPickerSheet
import com.evenledger.app.ui.components.GroupIconBadge
import com.evenledger.app.ui.components.MemberAvatar
import com.evenledger.app.ui.theme.GlassModalCard
import com.evenledger.app.ui.theme.MemberSwatches

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupEditorDialog(
    initialGroup: Group? = null,
    initialMembers: List<Member> = emptyList(),
    defaultCurrencyCode: String = "INR",
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        icon: GroupIcon,
        baseCurrencyCode: String,
        members: List<MemberDraft>,
        budgetBaseMinor: Long?,
        isPinned: Boolean
    ) -> Unit
) {
    var groupName by remember(initialGroup) { mutableStateOf(initialGroup?.name.orEmpty()) }
    var selectedIcon by remember(initialGroup) { mutableStateOf(initialGroup?.icon ?: GroupIcon.TRIP) }
    var currencyCode by remember(initialGroup) {
        mutableStateOf(initialGroup?.baseCurrencyCode ?: defaultCurrencyCode)
    }
    var budgetInput by remember(initialGroup) {
        mutableStateOf(
            initialGroup?.budgetBaseMinor?.let {
                MoneyFormatter.minorToEditableDecimal(it, CurrencyCatalog.of(initialGroup.baseCurrencyCode).minorDigits)
            }.orEmpty()
        )
    }
    var isPinned by remember(initialGroup) { mutableStateOf(initialGroup?.isPinned ?: false) }
    var showCurrencyPicker by remember { mutableStateOf(false) }
    var showUpiEditor by remember {
        mutableStateOf(initialMembers.any { !it.upiId.isNullOrBlank() })
    }

    val memberDrafts = remember(initialGroup, initialMembers) {
        mutableStateListOf<MemberDraft>().apply {
            if (initialMembers.isNotEmpty()) {
                addAll(
                    initialMembers.filter { !it.isArchived }.map {
                        MemberDraft(it.id, it.name, it.colorIndex, it.isSelf, it.upiId.orEmpty())
                    }
                )
            } else {
                add(MemberDraft(null, "You", 0, true))
                add(MemberDraft(null, "Alex", 1, false))
            }
        }
    }

    var newMemberName by remember { mutableStateOf("") }
    var nextColorIdx by remember(memberDrafts.size) { mutableIntStateOf(memberDrafts.size) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassModalCard(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = if (initialGroup == null) "New Shared Group" else "Edit Group",
                    style = MaterialTheme.typography.headlineSmall
                )

                OutlinedTextField(
                    value = groupName,
                    onValueChange = {
                        groupName = it
                        errorMessage = null
                    },
                    label = { Text("Group name") },
                    placeholder = { Text("e.g., Goa Beach Weekend, Flat 4B") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Group style", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GroupIcon.entries.forEach { icon ->
                            val selected = icon == selectedIcon
                            FilterChip(
                                selected = selected,
                                onClick = { selectedIcon = icon },
                                label = { Text(icon.label) },
                                leadingIcon = {
                                    GroupIconBadge(icon = icon, size = 24.dp)
                                }
                            )
                        }
                    }
                }

                val spec = CurrencyCatalog.of(currencyCode)
                OutlinedButton(
                    onClick = { showCurrencyPicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CurrencyExchange,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Base Currency: ${spec.code} (${spec.symbol}) — ${spec.name}")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = budgetInput,
                        onValueChange = {
                            budgetInput = it
                            errorMessage = null
                        },
                        label = { Text("Budget (optional)") },
                        prefix = { Text(spec.symbol) },
                        placeholder = { Text("e.g., 30000") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        modifier = Modifier
                            .clickable { isPinned = !isPinned }
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PushPin,
                            contentDescription = "Pin group",
                            modifier = Modifier.size(18.dp),
                            tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Switch(checked = isPinned, onCheckedChange = { isPinned = it })
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Members (${memberDrafts.size})",
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        memberDrafts.forEachIndexed { idx, draft ->
                            val bg by animateColorAsState(
                                if (draft.isSelf) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                                label = "memberChipBg"
                            )
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = bg
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clickable {
                                            // Mark tapped member as "You" (self)
                                            for (i in memberDrafts.indices) {
                                                memberDrafts[i] = memberDrafts[i].copy(isSelf = i == idx)
                                            }
                                        }
                                        .padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MemberAvatar(
                                        name = draft.name,
                                        colorIndex = draft.colorIndex,
                                        size = 24.dp
                                    )
                                    Text(
                                        text = if (draft.isSelf) "${draft.name} (You)" else draft.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (draft.isSelf) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                    if (memberDrafts.size > 1) {
                                        IconButton(
                                            onClick = {
                                                val removedWasSelf = memberDrafts[idx].isSelf
                                                memberDrafts.removeAt(idx)
                                                if (removedWasSelf && memberDrafts.isNotEmpty()) {
                                                    memberDrafts[0] = memberDrafts[0].copy(isSelf = true)
                                                }
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Remove ${draft.name}",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "Tip: Tap a member chip to mark who represents you on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newMemberName,
                            onValueChange = {
                                newMemberName = it
                                errorMessage = null
                            },
                            label = { Text("Add participant") },
                            placeholder = { Text("Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val trimmed = newMemberName.trim()
                                if (trimmed.isEmpty()) {
                                    errorMessage = "Enter a participant name."
                                } else if (memberDrafts.any { it.name.equals(trimmed, ignoreCase = true) }) {
                                    errorMessage = "Participant '$trimmed' is already in the group."
                                } else {
                                    memberDrafts.add(
                                        MemberDraft(
                                            id = null,
                                            name = trimmed,
                                            colorIndex = nextColorIdx % MemberSwatches.size,
                                            isSelf = memberDrafts.none { it.isSelf }
                                        )
                                    )
                                    nextColorIdx++
                                    newMemberName = ""
                                }
                            },
                            modifier = Modifier.height(54.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add participant")
                        }
                    }

                    // Expandable optional UPI IDs section
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showUpiEditor = !showUpiEditor }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Friend UPI IDs (optional for 1-tap copy)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = if (showUpiEditor) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    AnimatedVisibility(visible = showUpiEditor) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            memberDrafts.forEachIndexed { idx, draft ->
                                OutlinedTextField(
                                    value = draft.upiId,
                                    onValueChange = { updated ->
                                        memberDrafts[idx] = draft.copy(upiId = updated)
                                    },
                                    label = { Text("${draft.name} UPI ID") },
                                    placeholder = { Text("e.g., name@upi") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.size(8.dp))
                    Button(
                        onClick = {
                            val trimmedName = groupName.trim()
                            if (trimmedName.isEmpty()) {
                                errorMessage = "Please name your group."
                                return@Button
                            }
                            if (memberDrafts.size < 2) {
                                errorMessage = "Add at least 2 participants to split expenses."
                                return@Button
                            }
                            val parsedBudget = if (budgetInput.trim().isEmpty()) {
                                null
                            } else {
                                val minor = MoneyFormatter.parseDecimalToMinor(budgetInput, spec.minorDigits)
                                if (minor == null || minor <= 0L) {
                                    errorMessage = "Enter a valid positive budget or leave blank."
                                    return@Button
                                }
                                minor
                            }
                            val normalizedMembers = if (memberDrafts.none { it.isSelf }) {
                                memberDrafts.mapIndexed { i, d -> d.copy(isSelf = i == 0) }
                            } else memberDrafts.toList()

                            onSave(trimmedName, selectedIcon, currencyCode, normalizedMembers, parsedBudget, isPinned)
                        }
                    ) {
                        Text(if (initialGroup == null) "Create Group" else "Save Changes")
                    }
                }
            }
        }
    }

    if (showCurrencyPicker) {
        CurrencyPickerSheet(
            selectedCode = currencyCode,
            onSelect = { currencyCode = it.code },
            onDismiss = { showCurrencyPicker = false }
        )
    }
}
