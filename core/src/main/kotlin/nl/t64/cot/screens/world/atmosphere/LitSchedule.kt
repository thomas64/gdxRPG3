package nl.t64.cot.screens.world.atmosphere

import com.badlogic.gdx.maps.MapProperties
import nl.t64.cot.Utils.gameData
import java.time.LocalDateTime


private const val UNLIT_FROM_PROPERTY = "unlitFrom"
private const val LIT_FROM_PROPERTY = "litFrom"

/**
 * A lamp is lit at the start of the day until its unlitFrom time, which is 08:00 by default, and again from its litFrom time.
 * Without a litFrom property, the default applies. litFrom = "always" keeps it lit, litFrom = "never" keeps it unlit.
 * The offset shifts both times a few game seconds, so not all lamps of a map go out or on at the very same moment.
 */
class LitSchedule(
    properties: MapProperties,
    offsetSeconds: Long,
    defaultLitFrom: String
) {

    private val unlitFrom: String = properties.get(UNLIT_FROM_PROPERTY, DEFAULT_UNLIT_FROM, String::class.java)
    private val unlitFromTime: LocalDateTime = gameData.clock.toGameTime(unlitFrom, offsetSeconds)

    private val litFrom: String = properties.get(LIT_FROM_PROPERTY, defaultLitFrom, String::class.java)
    private val litFromTime: LocalDateTime? = litFrom
        .takeIf { it != ALWAYS && it != NEVER }
        ?.let { gameData.clock.toGameTime(it, offsetSeconds) }

    fun isLit(): Boolean {
        return when (litFrom) {
            ALWAYS -> true
            NEVER -> false
            else -> isWithinLitHours()
        }
    }

    private fun isWithinLitHours(): Boolean {
        return gameData.clock.isCurrentTimeBefore(unlitFromTime) || gameData.clock.isCurrentTimeAfter(litFromTime!!)
    }

    companion object {
        const val ALWAYS = "always"
        const val NEVER = "never"
        const val DEFAULT_UNLIT_FROM = "08:00"
        const val DEFAULT_LIT_FROM = "19:00"

        fun createDefault(): LitSchedule {
            return LitSchedule(MapProperties(), 0L, DEFAULT_LIT_FROM)
        }
    }

}
