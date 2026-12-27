package nl.t64.cot.screens.battle.action

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.ui.Table
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.components.battle.*
import nl.t64.cot.components.party.abilities.AbilityItemId
import nl.t64.cot.screens.battle.BattleState
import nl.t64.cot.screens.battle.effects.BlinkEffect
import nl.t64.cot.screens.battle.effects.FloatingNumberEffect
import nl.t64.cot.screens.battle.scene.*


private const val DEFAULT_FLOATING_NUMBER_DELAY = 1.2f

class SpecialOutcomeManager(
    private val stage: Stage,
    private val turnManager: TurnManager,
    private val battleFieldTable: () -> Table,
    private val battleState: BattleState
) {

    fun specialConfirmed(specialAction: SpecialAction) {
        val specialData: AttackData = specialAction.handle().single()
        battleState.isDelayingTurn = true
        when (specialData.ability) {
            AbilityItemId.GUARD -> playGuardScene(specialData)
            AbilityItemId.PERFORM_BEAUTY,
            AbilityItemId.PERFORM_CHAOS -> playPerformScene(turnManager.getParticipant(specialData.attacker))
            AbilityItemId.BRILLIANCE,
            AbilityItemId.FINESSE,
            AbilityItemId.MIGHT,
            AbilityItemId.HASTE,
            AbilityItemId.RESISTANCE -> playBuffScene(specialData)
            AbilityItemId.STUPIDITY,
            AbilityItemId.CLUMSINESS,
            AbilityItemId.DEBILITATION,
            AbilityItemId.SLUGGISHNESS -> playDebuffScene(specialData)
            AbilityItemId.LAY_ON_HANDS,
            AbilityItemId.HEAL_WITH_HERBS -> playHealScene(specialData)
            AbilityItemId.MAGIC_SHIELD -> showMagicShieldOnBattleField(specialData)
            else -> throw IllegalArgumentException("SpecialOutcomeManager does not support ${specialData.ability}.")
        }
    }

    fun playPerformScene(performer: Participant) {
        val scene = PerformScene(performer.character)
        scene.play(stage, performer.performingType!!) {
            scene.close {
                battleState.isDelayingTurn = false
            }
        }
    }

    private fun playGuardScene(specialData: AttackData) {
        val hero: Character = turnManager.getParticipant(specialData.attacker).character
        val scene = GuardScene(hero)
        scene.play(stage, specialData.statChange!!) {
            scene.close {
                battleState.isDelayingTurn = false
            }
        }
    }

    private fun playBuffScene(specialData: AttackData) {
        val hero: Character = turnManager.getParticipant(specialData.attacker).character
        val ally: Character = turnManager.getParticipant(specialData.target).character
        val scene = BuffScene(hero, ally)
        scene.play(stage, specialData.statChange!!) {
            scene.close {
                battleState.isDelayingTurn = false
            }
        }
    }

    private fun playDebuffScene(specialData: AttackData) {
        val hero: Character = turnManager.getParticipant(specialData.attacker).character
        val enemy: Character = turnManager.getParticipant(specialData.target).character
        val scene = DebuffScene(hero, enemy)
        scene.play(stage, specialData.statChange!!) {
            scene.close {
                battleState.isDelayingTurn = false
            }
        }
    }

    private fun playHealScene(specialData: AttackData) {
        val hero: Character = turnManager.getParticipant(specialData.attacker).character
        val ally: Character = turnManager.getParticipant(specialData.target).character
        val scene = HealScene(hero, ally)
        scene.play(stage, specialData.statChange!!) {
            scene.close {
                battleState.isDelayingTurn = false
            }
        }
    }

    private fun showMagicShieldOnBattleField(specialData: AttackData) {
        val shield: StatChange = specialData.statChange!!
        BattleSpeed.runWithDelay(0.5f) {
            FloatingNumberEffect(battleFieldTable.invoke(), specialData.target, "${shield.amount} ${shield.affects}", shield.color).floatDown()
            BlinkEffect(battleFieldTable.invoke(), specialData.target, Color.CYAN).start()
            playSe(AudioEvent.SE_CAST_BUFF)
            BattleSpeed.runWithDelay(DEFAULT_FLOATING_NUMBER_DELAY) {
                battleState.isDelayingTurn = false
            }
        }
    }

}
