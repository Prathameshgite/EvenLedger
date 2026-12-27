package com.evenledger.app.data.export

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class EvenLedgerBackupPayload(
    val schemaVersion: Int = 2,
    val exportedAtEpochMs: Long,
    val groups: List<BackupGroup>
)

@Serializable
data class BackupGroup(
    val name: String,
    val iconName: String,
    val baseCurrencyCode: String,
    val isArchived: Boolean,
    val simplifyDebts: Boolean,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val budgetBaseMinor: Long? = null,
    val isPinned: Boolean = false,
    val members: List<BackupMember>,
    val fxRates: List<BackupFxRate>,
    val expenses: List<BackupExpense>,
    val settlements: List<BackupSettlement>,
    val templates: List<BackupTemplate> = emptyList()
)

@Serializable
data class BackupMember(
    val localId: Long,
    val name: String,
    val colorIndex: Int,
    val isSelf: Boolean,
    val isArchived: Boolean,
    val sortOrder: Int,
    val upiId: String? = null
)

@Serializable
data class BackupTemplate(
    val title: String,
    val categoryName: String,
    val amountMinor: Long,
    val currencyCode: String,
    val paidByMemberLocalId: Long? = null,
    val createdAtEpochMs: Long
)

@Serializable
data class BackupFxRate(
    val currencyCode: String,
    val rateToBaseScaled: Long,
    val updatedAtEpochMs: Long
)

@Serializable
data class BackupExpense(
    val title: String,
    val categoryName: String,
    val originalAmountMinor: Long,
    val currencyCode: String,
    val fxRateToBaseScaled: Long,
    val baseAmountMinor: Long,
    val splitModeName: String,
    val taxMinor: Long,
    val tipMinor: Long,
    val expenseDateEpochDay: Long,
    val notes: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val payers: List<BackupPayer>,
    val splits: List<BackupSplit>,
    val itemizedRows: List<BackupItemizedRow>
)

@Serializable
data class BackupPayer(
    val memberLocalId: Long,
    val paidOriginalMinor: Long,
    val paidBaseMinor: Long
)

@Serializable
data class BackupSplit(
    val memberLocalId: Long,
    val inputValueScaled: Long,
    val owedBaseMinor: Long
)

@Serializable
data class BackupItemizedRow(
    val label: String,
    val amountMinor: Long,
    val participantMemberLocalIds: List<Long>,
    val sortOrder: Int
)

@Serializable
data class BackupSettlement(
    val fromMemberLocalId: Long,
    val toMemberLocalId: Long,
    val amountBaseMinor: Long,
    val currencyCode: String,
    val originalAmountMinor: Long,
    val settledDateEpochDay: Long,
    val note: String,
    val createdAtEpochMs: Long
)

object JsonBackupSerializer {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(payload: EvenLedgerBackupPayload): String = json.encodeToString(payload)

    fun decode(raw: String): EvenLedgerBackupPayload {
        val parsed = json.decodeFromString<EvenLedgerBackupPayload>(raw)
        require(parsed.schemaVersion == 1 || parsed.schemaVersion == 2) {
            "Unsupported backup schema version: ${parsed.schemaVersion}"
        }
        return parsed
    }
}
