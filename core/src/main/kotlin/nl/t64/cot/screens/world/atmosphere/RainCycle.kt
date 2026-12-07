package nl.t64.cot.screens.world.atmosphere

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.math.MathUtils


private const val RAINING_THRESHOLD = 0.5f

private val SCHEDULE: List<RainMoment> = listOf(
    RainMoment("12:50", 0f),
    RainMoment("13:00", 1f),
    RainMoment("14:00", 1f),
    RainMoment("14:10", 0f)
)

private class RainMoment(
    override val time: String,
    val strength: Float
) : ScheduleMoment

object RainCycle {

    private val overcastTint: Color = Color()

    /** From halfway through the build-up to halfway through the fade-out, so nobody talks about rain while it is still dry. */
    fun isRaining(): Boolean {
        return getRainStrength() >= RAINING_THRESHOLD
    }

    fun getRainStrength(): Float {
        val segment: ScheduleSegment<RainMoment> = SCHEDULE.getCurrentSegment()
        return MathUtils.lerp(segment.from.strength, segment.to.strength, segment.progress)
    }

    /** White without rain, shifting to the RAIN color at full rain. Meant to be multiplied with the base light. */
    fun getOvercastTint(): Color {
        return overcastTint.set(Color.WHITE).lerp(AmbientLight.RAIN.color, getRainStrength())
    }

}
