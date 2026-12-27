package nl.t64.cot.screens.battle.scene

import com.badlogic.gdx.scenes.scene2d.Action
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.actions.Actions
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.components.battle.Character
import nl.t64.cot.components.battle.StatChange


class BuffOnSelfScene(
    heroCharacter: Character,
    animationId: BattleSceneAnimationId
) : BattleScene(heroCharacter) {

    private val buffAnimation: BattleSceneAnimation = BattleSceneAnimationDatabase.getAnimation(animationId)

    fun play(stage: Stage, statChange: StatChange, onFinished: () -> Unit) {
        fadeInAndPlay(stage, createBuff(statChange), onFinished)
    }

    private fun createBuff(statChange: StatChange): Action {
        return Actions.sequence(
            Actions.run {
                playSe(AudioEvent.SE_CAST_BUFF)
                heroCombatant.playMotion(CombatantMotion.ITEM)
                playAnimationAtFeetOf(heroCombatant, buffAnimation)
            },
            Actions.delay(buffAnimation.durationInSeconds),
            Actions.run {
                heroCombatant.playMotion(CombatantMotion.WAIT)
                showFloatingStatChange(statChange, offsetX = 0f)
            },
            createWaitForNumber(numberDelay = 0f)
        )
    }

}
