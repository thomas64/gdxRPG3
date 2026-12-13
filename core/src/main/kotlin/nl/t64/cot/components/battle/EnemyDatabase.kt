package nl.t64.cot.components.battle

import nl.t64.cot.resources.ConfigDataLoader


object EnemyDatabase {

    private val enemies: Map<String, EnemyItem> = ConfigDataLoader.createEnemies()
    private val types: List<EnemyType> = createTypes()

    fun createStandardEnemy(enemyId: String): EnemyItem {
        val enemyItem = enemies[enemyId]!!
        return enemyItem.createCopy()
    }

    fun createStandardEnemyWithIndex(enemyId: String, index: Int): EnemyItem {
        val enemyItem = enemies[enemyId]!!
        return enemyItem.createCopy(name = "${enemyItem.name} ${index + 1}")
    }

    fun createVariantEnemy(enemyId: String, baseId: String): EnemyItem {
        val enemyItem = enemies[enemyId]!!
        return enemyItem.createCopy(id = baseId)
    }

    fun createVariantEnemyWithIndex(enemyId: String, baseId: String, index: Int): EnemyItem {
        val enemyItem = enemies[enemyId]!!
        return enemyItem.createCopy(id = baseId, name = "${enemyItem.name} ${index + 1}")
    }

    fun getAllTypes(): List<EnemyType> {
        return types
    }

    fun getAllTypesOf(family: EnemyFamily): List<EnemyType> {
        return types.filter { it.family == family }
    }

    fun getFamilyOf(enemy: EnemyItem): EnemyFamily {
        return types.first { it.id == enemy.id }.family
    }

    fun isVariantEnemy(enemyId: String): Boolean {
        return enemyId.count { it == '_' } == 2
    }

    fun extractBaseType(enemyId: String): String {
        return enemyId.substringBeforeLast('_')
    }

    private fun createTypes(): List<EnemyType> {
        val families: Map<String, EnemyFamily> = ConfigDataLoader.createEnemyFamilies()
        val enemyIdsInBattles: Set<String> = getEnemyIdsInBattles()
        return enemies.values
            .filter { it.id in enemyIdsInBattles }
            .map { EnemyType(it.getTypeId(), it.name, families[it.id]!!) }
            .distinctBy { it.id }
    }

    private fun getEnemyIdsInBattles(): Set<String> {
        return ConfigDataLoader.createBattles().values
            .flatMap { it.battlers }
            .map { it.id }
            .toSet()
    }

    private fun EnemyItem.getTypeId(): String {
        return if (isVariantEnemy(this.id)) extractBaseType(this.id) else this.id
    }

}
