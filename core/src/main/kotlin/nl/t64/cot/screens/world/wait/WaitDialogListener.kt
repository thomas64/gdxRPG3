package nl.t64.cot.screens.world.wait

import com.badlogic.gdx.Input
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.InputListener
import nl.t64.cot.constants.Constant


internal class WaitDialogListener(
    private val pressStep: (WaitStep) -> Unit,
    private val releaseStep: (WaitStep) -> Unit,
    private val confirm: () -> Unit,
    private val cancel: () -> Unit
) : InputListener() {

    override fun keyDown(event: InputEvent, keycode: Int): Boolean {
        when (keycode) {
            Constant.KEYCODE_BOTTOM,
            Input.Keys.ENTER,
            Input.Keys.SPACE,
            Input.Keys.A -> confirm.invoke()
            Constant.KEYCODE_RIGHT,
            Input.Keys.ESCAPE,
            Input.Keys.W -> cancel.invoke()
            else -> keycode.toWaitStep()?.let { pressStep.invoke(it) }
        }
        return true
    }

    override fun keyUp(event: InputEvent, keycode: Int): Boolean {
        keycode.toWaitStep()?.let { releaseStep.invoke(it) }
        return true
    }

    private fun Int.toWaitStep(): WaitStep? {
        return when (this) {
            Input.Keys.UP -> WaitStep.HOUR_LATER
            Input.Keys.DOWN -> WaitStep.HOUR_EARLIER
            Input.Keys.RIGHT -> WaitStep.MINUTE_LATER
            Input.Keys.LEFT -> WaitStep.MINUTE_EARLIER
            else -> null
        }
    }

}
