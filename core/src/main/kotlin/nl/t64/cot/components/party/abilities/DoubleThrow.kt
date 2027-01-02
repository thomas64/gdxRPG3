package nl.t64.cot.components.party.abilities

import nl.t64.cot.components.battle.AttackData
import nl.t64.cot.components.battle.Participant


class DoubleThrow(
    abilityItem: AbilityItem,
    attacker: Participant
) : Strike(
    abilityItem,
    attacker
) {

    override val amountOfHitsText: String get() = " [BLUE]x2[BLACK]"

    override fun createCopyForPreview(): BattleAbilityItem {
        return DoubleThrow(abilityItem.copy(isPreview = true), attacker)
    }

    override fun calculateExpectedHpChange(): Int {
        return super.calculateExpectedHpChange() * 2
    }

    override fun handle(): List<AttackData> {
        val attackDataList = mutableListOf<AttackData>()

        handleSingleAttack(attackDataList)

        if (attackDataList[0].isTargetDead) return attackDataList
        if (attackDataList[0].attackerWeaponBrokeMessage != null) return attackDataList

        handleSingleAttack(attackDataList)

        return attackDataList
    }

}
