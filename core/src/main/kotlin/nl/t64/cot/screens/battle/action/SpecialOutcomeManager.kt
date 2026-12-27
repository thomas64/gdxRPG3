package nl.t64.cot.screens.battle.action

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.ui.Table
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.components.battle.*
import nl.t64.cot.components.party.CalcAttributeId
import nl.t64.cot.components.party.abilities.AbilityItemId
import nl.t64.cot.components.party.stats.StatItemId
import nl.t64.cot.screens.battle.BattleState
import nl.t64.cot.screens.battle.effects.BlinkEffect
import nl.t64.cot.screens.battle.effects.FloatingNumberEffect
import nl.t64.cot.screens.battle.scene.DebuffScene
import nl.t64.cot.screens.battle.scene.GuardScene
import nl.t64.cot.screens.battle.scene.PerformScene


private const val DEFAULT_FLOATING_NUMBER_DELAY = 1.2f
private val DEBUFF_COLOR = Color(0.75f, 0.3f, 1f, 1f)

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
            AbilityItemId.STUPIDITY -> playDebuffScene(specialData, StatItemId.INTELLIGENCE)
            AbilityItemId.CLUMSINESS -> playDebuffScene(specialData, StatItemId.DEXTERITY)
            AbilityItemId.DEBILITATION -> playDebuffScene(specialData, StatItemId.STRENGTH)
            AbilityItemId.SLUGGISHNESS -> playDebuffScene(specialData, StatItemId.SPEED)
            else -> showOnBattleField(specialData)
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
        val defenseBonus = StatChange(specialData.castMessage, CalcAttributeId.DEFENSE.title, Color.YELLOW)
        val scene = GuardScene(hero)
        scene.play(stage, defenseBonus) {
            scene.close {
                battleState.isDelayingTurn = false
            }
        }
    }

    private fun playDebuffScene(specialData: AttackData, reducedStat: StatItemId) {
        val hero: Character = turnManager.getParticipant(specialData.attacker).character
        val enemy: Character = turnManager.getParticipant(specialData.target).character
        val statReduction = StatChange(specialData.castMessage, reducedStat.title, DEBUFF_COLOR)
        val scene = DebuffScene(hero, enemy)
        scene.play(stage, statReduction) {
            scene.close {
                battleState.isDelayingTurn = false
            }
        }
    }

    private fun showOnBattleField(specialData: AttackData) {
        BattleSpeed.runWithDelay(0.5f) {
            when {
                specialData.isHeal -> {
                    FloatingNumberEffect(battleFieldTable.invoke(), specialData.target, specialData.castMessage, Color.GREEN).floatDown()
                    playSe(AudioEvent.SE_POTION)
                }
                specialData.castMessage.startsWith('+') -> {
                    FloatingNumberEffect(battleFieldTable.invoke(), specialData.target, specialData.castMessage, Color.YELLOW).floatDown()
                    BlinkEffect(battleFieldTable.invoke(), specialData.target, Color.CYAN).start()
                    playSe(AudioEvent.SE_CAST_BUFF)
                }
                else -> throw IllegalArgumentException("SpecialOutcomeManager does not support this special action.")
            }
            BattleSpeed.runWithDelay(DEFAULT_FLOATING_NUMBER_DELAY) {
                battleState.isDelayingTurn = false
            }
        }
    }

}
