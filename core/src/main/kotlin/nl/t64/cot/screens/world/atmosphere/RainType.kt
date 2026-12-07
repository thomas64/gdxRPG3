package nl.t64.cot.screens.world.atmosphere


/**
 * How the rain plays out on a map. The enum name in lowercase is the value of the map property.
 */
enum class RainType(
    val isDimmingSunlight: Boolean,
    val isGreyingLight: Boolean
) {
    SUNNY(isDimmingSunlight = false, isGreyingLight = false),
    CLOUDY(isDimmingSunlight = true, isGreyingLight = false),
    GREY(isDimmingSunlight = true, isGreyingLight = true);

    companion object {
        fun of(id: String): RainType {
            return valueOf(id.trim().uppercase())
        }
    }
}
