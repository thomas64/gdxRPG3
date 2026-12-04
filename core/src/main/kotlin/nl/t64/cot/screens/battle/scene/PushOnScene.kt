package nl.t64.cot.screens.battle.scene

import com.badlogic.gdx.scenes.scene2d.Action
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.actions.Actions
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.components.battle.Character
import nl.t64.cot.components.battle.StatChange


private const val PUSH_ON_MOMENT = HERO_TIME_UNTIL_LAST_FRAME
private const val PUSH_ON_HOLD_DURATION = 0.5f

class PushOnScene(
    heroCharacter: Character
) : BattleScene(heroCharacter) {

    fun play(stage: Stage, statChange: StatChange, onFinished: () -> Unit) {
        fadeInAndPlay(stage, createPushOn(statChange), onFinished)
    }

    private fun createPushOn(statChange: StatChange): Action {
        return Actions.sequence(
            Actions.run { heroCombatant.playMotion(CombatantMotion.ITEM) },
            Actions.delay(PUSH_ON_MOMENT),
            Actions.run {
                playSe(AudioEvent.SE_CAST_BUFF)
                showFloatingStatChange(statChange, offsetX = 0f)
            },
            Actions.parallel(Actions.delay(PUSH_ON_HOLD_DURATION, createHeroWait()),
                             createWaitForNumber(numberDelay = 0f))
        )
    }

}
