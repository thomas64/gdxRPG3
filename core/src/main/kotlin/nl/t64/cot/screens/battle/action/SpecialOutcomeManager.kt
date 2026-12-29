package nl.t64.cot.screens.battle.action

import com.badlogic.gdx.scenes.scene2d.Stage
import nl.t64.cot.components.battle.*
import nl.t64.cot.components.party.abilities.AbilityItemId
import nl.t64.cot.screens.battle.BattleState
import nl.t64.cot.screens.battle.scene.*


class SpecialOutcomeManager(
    private val stage: Stage,
    private val turnManager: TurnManager,
    private val battleState: BattleState
) {

    fun specialConfirmed(specialAction: SpecialAction) {
        val specialData: AttackData = specialAction.handle().single()
        battleState.isDelayingTurn = true
        when (specialData.ability) {
            AbilityItemId.GUARD -> playGuardScene(specialData)
            AbilityItemId.PERFORM_BEAUTY,
            AbilityItemId.PERFORM_CHAOS,
            AbilityItemId.LULLABY -> playPerformScene(turnManager.getParticipant(specialData.attacker))
            AbilityItemId.BRILLIANCE,
            AbilityItemId.FINESSE,
            AbilityItemId.MIGHT,
            AbilityItemId.HASTE,
            AbilityItemId.RESISTANCE -> playBuffScene(specialData, BattleSceneAnimationId.BUFF)
            AbilityItemId.STUPIDITY,
            AbilityItemId.CLUMSINESS,
            AbilityItemId.DEBILITATION,
            AbilityItemId.SLUGGISHNESS -> playDebuffScene(specialData)
            AbilityItemId.LAY_ON_HANDS,
            AbilityItemId.HEAL_WITH_HERBS -> playHealScene(specialData)
            AbilityItemId.MAGIC_SHIELD -> playMagicShieldScene(specialData)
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

    private fun playMagicShieldScene(specialData: AttackData) {
        if (specialData.attacker == specialData.target) {
            playBuffOnSelfScene(specialData, BattleSceneAnimationId.MAGIC_SHIELD)
        } else {
            playBuffScene(specialData, BattleSceneAnimationId.MAGIC_SHIELD)
        }
    }

    private fun playBuffOnSelfScene(specialData: AttackData, animationId: BattleSceneAnimationId) {
        val hero: Character = turnManager.getParticipant(specialData.attacker).character
        val scene = BuffOnSelfScene(hero, animationId)
        scene.play(stage, specialData.statChange!!) {
            scene.close {
                battleState.isDelayingTurn = false
            }
        }
    }

    private fun playBuffScene(specialData: AttackData, animationId: BattleSceneAnimationId) {
        val hero: Character = turnManager.getParticipant(specialData.attacker).character
        val ally: Character = turnManager.getParticipant(specialData.target).character
        val scene = BuffScene(hero, ally, animationId)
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

}
