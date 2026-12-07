package nl.t64.cot.screens.world.atmosphere

import nl.t64.cot.Utils.gameData
import nl.t64.cot.components.time.Clock


/** A time of day with the values that apply at that time, e.g. "at 13:00 the rain strength is 1". */
interface ScheduleMoment {
    val time: String
}

/** The two consecutive moments the clock is in between, with how far it has progressed from one to the other (0 to 1). */
class ScheduleSegment<K : ScheduleMoment>(val from: K, val to: K, val progress: Float)

/** After the last moment, the last moment stays in effect. */
fun <K : ScheduleMoment> List<K>.getCurrentSegment(): ScheduleSegment<K> {
    val clock: Clock = gameData.clock
    return this.zipWithNext()
        .firstOrNull { (from, to) -> clock.isCurrentTimeInBetween(from.time, to.time) }
        ?.let { (from, to) -> ScheduleSegment(from, to, clock.getPercentageOfCurrentTimeBetween(from.time, to.time) / 100f) }
        ?: ScheduleSegment(this.last(), this.last(), 0f)
}
