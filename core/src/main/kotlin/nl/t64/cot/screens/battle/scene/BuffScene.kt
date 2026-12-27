package nl.t64.cot.screens.battle.scene

import com.badlogic.gdx.scenes.scene2d.Action
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.actions.Actions
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.components.battle.Character
import nl.t64.cot.components.battle.StatChange


private const val CAST_MOMENT = HERO_TIME_UNTIL_LAST_FRAME
private const val CAST_HOLD_DURATION = 0.5f

class BuffScene(
    heroCharacter: Character,
    allyCharacter: Character,
    animationId: BattleSceneAnimationId
) : BattleSceneWithAlly(heroCharacter, allyCharacter) {

    private val buffAnimation: BattleSceneAnimation = BattleSceneAnimationDatabase.getAnimation(animationId)

    fun play(stage: Stage, statChange: StatChange, onFinished: () -> Unit) {
        fadeInAndPlay(stage, createBuff(statChange), onFinished)
    }

    private fun createBuff(statChange: StatChange): Action {
        return Actions.sequence(
            Actions.run { heroCombatant.playMotion(CombatantMotion.SPELL) },
            Actions.delay(CAST_MOMENT),
            Actions.run {
                playSe(AudioEvent.SE_CAST_BUFF)
                allyCombatant.playMotion(CombatantMotion.ITEM)
                playAnimationAtFeetOf(allyCombatant, buffAnimation)
            },
            Actions.parallel(Actions.delay(CAST_HOLD_DURATION, createHeroWait()),
                             Actions.delay(buffAnimation.durationInSeconds)),
            Actions.run {
                allyCombatant.playMotion(CombatantMotion.WAIT)
                showNumberSinkingOnto(allyCombatant, createStatChangeNumber(statChange), offsetX = 0f)
            },
            createWaitForNumber(numberDelay = 0f)
        )
    }

}
