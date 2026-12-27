package com.evenledger.app.domain.math

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

sealed interface SplitValidationError {
    data object EmptyParticipants : SplitValidationError
    data object NonPositiveTotal : SplitValidationError
    data object NegativeInput : SplitValidationError
    data class ExactSumMismatch(val differenceMinor: Long) : SplitValidationError
    data class PercentSumMismatch(val currentTotalBps: Int) : SplitValidationError
    data object ZeroTotalWeight : SplitValidationError
    data object EmptyItems : SplitValidationError
    data class ItemWithoutParticipants(val itemIndex: Int) : SplitValidationError
}

sealed interface SplitResult {
    data class Valid(val sharesMinor: Map<Long, Long>) : SplitResult
    data class Invalid(val error: SplitValidationError) : SplitResult
}

data class ItemizedCalculationInput(
    val label: String,
    val amountMinor: Long,
    val participantMemberIds: List<Long>
)

object SplitCalculator {

    const val FULL_PERCENT_BPS = 10_000

    fun calculateEqual(
        totalMinor: Long,
        participantIds: List<Long>
    ): SplitResult {
        if (totalMinor <= 0L) return SplitResult.Invalid(SplitValidationError.NonPositiveTotal)
        val distinctIds = participantIds.distinct()
        if (distinctIds.isEmpty()) return SplitResult.Invalid(SplitValidationError.EmptyParticipants)

        val count = distinctIds.size.toLong()
        val base = totalMinor / count
        val remainder = (totalMinor % count).toInt()

        val result = linkedMapOf<Long, Long>()
        distinctIds.forEachIndexed { index, memberId ->
            result[memberId] = base + if (index < remainder) 1L else 0L
        }
        return SplitResult.Valid(result)
    }

    fun calculateExact(
        totalMinor: Long,
        exactAmountsMinor: Map<Long, Long>
    ): SplitResult {
        if (totalMinor <= 0L) return SplitResult.Invalid(SplitValidationError.NonPositiveTotal)
        if (exactAmountsMinor.isEmpty()) return SplitResult.Invalid(SplitValidationError.EmptyParticipants)
        if (exactAmountsMinor.values.any { it < 0L }) {
            return SplitResult.Invalid(SplitValidationError.NegativeInput)
        }
        val sum = exactAmountsMinor.values.sum()
        if (sum != totalMinor) {
            return SplitResult.Invalid(
                SplitValidationError.ExactSumMismatch(differenceMinor = totalMinor - sum)
            )
        }
        return SplitResult.Valid(exactAmountsMinor.toMap())
    }

    fun calculatePercent(
        totalMinor: Long,
        percentBasisPoints: Map<Long, Int>
    ): SplitResult {
        if (totalMinor <= 0L) return SplitResult.Invalid(SplitValidationError.NonPositiveTotal)
        if (percentBasisPoints.isEmpty()) return SplitResult.Invalid(SplitValidationError.EmptyParticipants)
        if (percentBasisPoints.values.any { it < 0 }) {
            return SplitResult.Invalid(SplitValidationError.NegativeInput)
        }
        val totalBps = percentBasisPoints.values.sum()
        if (totalBps != FULL_PERCENT_BPS) {
            return SplitResult.Invalid(SplitValidationError.PercentSumMismatch(totalBps))
        }
        val weights = percentBasisPoints.mapValues { it.value.toLong() }
        return SplitResult.Valid(apportionLargestRemainder(totalMinor, weights))
    }

    fun calculateShares(
        totalMinor: Long,
        weightsScaled: Map<Long, Long>
    ): SplitResult {
        if (totalMinor <= 0L) return SplitResult.Invalid(SplitValidationError.NonPositiveTotal)
        if (weightsScaled.isEmpty()) return SplitResult.Invalid(SplitValidationError.EmptyParticipants)
        if (weightsScaled.values.any { it < 0L }) {
            return SplitResult.Invalid(SplitValidationError.NegativeInput)
        }
        val totalWeight = weightsScaled.values.sum()
        if (totalWeight <= 0L) {
            return SplitResult.Invalid(SplitValidationError.ZeroTotalWeight)
        }
        return SplitResult.Valid(apportionLargestRemainder(totalMinor, weightsScaled))
    }

