package nl.t64.cot.components.party.abilities

import nl.t64.cot.components.battle.Participant
import nl.t64.cot.components.battle.StatChange
import nl.t64.cot.components.party.stats.StatItemId


class Resistance(
    abilityItem: AbilityItem,
    attacker: Participant
) : BuffAbilityItem(
    abilityItem,
    attacker
) {

    override fun isBuffActive(): Boolean {
        return target.character.bonus.willpowerFromSpell > 0
    }

    override fun getBuffDescription(): String {
        return "+${calculateBonusValue()} Willpower"
    }

    override fun createStatChange(bonusValue: Int): StatChange {
        return createStatIncrease(StatItemId.WILLPOWER, bonusValue)
    }

    override fun applyBuff(bonusValue: Int) {
        target.character.bonus.willpowerFromSpell = bonusValue
    }

}
