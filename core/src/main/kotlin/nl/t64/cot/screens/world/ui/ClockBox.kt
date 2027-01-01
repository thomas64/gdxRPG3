package nl.t64.cot.screens.world.ui

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.actions.Actions
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle
import com.badlogic.gdx.utils.Align
import nl.t64.cot.Utils
import nl.t64.cot.Utils.audioManager
import nl.t64.cot.Utils.gameData
import nl.t64.cot.Utils.worldScreen
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.components.time.END_OF_DAY
import nl.t64.cot.screens.FontProvider


private const val CLOCK_SIZE = 176f
private const val CLOCK_RADIUS = STATUS_BOX_WIDTH / 2f
private const val CENTER_PAD_RIGHT = STATUS_BOX_PAD_RIGHT + CLOCK_RADIUS
private const val COUNTDOWN_Y = 30f
private const val COUNTDOWN_TEMPLATE = "00:00.00"
private const val COUNTDOWN_FADE_DURATION = 3f
private const val FIRST_CYCLE_WITH_COUNTDOWN = 4

private const val CALM_BLINK_DURATION = 1f
private const val HASTY_BLINK_DURATION = 0.25f
private const val HASTY_BLINK_SECONDS = 30f

internal class ClockBox {

    private val centerX: Float = Gdx.graphics.width - CENTER_PAD_RIGHT
    private val timeLabel: Label = createTimeLabel()
    private val countdownLabel: Label = createCountdownLabel()
    private val clockFace: ClockFace = createClockFace()
    private val clockBackground = ClockBackground(centerX, CLOCK_RADIUS - 1f)
    private val stage: Stage = Stage().apply {
        addActor(clockFace)
        addActor(timeLabel)
        addActor(countdownLabel)
    }
    private val shapeRenderer: ShapeRenderer = ShapeRenderer()
    private var wasLastHour: Boolean = false
    private val isLastHour: Boolean get() = gameData.clock.isWarning() || gameData.clock.isFinished()

    fun dispose() {
        stage.dispose()
        clockFace.dispose()
        clockBackground.dispose()
        shapeRenderer.dispose()
    }

    fun update(dt: Float) {
        handleAudio()
        if (gameData.clock.isRunning()) {
            gameData.clock.update(dt)
            if (gameData.clock.isFinished()) {
                worldScreen.fadeWithFlames()
            }
        }
    }

    fun render(bottom: Float, dt: Float) {
        placeAbove(bottom)
        showTime()
        showCountdown()
        handleLastHour()
        clockBackground.render(clockFace.getY(Align.center))
        drawTimeBorder()
        stage.act(dt)
        blinkAlongWithTime()
        stage.draw()
    }

    private fun handleAudio() {
        if (gameData.clock.isWarning()) {
            audioManager.fadeMapBgmAndPlayWarningBgm()
        } else if (gameData.clock.isFinished()) {
            audioManager.fadeBgmBgsWhenWarningBgm()
        } else {
            audioManager.tryToEndWarningBgmAndPlayMapBgm()
        }
    }

    private fun placeAbove(bottom: Float) {
        timeLabel.y = bottom
        clockFace.setPosition(centerX, timeLabel.top + STATUS_BOX_GAP + CLOCK_RADIUS, Align.center)
    }

    private fun showTime() {
        timeLabel.setText(gameData.clock.getTimeOfDayFormatted())
        clockFace.showTime(gameData.clock.getTimeOfDay())
    }

    private fun showCountdown() {
        countdownLabel.isVisible = isLastHour && gameData.numberOfCycles >= FIRST_CYCLE_WITH_COUNTDOWN
        if (countdownLabel.isVisible) {
            countdownLabel.setText(gameData.clock.getRealTimeLeftFormatted())
        }
    }

    private fun handleLastHour() {
        if (isLastHour) {
            if (!wasLastHour) announceLastHour()
            blinkTime()
        } else {
            timeLabel.clearActions()
            timeLabel.color = Color.WHITE
        }
        wasLastHour = isLastHour
    }

    private fun announceLastHour() {
        playSe(AudioEvent.SE_BELL_DISTANT)
        countdownLabel.addAction(Actions.sequence(Actions.alpha(0f),
                                                  Actions.fadeIn(COUNTDOWN_FADE_DURATION)))
    }

    private fun blinkTime() {
        if (!timeLabel.hasActions()) {
            val isHasty: Boolean = gameData.clock.getRealSecondsLeft() <= HASTY_BLINK_SECONDS
            val duration: Float = if (isHasty) HASTY_BLINK_DURATION else CALM_BLINK_DURATION
            timeLabel.addAction(Actions.sequence(Actions.color(Color.RED, duration),
                                                 Actions.color(Color.WHITE, duration)))
        }
    }

    private fun drawTimeBorder() {
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line)
        shapeRenderer.color = Color.WHITE
        shapeRenderer.rect(timeLabel.x, timeLabel.y, timeLabel.width + 1, timeLabel.height + 1)
        shapeRenderer.end()
    }

    private fun blinkAlongWithTime() {
        val blinkColor: Color = timeLabel.color
        clockFace.tint(blinkColor)
        countdownLabel.setColor(blinkColor.r, blinkColor.g, blinkColor.b, countdownLabel.color.a)
    }

    private fun createClockFace(): ClockFace {
        return ClockFace(CLOCK_SIZE, Color.WHITE, highlightedTime = END_OF_DAY)
    }

    private fun createTimeLabel(): Label {
        val labelStyle = LabelStyle(FontProvider.calibriLight28, Color.WHITE).apply {
            background = Utils.createTransparency()
        }
        return Label(null, labelStyle).apply {
            setAlignment(Align.center)
            width = STATUS_BOX_WIDTH
            height = STATUS_BOX_HEIGHT
            x = centerX - width / 2f
        }
    }

    private fun createCountdownLabel(): Label {
        return Label(COUNTDOWN_TEMPLATE, LabelStyle(FontProvider.inconsolataOutlined60, Color.WHITE)).apply {
            pack()
            setPosition((Gdx.graphics.width - width) / 2f, COUNTDOWN_Y)
        }
    }

}
