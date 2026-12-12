package nl.t64.cot.screens.battle.menu.listeners

import com.badlogic.gdx.Input
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.InputListener
import nl.t64.cot.constants.Constant


class SelectMoveListener(
    private val moveLeft: () -> Unit,
    private val moveRight: () -> Unit,
    private val confirm: () -> Unit,
    private val back: () -> Unit,
    private val showInventory: () -> Unit,
    private val showHelp: () -> Unit
) : InputListener() {

    override fun keyDown(event: InputEvent, keycode: Int): Boolean {
        if (event.isDialogOpen()) return true

        when (keycode) {
            Input.Keys.LEFT -> moveLeft.invoke()
            Input.Keys.RIGHT -> moveRight.invoke()
            Constant.KEYCODE_BOTTOM, Input.Keys.ENTER, Input.Keys.A -> confirm.invoke()
            Constant.KEYCODE_RIGHT, Input.Keys.ESCAPE -> handleEscape(back)
            Constant.KEYCODE_TOP, Input.Keys.I -> showInventory.invoke()
            Constant.KEYCODE_L3, Input.Keys.T -> showHelp.invoke()
        }
        return true
    }

}
