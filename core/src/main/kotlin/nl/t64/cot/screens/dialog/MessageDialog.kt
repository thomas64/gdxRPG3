package nl.t64.cot.screens.dialog

import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.ui.Dialog
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle
import com.badlogic.gdx.scenes.scene2d.ui.Widget
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.Null
import com.github.tommyettinger.textra.TypingLabel
import nl.t64.cot.Utils
import nl.t64.cot.Utils.preferenceManager
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.screens.FontProvider


private const val DIALOG_INIT_HEIGHT = 100L
private const val DIALOG_PAD = 60f

private const val INPUT_DELAY = 0.5f

class MessageDialog private constructor(
    message: String,
    private val label: Widget
) {
    private val font: BitmapFont = FontProvider.inconsolata24
    private val fontSize: Int = font.data.name.takeLast(2).toInt()
    private val dialogHeight: Float = (message.lines().count() * fontSize + DIALOG_INIT_HEIGHT).toFloat()
    private val dialog: Dialog = createDialog()

    @Null
    private var actionAfterHide: (() -> Unit)? = null
    private var playClosingSound: Boolean = true

    constructor(message: String) : this(message, createLabel(message))

    fun setActionAfterHide(actionAfterHide: () -> Unit) {
        this.actionAfterHide = actionAfterHide
    }

    fun disableClosingSound() {
        playClosingSound = false
    }

    fun show(stage: Stage, event: AudioEvent? = null, confirmDelay: Float = 0f) {
        event?.let { playSe(it) }
        // when shown during stage.act(), the dialog is drawn once before its fade-in has started.
        dialog.color.a = 0f
        dialog.show(stage)
        if (preferenceManager.isDebugModeOn) {
            applyListeners()
        } else {
            Utils.runWithDelay(confirmDelay) { applyListeners() }
        }
    }

    fun setLeftAlignment() {
        when (label) {
            is Label -> label.setAlignment(Align.left)
            is TypingLabel -> label.alignment = Align.left
        }
    }

    fun setWidthToMinimum() {
        dialog.background.minWidth = 0f // now it will be as wide as the padding left and right
    }

    private fun createDialog(): Dialog {
        return Utils.createParchmentDialog(font).apply {
            padLeft(DIALOG_PAD)
            padRight(DIALOG_PAD)
            background.minHeight = dialogHeight
            contentTable.add(label)
        }
    }

    private fun applyListeners() {
        Utils.runWithDelay(INPUT_DELAY) {
            dialog.addListener(MessageDialogListener { hide() })
        }
    }

    private fun hide() {
        dialog.clearListeners()
        if (playClosingSound) {
            playSe(AudioEvent.SE_CONVERSATION_NEXT)
        }
        dialog.hide()
        actionAfterHide?.invoke()
        actionAfterHide = null
    }

    companion object {
        /**
         * Only for text without key hints like `[A]`, see [createLabelWithTextEffects].
         */
        fun withTextEffects(message: String): MessageDialog {
            return MessageDialog(message, createLabelWithTextEffects(message, Align.center))
        }

        private fun createLabel(message: String): Label {
            return Label("[BLACK]$message", LabelStyle(FontProvider.inconsolata24, null)).apply {
                setAlignment(Align.center)
            }
        }
    }

}
