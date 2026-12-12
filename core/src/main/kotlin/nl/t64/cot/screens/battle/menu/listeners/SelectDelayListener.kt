package nl.t64.cot.screens.battle.menu.listeners

import com.badlogic.gdx.Input
import com.badlogic.gdx.scenes.scene2d.InputEvent
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.constants.Constant
import nl.t64.cot.screens.battle.menu.BattleTurnItem


class SelectDelayListener(
    private val delayTurn: (Int) -> Unit,
    private val back: () -> Unit,
    private val showInventory: () -> Unit,
    private val showHelp: () -> Unit
) : BattleMenuListener() {

    override fun keyDownInMenu(event: InputEvent, keycode: Int) {
        when (keycode) {
            Input.Keys.UP -> playSe(AudioEvent.SE_MENU_CURSOR)
            Input.Keys.DOWN -> playSe(AudioEvent.SE_MENU_CURSOR)
            Constant.KEYCODE_BOTTOM, Input.Keys.ENTER, Input.Keys.A -> event.handleSelection()
            Constant.KEYCODE_RIGHT, Input.Keys.ESCAPE -> handleEscape(back)
            Constant.KEYCODE_TOP, Input.Keys.I -> showInventory.invoke()
            Constant.KEYCODE_L3, Input.Keys.T -> showHelp.invoke()
        }
    }

    private fun InputEvent.handleSelection() {
        val selectedParticipant: BattleTurnItem = getSelected() ?: return
        when (selectedParticipant.name) {
            "Back" -> handleEscape(back)
            else -> handleEnter {
                val turnsToWait: Int = getSelectedIndex() + 1
                delayTurn.invoke(turnsToWait)
            }
        }
    }

}
