package nl.t64.cot.screens.dialog

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.ui.Dialog
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.ui.TextButton.TextButtonStyle
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.Null
import nl.t64.cot.Utils
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.audio.stopAllSe
import nl.t64.cot.constants.Constant
import nl.t64.cot.screens.FontProvider
import nl.t64.cot.screens.menu.ListenerKeyCancel
import nl.t64.cot.screens.menu.ListenerKeyHorizontal
import nl.t64.cot.toDrawable


private const val DIALOG_YES = "Yes"
private const val DIALOG_NO = "No"

private const val DIALOG_INIT_HEIGHT = 150L
private const val DIALOG_PAD_TOP = 20f
private const val DIALOG_PAD_BOTTOM = 40f
private const val BUTTON_SPACE_RIGHT = 100f
private const val BUTTON_WIDTH = 130f
private const val BUTTONS_PAD_TOP = 15f

private const val NUMBER_OF_ITEMS = 2
private const val EXIT_INDEX = 1

class QuestionDialog(
    private val message: String,
    private val yesFunction: () -> Unit
) {
    private val font: BitmapFont = FontProvider.inconsolata24
    private val label: Label = createLabel()
    private val dialog: Dialog = createDialog()
    private var selectedIndex = 0
    @Null
    private var actionAfterNo: (() -> Unit)? = null


    fun setActionAfterNo(actionAfterNo: () -> Unit) {
        this.actionAfterNo = actionAfterNo
    }

    fun show(stage: Stage, event: AudioEvent, startIndex: Int = EXIT_INDEX, confirmDelay: Float = 0f) {
        playSe(event)
        show(stage, startIndex, confirmDelay)
    }

    fun show(stage: Stage, startIndex: Int = EXIT_INDEX, confirmDelay: Float = 0f) {
        dialog.show(stage)
        updateIndex(startIndex)
        applyListeners(startIndex)
        Utils.runWithDelay(confirmDelay) { applyConfirmListener() }
    }

    private fun updateIndex(newIndex: Int) {
        selectedIndex = newIndex
        setAllTextButtonsToBlack()
        setCurrentTextButtonToRed()
    }

    private fun selectDialogItem() {
        dialog.clearListeners()
        when (selectedIndex) {
            0 -> processYesButton()
            1 -> processNoButton()
            else -> throw IllegalArgumentException("SelectedIndex not found.")
        }
    }

    private fun processYesButton() {
        dialog.hide()
        yesFunction.invoke()
    }

    private fun processNoButton() {
        stopAllSe()
        playSe(AudioEvent.SE_MENU_BACK)
        dialog.hide()
        actionAfterNo?.invoke()
        actionAfterNo = null
    }

    private fun setAllTextButtonsToBlack() {
        dialog.buttonTable.children.forEach {
            it as TextButton
            it.style.fontColor = Color.BLACK
            it.label.style.background = Color.CLEAR.toDrawable()
        }
    }

    private fun setCurrentTextButtonToRed() {
        val content = dialog.buttonTable.getChild(selectedIndex) as TextButton
        content.style.fontColor = Constant.DARK_RED
        content.label.style.background = Utils.createFullBorderBlack()
    }

    private fun applyListeners(startIndex: Int) {
        val listenerKeyHorizontal = ListenerKeyHorizontal({ updateIndex(it) }, NUMBER_OF_ITEMS)
        listenerKeyHorizontal.updateSelectedIndex(startIndex)
        val listenerKeyCancel = ListenerKeyCancel({ updateIndex(it) }, { selectDialogItem() }, EXIT_INDEX)
        dialog.addListener(listenerKeyHorizontal)
        dialog.addListener(listenerKeyCancel)
    }

    private fun applyConfirmListener() {
        val listenerKeyConfirm = ListenerKeyConfirm { selectDialogItem() }
        dialog.addListener(listenerKeyConfirm)
    }

    private fun createLabel(): Label {
        return Label("[BLACK]$message", LabelStyle(font, null)).apply {
            setAlignment(Align.center)
        }
    }

    private fun createDialog(): Dialog {
        val buttons = createButtons()
        val content: Table = Table().apply { add(label) }
        return Utils.createParchmentDialog(font).apply {
            padTop(DIALOG_PAD_TOP)
            padBottom(DIALOG_PAD_BOTTOM)
            contentTable.defaults().width(content.prefWidth + BUTTON_SPACE_RIGHT)
            background.minHeight = calculateDialogHeight()
            contentTable.add(content)
            buttonTable.add(buttons.first).width(BUTTON_WIDTH)
            buttonTable.add(buttons.second).width(BUTTON_WIDTH)
            buttonTable.padTop(BUTTONS_PAD_TOP)
        }
    }

    private fun calculateDialogHeight(): Float {
        val fontSize: Int = font.data.name.takeLast(2).toInt()
        return (message.lines().count() * fontSize + DIALOG_INIT_HEIGHT).toFloat()
    }

    private fun createButtons(): Pair<TextButton, TextButton> {
        val buttonStyle = TextButtonStyle()
        buttonStyle.font = font
        buttonStyle.fontColor = Color.BLACK

        val yesButton = TextButton(DIALOG_YES, TextButtonStyle(buttonStyle))
        val noButton = TextButton(DIALOG_NO, TextButtonStyle(buttonStyle))
        return Pair(yesButton, noButton)
    }

}
