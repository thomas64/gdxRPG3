package nl.t64.cot.screens.dialog

import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.utils.Align
import com.github.tommyettinger.textra.TypingLabel


private const val FONT_SIZE = 24
private const val DIALOG_INIT_HEIGHT = 150L

class TwoColumnsQuestionDialog(
    message: Triple<String, String, String>,
    yesFunction: () -> Unit
) : BaseQuestionDialog(
    dialogHeight = message.toDialogHeight(),
    content = message.toDialogTable(),
    yesFunction = yesFunction
) {

    init {
        if (message.second.isBlank()) {
            // see the three padding lines from QuestionDialog.kt
                                                // padTop(20f) from below
            dialog.contentTable.padLeft(5f)     // + 15f from below = padTop(20f)
            dialog.contentTable.padRight(20f)   // padRight(20f)
            dialog.background.minWidth = 0f
        } else {
            val label1 = dialog.contentTable.findActor("label1") as TypingLabel
            (label1.parent as Table).getCell(label1).padRight(6f)
        }
    }

}

private fun Triple<String, String, String>.toDialogHeight(): Float {
    val firstLinesCount: Int = this.first.lines().count() * FONT_SIZE
    val thirdLinesCount: Int = this.third.lines().count() * FONT_SIZE
    return (firstLinesCount + thirdLinesCount + DIALOG_INIT_HEIGHT).toFloat()
}

private fun Triple<String, String, String>.toDialogTable(): Table {
    val label1: TypingLabel = createLabelWithTextEffects(this.first, Align.left)
    val label2: TypingLabel = createLabelWithTextEffects(this.second, Align.left)
    val label3: TypingLabel = createLabelWithTextEffects(this.third, Align.center)

    label1.name = "label1"
    val hasSecondColumn: Boolean = this.second.isNotBlank()

    return Table().apply {
        padTop(20f)
        padLeft(15f)
        if (hasSecondColumn) {
            add(label1).top()
            add(label2).top().row()
        } else {
            add(label1).colspan(2).row()
        }
        add(label3).colspan(2).padTop(-10f)
    }
}
