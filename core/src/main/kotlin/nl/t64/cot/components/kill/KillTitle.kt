package nl.t64.cot.components.kill

import nl.t64.cot.components.battle.EnemyFamily


private const val ALL_ENEMIES = "enemies"

enum class KillTitle(
    val title: String,
    val goal: Int,
    private val family: EnemyFamily? = null
) {
    GREENHORN("Greenhorn", goal = 100),
    BLOODED("Blooded", goal = 250),
    VETERAN("Veteran", goal = 500),
    CHAMPION("Champion", goal = 1000),
    HERO_OF_TIME("Hero of Time", goal = 2500),

    SLIME_SQUASHER("Slime Squasher", goal = 20, EnemyFamily.SLIMES),
    OOZE_POPPER("Ooze Popper", goal = 50, EnemyFamily.SLIMES),
    GOO_REAPER("Goo Reaper", goal = 100, EnemyFamily.SLIMES),
    SCOURGE_OF_SLIME("Scourge of Slime", goal = 200, EnemyFamily.SLIMES),
    OOZE_ANNIHILATOR("Ooze Annihilator", goal = 500, EnemyFamily.SLIMES),

    BAT_SWATTER("Bat Swatter", goal = 20, EnemyFamily.BATS),
    WING_CLIPPER("Wing Clipper", goal = 50, EnemyFamily.BATS),
    FANG_BREAKER("Fang Breaker", goal = 100, EnemyFamily.BATS),
    DUSK_HUNTER("Dusk Hunter", goal = 200, EnemyFamily.BATS),
    TERROR_OF_THE_NIGHT("Terror of the Night", goal = 500, EnemyFamily.BATS),

    ORC_HUNTER("Orc Hunter", goal = 20, EnemyFamily.ORCS),
    TUSK_CRACKER("Tusk Cracker", goal = 50, EnemyFamily.ORCS),
    WARBAND_BREAKER("Warband Breaker", goal = 100, EnemyFamily.ORCS),
    BANE_OF_THE_HORDE("Bane of the Horde", goal = 200, EnemyFamily.ORCS),
    DOOM_OF_THE_CLANS("Doom of the Clans", goal = 500, EnemyFamily.ORCS),

    IMP_CHASER("Imp Chaser", goal = 20, EnemyFamily.IMPS),
    TRICKSTERS_FOE("Trickster's Foe", goal = 50, EnemyFamily.IMPS),
    HEX_BREAKER("Hex Breaker", goal = 100, EnemyFamily.IMPS),
    IMP_EXORCIST("Imp Exorcist", goal = 200, EnemyFamily.IMPS),
    HELLFIRE_QUENCHER("Hellfire Quencher", goal = 500, EnemyFamily.IMPS),

    BRAWLER("Brawler", goal = 20, EnemyFamily.HUMANS),
    DUELIST("Duelist", goal = 50, EnemyFamily.HUMANS),
    BOUNTY_HUNTER("Bounty Hunter", goal = 100, EnemyFamily.HUMANS),
    MANSLAYER("Manslayer", goal = 200, EnemyFamily.HUMANS),
    DREAD_OF_MEN("Dread of Men", goal = 500, EnemyFamily.HUMANS);

    companion object {
        fun getAllOf(family: EnemyFamily): List<KillTitle> {
            return entries.filter { it.family == family }
        }

        fun getAllWithoutFamily(): List<KillTitle> {
            return entries.filter { it.family == null }
        }
    }

    val requirement: String get() = "Defeat $goal ${family?.title ?: ALL_ENEMIES}"

    fun createProgressText(kills: KillContainer): String {
        return "${countKills(kills).coerceAtMost(goal)} / $goal"
    }

    fun getProgressFraction(kills: KillContainer): Float {
        return (countKills(kills).toFloat() / goal).coerceAtMost(1f)
    }

    fun isRequirementMetWith(kills: KillContainer): Boolean {
        return countKills(kills) >= goal
    }

    private fun countKills(kills: KillContainer): Int {
        return family?.let { kills.getKillsOf(it) } ?: kills.getTotalKills()
    }

}
