package nl.t64.cot.components.party.abilities

import nl.t64.cot.components.battle.Participant


private const val BASE_SHIELD_HP: Int = 15
private const val SHIELD_HP_PER_WIZARD_RANK: Int = 5

class MagicShield(
    abilityItem: AbilityItem,
    attacker: Participant
) : BuffAbilityItem(
    abilityItem,
    attacker
) {

    override fun isBuffActive(): Boolean {
        return target.character.bonus.magicShieldHp > 0
    }

    override fun getBuffDescription(): String {
        return "Absorbs ${calculateBonusValue()} physical damage"
    }

    override fun getCastMessage(bonusValue: Int): String {
        return "+$bonusValue Shield"
    }

    override fun applyBuff(bonusValue: Int) {
        target.character.bonus.magicShieldHp = bonusValue
    }

    override fun calculateBonusValue(): Int {
        val wizardRank: Int = super.calculateBonusValue()
        return BASE_SHIELD_HP + (SHIELD_HP_PER_WIZARD_RANK * wizardRank)
    }

}
