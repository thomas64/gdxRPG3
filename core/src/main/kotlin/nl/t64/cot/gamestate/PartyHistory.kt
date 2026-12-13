package nl.t64.cot.gamestate

import nl.t64.cot.Utils.gameData
import nl.t64.cot.components.battle.EnemyContainer
import nl.t64.cot.components.loot.Loot
import nl.t64.cot.components.party.HeroItem
import nl.t64.cot.components.party.abilities.AbilityItemId
import nl.t64.cot.components.party.inventory.InventoryDatabase
import nl.t64.cot.components.party.inventory.InventoryGroup
import nl.t64.cot.components.party.inventory.InventoryItem
import nl.t64.cot.components.party.skills.SkillItem
import nl.t64.cot.components.party.skills.SkillItemId
import nl.t64.cot.components.party.stats.StatItem
import nl.t64.cot.components.party.stats.StatItemId
import nl.t64.cot.resources.ConfigDataLoader


abstract class PartyHistory {

    abstract fun replay()

    protected fun winBattles(vararg battleIds: String) {
        battleIds.forEach { winBattle(it) }
    }

    protected fun receiveXpRewardOf(lootId: String) {
        gameData.party.gainXp(getLootFromConfig(lootId).xp)
    }

    protected fun receiveSkillRewardOf(lootId: String) {
        val player: HeroItem = gameData.party.getPlayer()
        getLootFromConfig(lootId).content.forEach { (skillId, rank) ->
            val skill: SkillItem = player.getSkillById(SkillItemId.valueOf(skillId.uppercase()))
            while (skill.rank < rank) {
                player.doUpgrade(skill, 0)
            }
        }
    }

    protected fun receiveSpellRewardOf(lootId: String) {
        val player: HeroItem = gameData.party.getPlayer()
        getLootFromConfig(lootId).content.keys.forEach { player.learn(AbilityItemId.valueOf(it.uppercase()), 0) }
    }

    protected fun recruit(heroId: String) {
        val hero: HeroItem = gameData.heroes.getCertainHero(heroId)
        gameData.heroes.removeHero(heroId)
        gameData.party.addHero(hero)
    }

    protected fun trainStat(heroId: String, statItemId: StatItemId, numberOfRanks: Int) {
        val hero: HeroItem = gameData.party.getCertainHero(heroId)
        val stat: StatItem = hero.getStatById(statItemId)
        repeat(numberOfRanks) {
            val xpCost: Int = stat.getXpCostForNextRank()
            check(hero.hasEnoughXpFor(xpCost)) {
                "${hero.name} has ${hero.xpPoints} XP, too little to train ${stat.name} for $xpCost XP."
            }
            hero.doUpgrade(stat, xpCost)
        }
    }

    protected fun equip(heroId: String, vararg itemIds: String) {
        val hero: HeroItem = gameData.party.getCertainHero(heroId)
        hero.clearInventory()
        itemIds.forEach {
            val item: InventoryItem = InventoryDatabase.createInventoryItem(it)
            hero.forceSetInventoryItemFor(item.group, item)
        }
    }

    protected fun wearDown(heroId: String, inventoryGroup: InventoryGroup, lostDurability: Int) {
        val item: InventoryItem = gameData.party.getCertainHero(heroId).getInventoryItem(inventoryGroup)!!
        item.durability -= lostDurability
    }

    protected fun putWornDownInInventory(itemId: String, lostDurability: Int) {
        val item: InventoryItem = InventoryDatabase.createInventoryItem(itemId)
        item.durability -= lostDurability
        gameData.inventory.autoSetItem(item)
    }

    private fun winBattle(battleId: String) {
        val enemies = EnemyContainer(battleId)
        gameData.party.gainXp(enemies.getTotalXp())
        enemies.getAll().forEach { it.takeDamage(it.currentHp) }
        gameData.kills.registerDefeated(enemies.getAll())
    }

    private fun getLootFromConfig(lootId: String): Loot {
        return ConfigDataLoader.createLoot()[lootId]!!
    }

}
