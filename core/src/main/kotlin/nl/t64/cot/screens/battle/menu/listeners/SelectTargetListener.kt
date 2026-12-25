package nl.t64.cot.screens.battle.menu.listeners

import com.badlogic.gdx.Input
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.InputListener
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.components.battle.Participant
import nl.t64.cot.components.party.abilities.BattleAbilityItem
import nl.t64.cot.constants.Constant
import nl.t64.cot.screens.battle.TargetSelection


class SelectTargetListener(
    private val targetSelection: TargetSelection,
    private val confirm: (BattleAbilityItem, Participant) -> Unit,
    private val back: () -> Unit,
    private val showInventory: () -> Unit,
    private val showHelp: () -> Unit
) : InputListener() {
    private lateinit var selectedAttack: BattleAbilityItem

    override fun keyDown(event: InputEvent, keycode: Int): Boolean {
        if (event.isDialogOpen()) return true

        when (keycode) {
            Input.Keys.LEFT -> selectLeft()
            Input.Keys.RIGHT -> selectRight()
            Constant.KEYCODE_BOTTOM, Input.Keys.ENTER, Input.Keys.A -> confirm.invoke(selectedAttack, targetSelection.selectedTarget)
            Constant.KEYCODE_RIGHT, Input.Keys.ESCAPE -> handleEscape(back)
            Constant.KEYCODE_TOP, Input.Keys.I -> showInventory.invoke()
            Constant.KEYCODE_L3, Input.Keys.T -> showHelp.invoke()
        }
        return true
    }

    fun setSelectedAttack(attack: BattleAbilityItem) {
        selectedAttack = attack
    }

    private fun selectLeft() {
        playSe(AudioEvent.SE_MENU_CURSOR)
        targetSelection.selectLeft()
    }

    private fun selectRight() {
        playSe(AudioEvent.SE_MENU_CURSOR)
        targetSelection.selectRight()
    }

}
