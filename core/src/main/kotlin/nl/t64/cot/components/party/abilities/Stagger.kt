package nl.t64.cot.components.party.abilities

import nl.t64.cot.components.battle.AttackData
import nl.t64.cot.components.battle.Participant
import nl.t64.cot.components.party.skills.SkillItemId
import nl.t64.cot.screens.battle.BattleUtils
import kotlin.math.roundToInt
import kotlin.random.Random


private const val TITLE_WIDTH: Int = 9

class Stagger(
    abilityItem: AbilityItem,
    attacker: Participant
) : Strike(
    abilityItem,
    attacker
) {

    override val titleWidth: Int get() = TITLE_WIDTH

    override fun createCopyForPreview(): BattleAbilityItem {
        return Stagger(abilityItem.copy(isPreview = true), attacker)
    }

    override fun createAdditionalHitChance(): String {
        return "Stagger chance:                     ${createStaggerText()}".withNextLine()
    }

    override fun createAdditionalStat(): String {
        return "Stagger: ${createStaggerText()}".withNextLine()
    }

    override fun handleSuccess(attackData: AttackData) {
        val isStaggered: Boolean = calculateStaggerPercentage() > Random.nextInt(0, 100)

        if (isStaggered) BattleUtils.staggerTarget(target)
        super.handleSuccess(attackData)
        attackData.isStaggered = isStaggered
    }

    private fun createStaggerText(): String {
        return "${String.format("%3d", calculateStaggerPercentage())} %"
    }

    private fun calculateStaggerPercentage(): Int {
        val attackerWarriorRank: Int = attacker.character.getCalculatedTotalSkillOf(SkillItemId.WARRIOR)
        if (attackerWarriorRank == 0) return 0
        val warriorChance: Float = (target.staggerChance / 100f) * (5f * attackerWarriorRank)
        return (target.staggerChance + warriorChance).roundToInt().coerceAtMost(100)
    }

}
