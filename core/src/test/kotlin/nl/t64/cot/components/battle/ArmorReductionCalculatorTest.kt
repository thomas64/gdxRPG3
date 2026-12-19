package nl.t64.cot.components.battle

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test


private const val EXPECTED_CAP_PERCENT: Int = 70

internal class ArmorReductionCalculatorTest {

    @Test
    fun `when armor is zero or lower, should give no reduction`() {
        assertThat(ArmorReductionCalculator(0).toPercent()).isEqualTo(0)
        assertThat(ArmorReductionCalculator(-5).toPercent()).isEqualTo(0)
    }

    @Test
    fun `when wearing a full set, should give linear reduction`() {
        assertThat(ArmorReductionCalculator(14).toPercent()).isEqualTo(6)      // 7 * 2             basic light
        assertThat(ArmorReductionCalculator(56).toPercent()).isEqualTo(23)     // 7 * 8             masterwork light
        assertThat(ArmorReductionCalculator(72).toPercent()).isEqualTo(29)     // 7 * 10 + 1 + 1    basic medium
        assertThat(ArmorReductionCalculator(114).toPercent()).isEqualTo(46)    // 7 * 16 + 1 + 1    masterwork medium
        assertThat(ArmorReductionCalculator(130).toPercent()).isEqualTo(53)    // 7 * 18 + 2 + 2    basic heavy
        assertThat(ArmorReductionCalculator(172).toPercent()).isEqualTo(70)    // 7 * 24 + 2 + 2    masterwork heavy
    }

    @Test
    fun `when armor is above a full masterwork heavy set, should stay on cap`() {
        assertThat(ArmorReductionCalculator(173).toPercent()).isEqualTo(EXPECTED_CAP_PERCENT)
        assertThat(ArmorReductionCalculator(1000).toPercent()).isEqualTo(EXPECTED_CAP_PERCENT)
        assertThat(ArmorReductionCalculator(100000).toPercent()).isEqualTo(EXPECTED_CAP_PERCENT)
    }

    @Test
    fun `when armor keeps rising, should never drop and never pass cap`() {
        var previousPercentage = 0
        (1..1000).forEach { armor: Int ->
            val percentage: Int = ArmorReductionCalculator(armor).toPercent()
            assertThat(percentage).isGreaterThanOrEqualTo(previousPercentage)
            assertThat(percentage).isLessThanOrEqualTo(EXPECTED_CAP_PERCENT)
            previousPercentage = percentage
        }
    }

}
