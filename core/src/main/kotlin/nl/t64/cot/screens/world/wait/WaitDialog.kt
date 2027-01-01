package nl.t64.cot.screens.world.wait

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.ui.Dialog
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle
import nl.t64.cot.Utils
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.components.time.END_OF_DAY
import nl.t64.cot.components.time.WaitTime
import nl.t64.cot.screens.FontProvider
import nl.t64.cot.screens.world.ui.ClockFace
import java.time.LocalTime


private const val TITLE = "Wait until:"
private const val LEGEND = "[Up / Down] Hours      [Left / Right] Minutes"

private const val DIALOG_WIDTH = 640f
private const val DIALOG_HEIGHT = 520f
private const val DIALOG_PAD = 40f
private const val TEXT_PAD = 10f
private const val CLOCK_SIZE = 260f

private val INK: Color = Color.valueOf("3B2414")

internal class WaitDialog(
    private val waitUntil: (LocalTime) -> Unit,
    private val stopWaiting: () -> Unit
) {
    private val stage = Stage()
    private val clockFace = ClockFace(CLOCK_SIZE, INK, hasNumbers = true, highlightedTime = END_OF_DAY)
    private val largeTextStyle = LabelStyle(FontProvider.spectralExtraBold28, Color.BLACK)
    private val timeLabel = Label("", largeTextStyle)
    private val stepRepeater = WaitStepRepeater { takeStep(it) }
    private val dialog: Dialog = createDialog()
    private lateinit var waitTime: WaitTime

    fun dispose() {
        stage.dispose()
        clockFace.dispose()
    }

    fun show(currentTime: LocalTime) {
        waitTime = WaitTime(currentTime)
        showChosenTime()
        playSe(AudioEvent.SE_CONVERSATION_NEXT)
        dialog.show(stage)
        setInputToStage()
    }

    fun update(dt: Float) {
        stepRepeater.update(dt)
        stage.act(dt)
        stage.draw()
    }

    private fun setInputToStage() {
        Gdx.input.inputProcessor = stage
        Utils.setGamepadInputProcessor(stage)
    }

    private fun createDialog(): Dialog {
        return Utils.createParchmentDialog(FontProvider.inconsolata24).apply {
            pad(DIALOG_PAD)
            background.minWidth = DIALOG_WIDTH
            background.minHeight = DIALOG_HEIGHT
            contentTable.add(Label(TITLE, largeTextStyle)).pad(TEXT_PAD).row()
            contentTable.add(clockFace).size(CLOCK_SIZE).row()
            contentTable.add(timeLabel).pad(TEXT_PAD)
            buttonTable.add(Label(LEGEND, LabelStyle(FontProvider.default, Color.BLACK)))
            addListener(createListener())
        }
    }

    private fun createListener(): WaitDialogListener {
        return WaitDialogListener({ pressStep(it) },
                                  { stepRepeater.release(it) },
                                  { confirm() },
                                  { cancel() })
    }

    private fun pressStep(step: WaitStep) {
        if (waitTime.canShift(step.minutes)) {
            playSe(AudioEvent.SE_CONVERSATION_CURSOR)
        }
        stepRepeater.press(step)
    }

    private fun takeStep(step: WaitStep) {
        if (waitTime.canShift(step.minutes)) {
            waitTime.shift(step.minutes)
            showChosenTime()
        } else {
            playSe(AudioEvent.SE_MENU_ERROR)
            stepRepeater.stop()
        }
    }

    private fun showChosenTime() {
        clockFace.showTime(waitTime.chosenTime)
        timeLabel.setText(waitTime.chosenTime.toString())
    }

    private fun confirm() {
        if (waitTime.isInFuture) {
            playSe(AudioEvent.SE_MENU_CONFIRM)
            hide()
            waitUntil.invoke(waitTime.chosenTime)
        } else {
            playSe(AudioEvent.SE_MENU_ERROR)
        }
    }

    private fun cancel() {
        playSe(AudioEvent.SE_MENU_BACK)
        hide()
        stopWaiting.invoke()
    }

    private fun hide() {
        stepRepeater.stop()
        dialog.hide()
    }

}
