package nl.t64.cot.screens.world.wait


internal enum class WaitStep(
    val minutes: Long,
    private val startSpeed: Float,
    private val acceleration: Float
) {
    HOUR_LATER(60L, 4f, 0f),
    HOUR_EARLIER(-60L, 4f, 0f),
    MINUTE_LATER(1L, 16f, 60f),
    MINUTE_EARLIER(-1L, 16f, 60f);

    fun getStepsPerSecond(repeatingSeconds: Float): Float {
        return startSpeed + (acceleration * repeatingSeconds)
    }
}
