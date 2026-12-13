package nl.t64.cot.components.kill

import nl.t64.cot.components.battle.EnemyDatabase
import nl.t64.cot.components.battle.EnemyFamily
import nl.t64.cot.components.battle.EnemyItem
import nl.t64.cot.components.battle.EnemyType


private const val CRIT_BONUS_PER_EARNED_TITLE = 1

class KillContainer {

    private val kills: MutableMap<String, Int> = mutableMapOf()

    fun registerDefeated(enemies: List<EnemyItem>) {
        enemies
            .filter { it.isDead }
            .forEach { kills.merge(it.id, 1, Int::plus) }
    }

    fun changeKillsOfEveryType(difference: Int) {
        EnemyDatabase.getAllTypes().forEach {
            kills[it.id] = (getKillsOf(it) + difference).coerceAtLeast(0)
        }
    }

    fun getEarnedTitles(): List<KillTitle> {
        return KillTitle.entries.filter { hasEarned(it) }
    }

    fun getCurrentTitleOutOf(killTitlesInOrderOfGoal: List<KillTitle>): KillTitle? {
        return killTitlesInOrderOfGoal.lastOrNull { hasEarned(it) }
    }

    fun hasEarned(killTitle: KillTitle): Boolean {
        return killTitle.isRequirementMetWith(this)
    }

    fun getCritBonusAgainst(family: EnemyFamily): Int {
        return KillTitle.getAllOf(family).count { hasEarned(it) } * CRIT_BONUS_PER_EARNED_TITLE
    }

    fun getKillsOf(enemyType: EnemyType): Int {
        return kills[enemyType.id] ?: 0
    }

    fun getKillsOf(family: EnemyFamily): Int {
        return EnemyDatabase.getAllTypesOf(family).sumOf { getKillsOf(it) }
    }

    fun getTotalKills(): Int {
        return EnemyDatabase.getAllTypes().sumOf { getKillsOf(it) }
    }

}
