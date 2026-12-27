package nl.t64.cot.components.party.abilities

import com.badlogic.gdx.graphics.Color
import nl.t64.cot.components.battle.AP_CAP
import nl.t64.cot.components.battle.Participant
import nl.t64.cot.components.battle.StatChange
import nl.t64.cot.components.party.CalcAttributeId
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

    override fun createStatChange(bonusValue: Int): StatChange {
        return StatChange("+$bonusValue%", CalcAttributeId.DEFENSE.title, Color.YELLOW)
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

 10     Mozes, Basic Light                               1       11     19     27     39      51
                                                         5       15     24     33     46      60
                                                        10       20     30     40     55      70
 12     Fine Light                                       1       13     21     29     40      52
                                                         5       18     27     35     48      61
                                                        10       24     34     43     58      72
 14     Specialist Light                                 1       15     23     30     42      53
                                                         5       21     29     38     50      63
                                                        10       28     37     46     60      74
 16     Masterwork Light                                 1       18     25     33     44      55
                                                         5       24     32     40     53      65
                                                        10       32     41     50     63      76
 17     Basic Medium                                     1       19     26     34     45      56
                                                         5       26     34     42     54      66
                                                        10       34     43     51     64      77
 19     Fine Medium                                      1       21     28     35     46      57
                                                         5       29     37     44     56      68
                                                        10       38     46     54     67      79
 21     Specialist Medium                                1       23     30     37     48      58
                                                         5       32     39     47     58      69
                                                        10       42     50     58     69      81
 23     Masterwork Medium                                1       25     32     39     49      60
                                                         5       35     42     49     60      71
                                                        10       46     53     61     72      83
 24     Basic Heavy                                      1       26     33     40     50      60
                                                         5       36     43     50     61      72
                                                        10       48     55     62     73      84
 26     Fine Heavy                                       1       29     36     42     52      62
                                                         5       39     46     53     63      73
                                                        10       52     59     66     76      86
 28     Specialist Heavy                                 1       31     37     44     54      63
                                                         5       42     49     55     65      75
                                                        10       56     62     69     78      88
 30     Masterwork Heavy                                 1       33     39     46     55      65
                                                         5       45     51     58     67      77
                                                        10       60     66     72     81      90
*/
