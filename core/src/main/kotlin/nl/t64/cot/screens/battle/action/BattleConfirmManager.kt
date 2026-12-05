package nl.t64.cot.screens.battle.action

import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.ui.Table
import nl.t64.cot.Utils
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.audio.stopSe
import nl.t64.cot.components.battle.*
import nl.t64.cot.screens.battle.BattleState
import nl.t64.cot.screens.battle.effects.FadeEffect
import nl.t64.cot.screens.battle.scene.EndTurnScene
import nl.t64.cot.screens.battle.scene.PotionScene
import nl.t64.cot.screens.battle.scene.PushOnScene
import nl.t64.cot.screens.battle.scene.RestScene
import nl.t64.cot.screens.dialog.MessageDialog


private const val FLEE_DELAY = 0.5f
private const val FLEE_FADE_DURATION = 1f
private const val TURN_SWITCH_DELAY = 0.5f

class BattleConfirmManager(
    private val stage: Stage,
    private val turnManager: TurnManager,
    private val battleFieldTable: () -> Table,
    private val currentParticipant: () -> Participant,
    private val battleState: BattleState
) {

    fun potionConfirmed(potionAction: PotionAction, onFinished: () -> Unit = {}) {
        val statChanges: List<StatChange> = potionAction.handle()
        battleState.isDelayingTurn = true
        val scene = PotionScene(currentParticipant.invoke().character)
        scene.play(stage, statChanges) {
            scene.close {
                battleState.isDelayingTurn = false
                onFinished.invoke()
            }
        }
    }

    fun weaponConfirmed(weaponAction: WeaponAction) {
        weaponAction.handle()
        stopSe(AudioEvent.SE_MENU_CONFIRM)
        playSe(AudioEvent.SE_EQUIP)
    }

    fun fleeConfirmed(fleeAction: FleeAction, onFled: () -> Unit) {
        val (isSuccess, message) = fleeAction.handle()
        battleState.isDelayingTurn = true

        if (isSuccess) {
            Utils.runWithDelay(FLEE_DELAY) {
                fadeOutFledHero(onFled)
            }
            return
        }

        val messageDialog = MessageDialog(message)
        messageDialog.setActionAfterHide {
            battleState.isDelayingTurn = false
        }
        Utils.runWithDelay(0.5f) {
            messageDialog.show(stage, AudioEvent.SE_CONVERSATION_NEXT)
        }
    }

    fun swapConfirmed(swapAction: SwapAction) {
        swapAction.handle()
    }

    fun delayTurnConfirmed(turnsToWait: Int) {
        battleState.isDelayingTurn = true
        Utils.runWithDelay(0.75f) {
            turnManager.delayTurn(turnsToWait)
            battleState.isDelayingTurn = false
        }
    }

    fun pushOnConfirmed(pushOnAction: PushOnAction) {
        val statChange: StatChange = pushOnAction.handle()
        battleState.isDelayingTurn = true
        val scene = PushOnScene(currentParticipant.invoke().character)
        scene.play(stage, statChange) {
            scene.close {
                battleState.isDelayingTurn = false
            }
        }
    }

    fun restConfirmed(restAction: RestAction) {
        val statChange: StatChange = restAction.handle()
        battleState.isDelayingTurn = true
        val scene = RestScene(currentParticipant.invoke().character)
        scene.play(stage, statChange) {
            scene.close {
                switchTurnAfterDelay()
            }
        }
    }

    fun endTurn() {
        val carriedOverAp: StatChange? = EndTurnAction(currentParticipant.invoke()).handle()
        battleState.isDelayingTurn = true
        if (carriedOverAp == null) {
            switchTurnAfterDelay()
        } else {
            val scene = EndTurnScene(currentParticipant.invoke().character)
            scene.play(stage, carriedOverAp) {
                scene.close {
                    switchTurnAfterDelay()
                }
            }
        }
    }

    private fun fadeOutFledHero(onFled: () -> Unit) {
        playSe(AudioEvent.SE_FLEE)
        FadeEffect(battleFieldTable.invoke(),
                   currentParticipant.invoke().character.name,
                   FLEE_FADE_DURATION)
            .start()
        onFled.invoke()
        Utils.runWithDelay(FLEE_FADE_DURATION) {
            battleState.isDelayingTurn = false
        }
    }

    private fun switchTurnAfterDelay() {
        Utils.runWithDelay(TURN_SWITCH_DELAY) {
            turnManager.setNextTurn()
            battleState.isDelayingTurn = false
        }
    }

}
