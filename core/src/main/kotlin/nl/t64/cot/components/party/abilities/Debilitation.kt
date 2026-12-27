package nl.t64.cot.components.party.abilities

import nl.t64.cot.components.battle.Participant
import nl.t64.cot.components.battle.StatChange
import nl.t64.cot.components.party.stats.StatItemId


class Debilitation(
    abilityItem: AbilityItem,
    attacker: Participant
) : BuffAbilityItem(
    abilityItem,
    attacker
) {

    override fun isBuffActive(): Boolean {
        return target.character.bonus.strengthFromSpell < 0
    }

    override fun getBuffDescription(): String {
        return "-${calculateBonusValue()} Strength"
    }

    override fun createStatChange(bonusValue: Int): StatChange {
        return createStatDecrease(StatItemId.STRENGTH, bonusValue)
    }

    override fun applyBuff(bonusValue: Int) {
        target.character.bonus.strengthFromSpell = -bonusValue
    }

}