    fun calculateItemized(
        items: List<ItemizedCalculationInput>,
        taxMinor: Long,
        tipMinor: Long,
        allMemberIds: List<Long>
    ): SplitResult {
        if (items.isEmpty()) return SplitResult.Invalid(SplitValidationError.EmptyItems)
        if (taxMinor < 0L || tipMinor < 0L) {
            return SplitResult.Invalid(SplitValidationError.NegativeInput)
        }

        val memberSubtotals = linkedMapOf<Long, Long>()
        allMemberIds.forEach { memberSubtotals[it] = 0L }

        items.forEachIndexed { index, item ->
            if (item.amountMinor < 0L) {
                return SplitResult.Invalid(SplitValidationError.NegativeInput)
            }
            val participants = item.participantMemberIds.distinct()
            if (participants.isEmpty()) {
                return SplitResult.Invalid(SplitValidationError.ItemWithoutParticipants(index))
            }
            if (item.amountMinor > 0L) {
                val itemSplit = calculateEqual(item.amountMinor, participants)
                if (itemSplit is SplitResult.Invalid) return itemSplit
                val shares = (itemSplit as SplitResult.Valid).sharesMinor
                shares.forEach { (memberId, share) ->
                    memberSubtotals[memberId] = (memberSubtotals[memberId] ?: 0L) + share
                }
            }
        }

        val itemsTotal = items.sumOf { it.amountMinor }
        val extras = taxMinor + tipMinor
        val grandTotal = itemsTotal + extras
        if (grandTotal <= 0L) {
            return SplitResult.Invalid(SplitValidationError.NonPositiveTotal)
        }

        val finalShares = memberSubtotals.toMutableMap()
        if (extras > 0L) {
            val activeWeights = memberSubtotals.filterValues { it > 0L }
            val extraDistribution = if (activeWeights.isNotEmpty()) {
                apportionLargestRemainder(extras, activeWeights)
            } else {
                val fallbackIds = items.flatMap { it.participantMemberIds }.distinct()
                apportionLargestRemainder(extras, fallbackIds.associateWith { 1L })
            }
            extraDistribution.forEach { (memberId, extraShare) ->
                finalShares[memberId] = (finalShares[memberId] ?: 0L) + extraShare
            }
        }

        return SplitResult.Valid(finalShares.filterKeys { it in allMemberIds || finalShares[it] != 0L })
    }

    /**
     * Distributes [totalMinor] proportionally to [weights] using Hamilton's Largest Remainder Method.
     * Guarantees sum(result.values) == totalMinor with deterministic tie-breaking by insertion/key order.
     */
    fun apportionLargestRemainder(
        totalMinor: Long,
        weights: Map<Long, Long>
    ): Map<Long, Long> {
        if (weights.isEmpty()) return emptyMap()
        val totalWeight = weights.values.sum()
        if (totalWeight <= 0L || totalMinor == 0L) {
            return weights.keys.associateWith { 0L }
        }

        val mc = MathContext(24, RoundingMode.HALF_EVEN)
        val totalBd = BigDecimal.valueOf(totalMinor)
        val totalWeightBd = BigDecimal.valueOf(totalWeight)

        data class Quota(
            val memberId: Long,
            val floorValue: Long,
            val remainder: BigDecimal,
            val order: Int
        )

        var floorSum = 0L
        val quotas = weights.entries.mapIndexed { index, (memberId, weight) ->
            if (weight <= 0L) {
                Quota(memberId, 0L, BigDecimal.ZERO, index)
            } else {
                val exact = totalBd.multiply(BigDecimal.valueOf(weight), mc).divide(totalWeightBd, mc)
                val floorVal = exact.setScale(0, RoundingMode.FLOOR).longValueExact()
                val rem = exact.subtract(BigDecimal.valueOf(floorVal))
                floorSum += floorVal
                Quota(memberId, floorVal, rem, index)
            }
        }

        val missing = (totalMinor - floorSum).toInt()
        val extraRecipients = if (missing > 0) {
            quotas.sortedWith(
                compareByDescending<Quota> { it.remainder }.thenBy { it.order }
            ).take(missing).map { it.memberId }.toSet()
        } else {
            emptySet()
        }

        val result = linkedMapOf<Long, Long>()
        quotas.forEach { q ->
            result[q.memberId] = q.floorValue + if (q.memberId in extraRecipients) 1L else 0L
        }
        return result
    }
}
