package nl.t64.cot.screens.battle.scene

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.Action
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.actions.Actions
import com.badlogic.gdx.scenes.scene2d.ui.Table
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.components.battle.Character
import nl.t64.cot.components.party.abilities.AbilityItemId


private const val CHANT_BEFORE_PERFORMANCE_TEXT = 0.5f

class PerformScene(
    heroCharacter: Character
) : BattleScene(heroCharacter) {

    fun play(stage: Stage, performance: AbilityItemId, onFinished: () -> Unit) {
        fadeInAndPlay(stage, createPerform(performance), onFinished)
    }

    private fun createPerform(performance: AbilityItemId): Action {
        return Actions.sequence(
            Actions.run {
                playSe(performance.getPerformanceSound())
                heroCombatant.playMotion(CombatantMotion.CHANT)
            },
            Actions.delay(CHANT_BEFORE_PERFORMANCE_TEXT),
            Actions.run { showPerformanceText(performance) },
            createWaitForNumber(numberDelay = 0f)
        )
    }

    private fun showPerformanceText(performance: AbilityItemId) {
        val text: Table = createNumber(performance.getPerformanceText(),
                                       NumberStyle.NORMAL.getFont(),
                                       Color.VIOLET,
                                       label = null)
        showNumberRisingFrom(heroCombatant, text)
    }

    private fun AbilityItemId.getPerformanceText(): String {
        return when (this) {
            AbilityItemId.PERFORM_BEAUTY -> "Beauty"
            AbilityItemId.PERFORM_CHAOS -> "Chaos"
            AbilityItemId.LULLABY -> "Lullaby"
            else -> throw IllegalArgumentException("PerformScene does not support $this.")
        }
    }

    private fun AbilityItemId.getPerformanceSound(): AudioEvent {
        return when (this) {
            AbilityItemId.PERFORM_BEAUTY -> AudioEvent.SE_PERFORM_BUFF
            AbilityItemId.PERFORM_CHAOS,
            AbilityItemId.LULLABY -> AudioEvent.SE_PERFORM_DEBUFF
            else -> throw IllegalArgumentException("PerformScene does not support $this.")
        }
    }

}
