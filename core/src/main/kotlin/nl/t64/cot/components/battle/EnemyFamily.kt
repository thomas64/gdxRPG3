package nl.t64.cot.components.battle


enum class EnemyFamily(
    val title: String,
    private val configFilename: String
) {
    SLIMES("Slimes", "slimes.json"),
    BATS("Bats", "bats.json"),
    ORCS("Orcs", "orcs.json"),
    IMPS("Imps", "imps.json"),
    HUMANS("Humans", "humans.json"),
    BOSSES("Bosses", "bosses.json");

    companion object {
        fun fromConfigFilename(filename: String): EnemyFamily {
            return entries.first { it.configFilename == filename }
        }
    }

}
