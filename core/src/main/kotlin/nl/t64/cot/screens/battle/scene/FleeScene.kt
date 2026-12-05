package nl.t64.cot.screens.battle.scene

import com.badlogic.gdx.scenes.scene2d.Action
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.actions.Actions
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.components.battle.Character


private const val RUN_OUT_DURATION = 0.8f

class FleeScene(
    heroCharacter: Character
) : BattleScene(heroCharacter) {

    fun play(stage: Stage, heroTable: Actor, onFinished: () -> Unit) {
        fadeInAndPlay(stage, createFlee(), onFinished)
        placeBehind(heroTable)
    }

    private fun createFlee(): Action {
        return Actions.sequence(
            Actions.run { playSe(AudioEvent.SE_FLEE) },
            Actions.delay(0.2f),
            Actions.run { heroCombatant.playMotion(CombatantMotion.ESCAPE) },
            Actions.targeting(heroCombatant, Actions.moveBy(-getDistanceToLeftEdge(), 0f, RUN_OUT_DURATION))
        )
    }

    private fun placeBehind(actor: Actor) {
        zIndex = actor.zIndex
    }

    private fun getDistanceToLeftEdge(): Float {
        return heroCombatant.x + heroCombatant.width
    }

}
