package nl.t64.cot.screens.battle.scene

import com.badlogic.gdx.scenes.scene2d.Action
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.actions.Actions
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.components.battle.Character
import nl.t64.cot.components.battle.StatChange


class GuardScene(
    heroCharacter: Character
) : BattleScene(heroCharacter) {

    fun play(stage: Stage, statChange: StatChange, onFinished: () -> Unit) {
        fadeInAndPlay(stage, createGuard(statChange), onFinished)
    }

    private fun createGuard(statChange: StatChange): Action {
        return Actions.sequence(
            Actions.run { playSe(AudioEvent.SE_GUARD) },
            Actions.delay(0.04f),
            Actions.run { heroCombatant.playMotion(CombatantMotion.GUARD) },
            Actions.delay(0.5f),
            Actions.run { showFloatingStatChange(statChange, offsetX = 0f) },
            createWaitForNumber(numberDelay = 0f)
        )
    }

}
