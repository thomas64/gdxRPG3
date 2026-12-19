package nl.t64.cot.components.battle

import kotlin.math.roundToInt


const val MAX_PROTECTION_PERCENT: Int = 90
const val MAX_BASE_PROTECTION_PERCENT: Int = 70      // max from armor alone, and from willpower up to its max rank
private const val ARMOR_FOR_MAX_PROTECTION: Float = 172f     // 7 * 24 + 2 + 2  full masterwork heavy set

/**
 * Armor points become 'Protection' in %, linear: every armor point counts the same.
 * A full masterwork heavy set gives the max protection from armor.
 * Shields, rings, necklaces, potions and spells add their protection on top of this, up to [MAX_PROTECTION_PERCENT].
 */
class ArmorReductionCalculator(
    private val armor: Int
) {

    fun toPercent(): Int {
        if (armor <= 0) return 0

        val protection: Float = armor * MAX_BASE_PROTECTION_PERCENT / ARMOR_FOR_MAX_PROTECTION
        return protection.roundToInt().coerceAtMost(MAX_BASE_PROTECTION_PERCENT)
    }

}
