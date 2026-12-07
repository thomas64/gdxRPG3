package nl.t64.cot.screens.world.atmosphere

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.math.MathUtils


private val SCHEDULE: List<DaylightMoment> = listOf(
    DaylightMoment("07:29", AmbientLight.DAWN, 0f),
    DaylightMoment("07:45", AmbientLight.DAWN, 0f),
    DaylightMoment("09:00", AmbientLight.DAY, 1f),
    DaylightMoment("17:30", AmbientLight.DAY, 1f),
    DaylightMoment("18:30", AmbientLight.SUNSET, 0.5f),
    DaylightMoment("18:45", AmbientLight.SUNSET, 0f),
    DaylightMoment("19:15", AmbientLight.DUSK, 0f),
    DaylightMoment("19:31", AmbientLight.DUSK, 0f) // not necessary, because the last moment is always used as fallback.
)

private class DaylightMoment(
    override val time: String,
    val light: AmbientLight,
    val sunlightStrength: Float
) : ScheduleMoment

object Daylight {

    private val tint: Color = Color()

    fun getTint(): Color {
        val segment: ScheduleSegment<DaylightMoment> = SCHEDULE.getCurrentSegment()
        return tint.set(segment.from.light.color).lerp(segment.to.light.color, segment.progress)
    }

    fun getSunlightStrength(): Float {
        val segment: ScheduleSegment<DaylightMoment> = SCHEDULE.getCurrentSegment()
        return MathUtils.lerp(segment.from.sunlightStrength, segment.to.sunlightStrength, segment.progress)
    }

}
