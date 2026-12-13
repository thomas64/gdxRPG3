package nl.t64.cot.screens.battle.menu.listeners

import com.badlogic.gdx.Input
import com.badlogic.gdx.scenes.scene2d.InputEvent
import nl.t64.cot.constants.Constant
import nl.t64.cot.screens.battle.menu.BattleMenuOption


class SelectActionListener(
    private val cheatWinBattle: () -> Unit,
    private val pauseMenu: () -> Unit,
    private val showInventory: () -> Unit,
    private val showHelp: () -> Unit
) : BattleMenuListener() {

    override fun keyDownInMenu(event: InputEvent, keycode: Int) {
        when (keycode) {
            Constant.KEYCODE_START, Input.Keys.ESCAPE -> event.handlePause(pauseMenu)
            Input.Keys.UP -> event.selectPreviousNonGrayOption<BattleMenuOption>()
            Input.Keys.DOWN -> event.selectNextNonGrayOption<BattleMenuOption>()
            Constant.KEYCODE_RIGHT -> event.dontLoseFocusAfterEsc()
            Constant.KEYCODE_BOTTOM, Input.Keys.ENTER, Input.Keys.A -> event.handleEnter()
            Constant.KEYCODE_TOP, Input.Keys.I -> showInventory.invoke()
            Constant.KEYCODE_L3, Input.Keys.T -> showHelp.invoke()
            Input.Keys.W -> handleCheatWin(cheatWinBattle)
        }
    }

    override fun keyDownWhileDialogOpen(event: InputEvent, keycode: Int) {
        event.possibleSelectNonGrayOption<BattleMenuOption>(keycode)
    }

    private fun InputEvent.handleEnter() {
        getSelected<BattleMenuOption>()?.select()
    }

}
