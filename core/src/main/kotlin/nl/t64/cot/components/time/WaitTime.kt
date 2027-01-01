package nl.t64.cot.components.time

import java.time.LocalTime


internal val END_OF_DAY: LocalTime = LocalTime.of(19, 30)

class WaitTime(
    private val currentTime: LocalTime
) {
    var chosenTime: LocalTime = currentTime; private set
    val isInFuture: Boolean get() = chosenTime > currentTime

    fun canShift(minutes: Long): Boolean {
        return chosenTime.plusMinutes(minutes) in currentTime..END_OF_DAY
    }

    fun shift(minutes: Long) {
        chosenTime = chosenTime.plusMinutes(minutes)
    }

}
