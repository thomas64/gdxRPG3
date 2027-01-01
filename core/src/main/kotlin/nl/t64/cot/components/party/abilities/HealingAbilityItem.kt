package nl.t64.cot.components.party.abilities

import com.badlogic.gdx.graphics.Color
import nl.t64.cot.components.battle.AttackData
import nl.t64.cot.components.battle.Participant
import nl.t64.cot.components.battle.StatChange


abstract class HealingAbilityItem(
    abilityItem: AbilityItem,
    attacker: Participant
) : BattleAbilityItem(
    abilityItem,
    attacker
) {

    override fun createCopyForPreview(): BattleAbilityItem {
        throw IllegalStateException("HealingAbilityItem does not support preview copies.")
    }

    override fun createPreviewMessage(): String {
        return """
            $name

            Effect:
            ${target.character.name} recovers ${calculateHealPoints()} HP.
        """.trimIndent()
    }

    override fun calculateExpectedHpChange(): Int {
        return calculateHealPoints()
    }

    override fun handleSuccess(attackData: AttackData) {
        throw IllegalStateException("HealingAbilityItem does not support handleSuccess.")
    }

    override fun handle(): List<AttackData> {
        val specialData = AttackData()
        specialData.attacker = attacker.character.name
        specialData.target = target.character.name
        specialData.ability = id

        val healPoints: Int = calculateHealPoints()

        specialData.statChange = StatChange("+$healPoints", "Hit Points", Color.GREEN)
        target.character.recoverPartHp(healPoints)

        return listOf(specialData)
    }

    private fun calculateHealPoints(): Int {
        val missingHp: Int = target.character.maximumHp - target.character.currentHp
        return calculateMaxHealPoints().coerceAtMost(missingHp)
    }

    protected abstract fun calculateMaxHealPoints(): Int

}
