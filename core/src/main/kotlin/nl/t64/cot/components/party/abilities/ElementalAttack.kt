package nl.t64.cot.components.party.abilities

import nl.t64.cot.components.battle.AttackData
import nl.t64.cot.components.battle.Participant
import nl.t64.cot.components.party.skills.SkillItemId


class ElementalAttack(
    abilityItem: AbilityItem,
    attacker: Participant
) : Strike(
    abilityItem,
    attacker
) {

    override val protectionTitle: String get() = "Enemy magic protection:"

    override fun handle(): List<AttackData> {
        val attackDataList = super.handle()
        attackDataList.forEach { it.magicAbility = abilityItem.id }
        return attackDataList
    }

    override fun createCopyForPreview(): BattleAbilityItem {
        return ElementalAttack(abilityItem.copy(isPreview = true), attacker)
    }

    override fun createCostLine(): String {
        return "".withNextLine().withNextLine() + "[GRAY]Cost: ${createResourceCost()}[BLACK]"
    }

    override fun getTargetDefense(): Int {
        return 0
    }

    override fun getTargetProtection(): Int {
        return target.character.getCalculatedTotalMagicProtection()
    }

    override fun isPhysical(): Boolean {
        return false
    }

    override fun getCriticalHitSkillId(): SkillItemId {
        return SkillItemId.WIZARD
    }

}
