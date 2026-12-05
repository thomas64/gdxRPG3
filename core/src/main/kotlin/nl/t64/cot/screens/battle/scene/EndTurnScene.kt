package nl.t64.cot.screens.battle.scene

import com.badlogic.gdx.scenes.scene2d.Action
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.actions.Actions
import nl.t64.cot.components.battle.Character
import nl.t64.cot.components.battle.StatChange


class EndTurnScene(
    heroCharacter: Character
) : BattleScene(heroCharacter) {

    fun play(stage: Stage, carriedOverAp: StatChange, onFinished: () -> Unit) {
        fadeInAndPlay(stage, createEndTurn(carriedOverAp), onFinished)
    }

    private fun createEndTurn(carriedOverAp: StatChange): Action {
        return Actions.sequence(
            Actions.run { showFloatingStatChange(carriedOverAp, offsetX = 0f) },
            createWaitForNumber(numberDelay = 0f)
        )
    }

}
