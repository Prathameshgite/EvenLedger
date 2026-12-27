package com.evenledger.app.domain.math

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SplitCalculatorTest {

    @Test
    fun `calculateEqual distributes remainder deterministically and preserves exact sum`() {
        val result = SplitCalculator.calculateEqual(1000L, listOf(1L, 2L, 3L))
        assertThat(result).isInstanceOf(SplitResult.Valid::class.java)
        val shares = (result as SplitResult.Valid).sharesMinor
        assertThat(shares[1L]).isEqualTo(334L)
        assertThat(shares[2L]).isEqualTo(333L)
        assertThat(shares[3L]).isEqualTo(333L)
        assertThat(shares.values.sum()).isEqualTo(1000L)
    }

    @Test
    fun `calculateExact validates mismatch and succeeds on exact sum`() {
        val mismatch = SplitCalculator.calculateExact(500L, mapOf(1L to 200L, 2L to 250L))
        assertThat(mismatch).isEqualTo(SplitResult.Invalid(SplitValidationError.ExactSumMismatch(50L)))

        val exact = SplitCalculator.calculateExact(500L, mapOf(1L to 200L, 2L to 300L))
        assertThat(exact).isEqualTo(SplitResult.Valid(mapOf(1L to 200L, 2L to 300L)))
    }

    @Test
    fun `calculatePercent enforces 100 percent and uses largest remainder`() {
        val bad = SplitCalculator.calculatePercent(1000L, mapOf(1L to 5000, 2L to 4000))
        assertThat(bad).isEqualTo(SplitResult.Invalid(SplitValidationError.PercentSumMismatch(9000)))

        val good = SplitCalculator.calculatePercent(
            totalMinor = 100L,
            percentBasisPoints = mapOf(1L to 3334, 2L to 3333, 3L to 3333)
        )
        val shares = (good as SplitResult.Valid).sharesMinor
        assertThat(shares.values.sum()).isEqualTo(100L)
        assertThat(shares[1L]).isEqualTo(34L)
        assertThat(shares[2L]).isEqualTo(33L)
        assertThat(shares[3L]).isEqualTo(33L)
    }

    @Test
    fun `calculateShares apportions proportionally by weights`() {
        val result = SplitCalculator.calculateShares(1000L, mapOf(1L to 2L, 2L to 1L, 3L to 1L))
        val shares = (result as SplitResult.Valid).sharesMinor
        assertThat(shares[1L]).isEqualTo(500L)
        assertThat(shares[2L]).isEqualTo(250L)
        assertThat(shares[3L]).isEqualTo(250L)
        assertThat(shares.values.sum()).isEqualTo(1000L)
    }

    @Test
    fun `calculateItemized distributes items and proportional tax and tip accurately`() {
        val items = listOf(
            ItemizedCalculationInput("Pizza", 2000L, listOf(1L, 2L)), // 1000 each
            ItemizedCalculationInput("Steak", 2000L, listOf(3L))      // 2000 to #3
        )
        // Subtotal = 4000; #1=1000 (25%), #2=1000 (25%), #3=2000 (50%)
        // Tax 400 + Tip 400 = 800 -> #1 +200, #2 +200, #3 +400
        val result = SplitCalculator.calculateItemized(
            items = items,
            taxMinor = 400L,
            tipMinor = 400L,
            allMemberIds = listOf(1L, 2L, 3L)
        )
        val shares = (result as SplitResult.Valid).sharesMinor
        assertThat(shares[1L]).isEqualTo(1200L)
        assertThat(shares[2L]).isEqualTo(1200L)
        assertThat(shares[3L]).isEqualTo(2400L)
        assertThat(shares.values.sum()).isEqualTo(4800L)
    }
}
