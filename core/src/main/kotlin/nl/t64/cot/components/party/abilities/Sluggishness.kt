package nl.t64.cot.components.party.abilities

import nl.t64.cot.components.battle.Participant
import nl.t64.cot.components.battle.StatChange
import nl.t64.cot.components.party.stats.StatItemId


class Sluggishness(
    abilityItem: AbilityItem,
    attacker: Participant
) : BuffAbilityItem(
    abilityItem,
    attacker
) {

    override fun isBuffActive(): Boolean {
        return target.character.bonus.speedFromSpell < 0
    }

    override fun getBuffDescription(): String {
        return "-${calculateBonusValue()} Speed"
    }

    override fun createStatChange(bonusValue: Int): StatChange {
        return createStatDecrease(StatItemId.SPEED, bonusValue)
    }

    override fun applyBuff(bonusValue: Int) {
        target.character.bonus.speedFromSpell = -bonusValue
    }

}
