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
private const val DEBUFF_ANIMATION_SCALE = 1f

class DebuffScene(
    heroCharacter: Character,
    enemyCharacter: Character
) : BattleSceneWithEnemy(heroCharacter, enemyCharacter) {

    private val debuffAnimation: BattleSceneAnimation = BattleSceneAnimationDatabase.getAnimation(BattleSceneAnimationId.DEBUFF)

    fun play(stage: Stage, statChange: StatChange, onFinished: () -> Unit) {
        fadeInAndPlay(stage, createDebuff(statChange), onFinished)
    }

    private fun createDebuff(statChange: StatChange): Action {
        return Actions.sequence(
            Actions.run { heroCombatant.playMotion(CombatantMotion.SPELL) },
            Actions.delay(CAST_MOMENT),
            Actions.run {
                playSe(AudioEvent.SE_CAST_DEBUFF)
                playAnimationAtFeetOfEnemy()
            },
            Actions.parallel(Actions.delay(CAST_HOLD_DURATION, createHeroWait()),
                             Actions.delay(debuffAnimation.durationInSeconds)),
            Actions.run { showNumberRisingFrom(enemyCombatant, createStatChangeNumber(statChange)) },
            createWaitForNumber(numberDelay = 0f)
        )
    }

    private fun playAnimationAtFeetOfEnemy() {
        val animation = BattleSceneAnimationActor(debuffAnimation,
                                                  DEBUFF_ANIMATION_SCALE,
                                                  isAttackFromRight = false,
                                                  enemyCombatant::flash)
        animation.setPosition(enemyCombatant.centerX, enemyCombatant.y)
        addActor(animation)
    }

}
