package nl.t64.cot.screens.battle.menu

import com.badlogic.gdx.scenes.scene2d.ui.Dialog
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.utils.Align
import nl.t64.cot.Utils
import nl.t64.cot.screens.dialog.createLabelWithTextEffects


private const val HORIZONTAL_PADDING: Float = 60f
private const val VERTICAL_PADDING: Float = 30f

class AbilityPreviewPanel(message: String) : Table() {

    init {
        background = Utils.createParchment().apply {
            minWidth = 0f
            minHeight = 0f
        }
        pad(VERTICAL_PADDING, HORIZONTAL_PADDING, VERTICAL_PADDING, HORIZONTAL_PADDING)
        add(createLabelWithTextEffects(message.trimEnd(), Align.left))
        pack()
    }

    override fun act(delta: Float) {
        super.act(delta)
        stayBetweenHudAndDialogs()
    }

    private fun stayBetweenHudAndDialogs() {
        toFront()
        stage.actors.filterIsInstance<Dialog>().forEach { it.toFront() }
    }

}
