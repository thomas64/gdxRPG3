package nl.t64.cot.screens.questlog

import com.badlogic.gdx.Input
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.InputListener
import nl.t64.cot.constants.Constant


internal class KillLogScreenListener(
    private val closeScreenFunction: () -> Unit,
    private val inventoryScreenFunction: () -> Unit,
    private val questLogScreenFunction: () -> Unit,
    private val scrollUpFunction: () -> Unit,
    private val scrollDownFunction: () -> Unit,
    private val cheatAddKillsFunction: () -> Unit,
    private val cheatRemoveKillsFunction: () -> Unit
) : InputListener() {

    override fun keyDown(event: InputEvent, keycode: Int): Boolean {
        when (keycode) {
            Constant.KEYCODE_RIGHT, Input.Keys.L, Input.Keys.ESCAPE -> closeScreenFunction.invoke()
            Constant.KEYCODE_TOP, Input.Keys.I -> inventoryScreenFunction.invoke()
            Constant.KEYCODE_LEFT, Input.Keys.K -> questLogScreenFunction.invoke()
            Constant.KEYCODE_L1, Input.Keys.UP -> scrollUpFunction.invoke()
            Constant.KEYCODE_R1, Input.Keys.DOWN -> scrollDownFunction.invoke()
            Input.Keys.NUM_0 -> cheatAddKillsFunction.invoke()
            Input.Keys.NUM_9 -> cheatRemoveKillsFunction.invoke()
        }
        return true
    }

}
