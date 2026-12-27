package nl.t64.cot.components.party.abilities

import com.badlogic.gdx.graphics.Color
import nl.t64.cot.Utils.gameData
import nl.t64.cot.components.battle.AttackData
import nl.t64.cot.components.battle.Participant
import nl.t64.cot.components.battle.StatChange
import nl.t64.cot.components.party.skills.SkillItemId
import nl.t64.cot.components.party.stats.StatItemId


private val STAT_INCREASE_COLOR = Color(1f, 0.8f, 0.3f, 1f)
private val STAT_DECREASE_COLOR = Color(0.75f, 0.3f, 1f, 1f)

abstract class BuffAbilityItem(
    abilityItem: AbilityItem,
    attacker: Participant
) : BattleAbilityItem(
    abilityItem,
    attacker
) {

    override fun createCopyForPreview(): BattleAbilityItem {
        throw IllegalStateException("BuffAbilityItem does not support preview copies.")
    }

    override fun handleSuccess(attackData: AttackData) {
        throw IllegalStateException("BuffAbilityItem does not support handleSuccess.")
    }

    override fun createPreviewMessage(): String {
        return """
            $name on ${target.character.name}

            Requires:
            ${abilityItem.requiredResource.title} (1/${gameData.inventory.getTotalOfItem(abilityItem.requiredResource.id)})

            Effect:
            ${getBuffDescription()}
        """.trimIndent().trimMargin()
    }

    override fun handle(): List<AttackData> {
        val specialData = AttackData()
        specialData.attacker = attacker.character.name
        specialData.target = target.character.name
        specialData.ability = id

        val bonusValue: Int = calculateBonusValue()

        specialData.statChange = createStatChange(bonusValue)
        applyBuff(bonusValue)

        return listOf(specialData)
    }

    protected open fun calculateBonusValue(): Int {
        return attacker.character.getCalculatedTotalSkillOf(SkillItemId.WIZARD)
    }

    protected fun createStatIncrease(stat: StatItemId, bonusValue: Int): StatChange {
        return StatChange("+$bonusValue", stat.title, STAT_INCREASE_COLOR)
    }

    protected fun createStatDecrease(stat: StatItemId, bonusValue: Int): StatChange {
        return StatChange("-$bonusValue", stat.title, STAT_DECREASE_COLOR)
    }

    abstract fun isBuffActive(): Boolean
    protected abstract fun getBuffDescription(): String
    protected abstract fun createStatChange(bonusValue: Int): StatChange
    protected abstract fun applyBuff(bonusValue: Int)

}

