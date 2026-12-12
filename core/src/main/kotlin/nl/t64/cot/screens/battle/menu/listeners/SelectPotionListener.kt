package nl.t64.cot.screens.battle.menu.listeners

import com.badlogic.gdx.Input
import com.badlogic.gdx.scenes.scene2d.InputEvent
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.components.party.inventory.BattlePotionItem
import nl.t64.cot.constants.Constant


class SelectPotionListener(
    private val potion: (BattlePotionItem) -> Unit,
    private val back: () -> Unit,
    private val showInventory: () -> Unit,
    private val showHelp: () -> Unit
) : BattleMenuListener() {

    override fun keyDownInMenu(event: InputEvent, keycode: Int) {
        when (keycode) {
            Input.Keys.UP -> playSe(AudioEvent.SE_MENU_CURSOR)
            Input.Keys.DOWN -> playSe(AudioEvent.SE_MENU_CURSOR)
            Constant.KEYCODE_BOTTOM, Input.Keys.ENTER, Input.Keys.A -> event.handleEnter()
            Constant.KEYCODE_RIGHT, Input.Keys.ESCAPE -> handleEscape(back)
            Constant.KEYCODE_TOP, Input.Keys.I -> showInventory.invoke()
            Constant.KEYCODE_L3, Input.Keys.T -> showHelp.invoke()
        }
    }

    private fun InputEvent.handleEnter() {
        val selected: BattlePotionItem = getSelected() ?: return
        when {
            selected.name == "Back" -> handleEscape(back)
            else -> potion.invoke(selected)
        }
    }

}
