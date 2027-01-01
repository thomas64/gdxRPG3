package nl.t64.cot.screens.world.ui

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.MathUtils
import nl.t64.cot.Utils.gameData
import nl.t64.cot.constants.Constant


private const val CIRCLE_SEGMENTS = 64
private const val REDDENING_START = "17:00"
private const val REDDENING_END = "18:30"

private val LATE_COLOR = Color(0.5f, 0f, 0f, 0.6f)

internal class ClockBackground(
    private val centerX: Float,
    private val radius: Float
) {
    private val shapeRenderer: ShapeRenderer = ShapeRenderer()

    fun dispose() {
        shapeRenderer.dispose()
    }

    fun render(centerY: Float) {
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)
        shapeRenderer.color = getColorBasedOnTime()
        shapeRenderer.circle(centerX, centerY, radius, CIRCLE_SEGMENTS)
        shapeRenderer.end()
        Gdx.gl.glDisable(GL20.GL_BLEND)
    }

    private fun getColorBasedOnTime(): Color {
        val redness: Float = gameData.clock.getPercentageOfCurrentTimeBetween(REDDENING_START, REDDENING_END) / 100f
        return Constant.TRANSPARENT.cpy().lerp(LATE_COLOR, MathUtils.clamp(redness, 0f, 1f))
    }

}
