package nl.t64.cot.components.party.abilities

import nl.t64.cot.components.battle.AP_CAP
import nl.t64.cot.components.battle.Participant
import nl.t64.cot.components.party.inventory.InventoryGroup
import nl.t64.cot.components.party.skills.SkillItemId
import kotlin.math.roundToInt


private const val BASE_MAX_BONUS: Float = 60f
private const val BASE_GUARD_EFFECTIVENESS: Float = 0.7f
private const val GUARD_EFFECTIVENESS_PER_SHIELD_RANK: Float = 0.03f

class Guard(
    abilityItem: AbilityItem,
    attacker: Participant
) : BuffAbilityItem(
    abilityItem,
    attacker
) {

    override fun isWeaponAllowed(): Boolean {
        return attacker.character.getInventoryItem(InventoryGroup.SHIELD) != null
    }

    override fun isBuffActive(): Boolean {
        return target.isGuarding
    }

    override fun createPreviewMessage(): String {
        return """
            $name

            Effect:
            ${getBuffDescription()}
            until your next turn.
        """.trimIndent()
    }

    override fun getBuffDescription(): String {
        return "+${calculateBonusValue()}% Defense"
    }

    override fun getCastMessage(bonusValue: Int): String {
        return "+$bonusValue% Def"
    }

    override fun applyBuff(bonusValue: Int) {
        target.character.bonus.defenseFromGuard = bonusValue
    }

    override fun calculateBonusValue(): Int {
        val defense: Int = attacker.character.getCalculatedTotalDefense()
        val shieldRank: Int = attacker.character.getCalculatedTotalSkillOf(SkillItemId.SHIELD)
        val maxBonus: Float = BASE_MAX_BONUS - (defense / 2f)                                                           // defense 11 -> 54.5, defense 60 -> 30
        val apRatio: Float = ap / AP_CAP.toFloat()                                                                      // 2 AP -> 0.2, 10 AP -> 1.0
        val guardEffectiveness: Float = BASE_GUARD_EFFECTIVENESS + (GUARD_EFFECTIVENESS_PER_SHIELD_RANK * shieldRank)   // shield rank 1 -> 0.73, shield rank 10 -> 1.0
        return (maxBonus * apRatio * guardEffectiveness).roundToInt()                                                   // defense 11, 10 AP, shield rank 1 -> 40
    }

}

/*
Total Defense while guarding (Defense + bonus), by AP spent on Guard.
Shields with the same base defense give the same values.

Shield  Shields                                     Shield  Defense  Guard  Guard  Guard   Guard
Defense                                               Rank            2 AP   4 AP   7 AP   10 AP

  8     Mozes                                            1        9     17     25     37      50
                                                         5       12     21     30     44      58
                                                        10       16     26     37     52      68
 10     Basic Light                                      1       11     19     27     39      51
                                                         5       15     24     33     46      60
                                                        10       20     30     40     55      70
 14     Fine Light, Basic Medium                         1       15     23     30     42      53
                                                         5       21     29     38     50      63
                                                        10       28     37     46     60      74
 18     Specialist Light, Fine Medium, Basic Heavy       1       20     27     35     46      57
                                                         5       27     35     43     55      67
                                                        10       36     44     53     65      78
 22     Masterwork Light, Specialist Medium, Fine Heavy  1       24     31     38     49      59
                                                         5       33     40     48     59      70
                                                        10       44     52     59     71      82
 26     Masterwork Medium, Specialist Heavy              1       29     36     42     52      62
                                                         5       39     46     53     63      73
                                                        10       52     59     66     76      86
 30     Masterwork Heavy                                 1       33     39     46     55      65
                                                         5       45     51     58     67      77
                                                        10       60     66     72     81      90
*/
