package nl.t64.cot.screens.battle.scene

import com.badlogic.gdx.scenes.scene2d.Action
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.actions.Actions
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.components.battle.Character
import nl.t64.cot.components.battle.StatChange


private const val CAST_MOMENT = HERO_TIME_UNTIL_LAST_FRAME
private const val HEAL_MOMENT = HERO_TIME_UNTIL_LAST_FRAME
private const val HEAL_HOLD_DURATION = 0.5f

class HealScene(
    heroCharacter: Character,
    allyCharacter: Character
) : BattleSceneWithAlly(heroCharacter, allyCharacter) {

    fun play(stage: Stage, statChange: StatChange, onFinished: () -> Unit) {
        fadeInAndPlay(stage, createHeal(statChange), onFinished)
    }

    private fun createHeal(statChange: StatChange): Action {
        return Actions.sequence(
            Actions.run { heroCombatant.playMotion(CombatantMotion.SPELL) },
            Actions.delay(CAST_MOMENT),
            Actions.run { allyCombatant.playMotion(CombatantMotion.ITEM) },
            Actions.delay(HEAL_MOMENT),
            Actions.run {
                playSe(AudioEvent.SE_POTION)
                showNumberSinkingOnto(allyCombatant, createStatChangeNumber(statChange), offsetX = 0f)
            },
            Actions.parallel(Actions.delay(HEAL_HOLD_DURATION, createHeroAndAllyWait()),
                             createWaitForNumber(numberDelay = 0f))
        )
    }

    private fun createHeroAndAllyWait(): Action {
        return Actions.run {
            heroCombatant.playMotion(CombatantMotion.WAIT)
            allyCombatant.playMotion(CombatantMotion.WAIT)
        }
    }

}
