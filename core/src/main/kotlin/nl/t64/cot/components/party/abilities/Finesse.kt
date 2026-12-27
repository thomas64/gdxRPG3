package nl.t64.cot.components.party.abilities

import nl.t64.cot.components.battle.Participant
import nl.t64.cot.components.battle.StatChange
import nl.t64.cot.components.party.stats.StatItemId


class Finesse(
    abilityItem: AbilityItem,
    attacker: Participant
) : BuffAbilityItem(
    abilityItem,
    attacker
) {

    override fun isBuffActive(): Boolean {
        return target.character.bonus.dexterityFromSpell > 0
    }

    override fun getBuffDescription(): String {
        return "+${calculateBonusValue()} Dexterity"
    }

    override fun createStatChange(bonusValue: Int): StatChange {
        return createStatIncrease(StatItemId.DEXTERITY, bonusValue)
    }

    override fun applyBuff(bonusValue: Int) {
        target.character.bonus.dexterityFromSpell = bonusValue
    }

}
