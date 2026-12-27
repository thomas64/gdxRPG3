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

    protected fun calculateHealPoints(): Int {
        val missingHp: Int = target.character.maximumHp - target.character.currentHp
        return calculateMaxHealPoints().coerceAtMost(missingHp)
    }

    protected abstract fun calculateMaxHealPoints(): Int

    protected fun List<String>.alignCenter(): String {
        val maxLength: Int = this.maxOfOrNull { it.length } ?: return ""
        return this.joinToString(System.lineSeparator()) { line ->
            val padding: Int = (maxLength - line.length) / 2
            " ".repeat(padding) + line
        }
    }

}
