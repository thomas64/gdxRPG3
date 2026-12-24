package nl.t64.cot.components.party

import nl.t64.cot.components.battle.Character
import nl.t64.cot.components.party.abilities.AbilityContainer
import nl.t64.cot.components.party.abilities.AbilityItem
import nl.t64.cot.components.party.abilities.AbilityItemId
import nl.t64.cot.components.party.inventory.*
import nl.t64.cot.components.party.skills.SkillContainer
import nl.t64.cot.components.party.skills.SkillItem
import nl.t64.cot.components.party.skills.SkillItemId
import nl.t64.cot.components.party.stats.StatContainer
import nl.t64.cot.components.party.stats.StatItem
import nl.t64.cot.components.party.stats.StatItemId
import nl.t64.cot.constants.Constant


data class HeroProgress(
    val statRanks: Map<String, Int> = emptyMap(),
    val skillRanks: Map<String, Int> = emptyMap(),
    val abilities: List<AbilityItemId> = emptyList(),
    val equipment: Map<String, ItemProgress> = emptyMap(),
    val isAlive: Boolean = true,
    val currentHp: Int = 0,
    val currentSp: Int = 0,
    val hasBeenRecruited: Boolean = false,
    val totalXp: Int = 0,
    val xpPoints: Int = 0
)

class HeroItem(
    id: String = "",
    name: String = "",
    gender: String = "",
    stats: StatContainer = StatContainer(),
    skills: SkillContainer = SkillContainer(),
    abilities: AbilityContainer = AbilityContainer(),
    inventory: EquipContainer = EquipContainer(),
    isAlive: Boolean = true,
    var hasBeenRecruited: Boolean = false
) : Character(
    id, name, gender, stats, skills, abilities, inventory, isAlive
) {
    val isPlayer: Boolean get() = id == Constant.PLAYER_ID
    var totalXp: Int = 0
    var xpPoints: Int = 0

    companion object {
        fun createFullyInitialized(
            id: String,
            name: String,
            gender: String,
            stats: StatContainer,
            skills: SkillContainer,
            abilities: AbilityContainer,
            inventory: EquipContainer,
            isAlive: Boolean,
            hasBeenRecruited: Boolean
        ): HeroItem {
            return HeroItem(id, name, gender, stats, skills, abilities, inventory, isAlive, hasBeenRecruited).apply {
                initializeCalculatedValues()
            }
        }
    }

    fun toProgress(): HeroProgress {
        return HeroProgress(statRanks = stats.toProgress(),
                            skillRanks = skills.toProgress(),
                            abilities = abilities.toProgress(),
                            equipment = inventory.toProgress(),
                            isAlive = isAlive,
                            currentHp = currentHp,
                            currentSp = currentSp,
                            hasBeenRecruited = hasBeenRecruited,
                            totalXp = totalXp,
                            xpPoints = xpPoints)
    }

    fun applyProgress(progress: HeroProgress) {
        stats.applyProgress(progress.statRanks)
        skills.applyProgress(progress.skillRanks)
        abilities.applyProgress(progress.abilities)
        inventory.applyProgress(progress.equipment)
        isAlive = progress.isAlive
        currentHp = progress.currentHp
        currentSp = progress.currentSp
        hasBeenRecruited = progress.hasBeenRecruited
        totalXp = progress.totalXp
        xpPoints = progress.xpPoints
    }

    private fun initializeCalculatedValues() {
        totalXp = stats.getTotalXpCost() + skills.getTotalXpCost()
        currentHp = maximumHp
        currentSp = maximumSp
    }

    fun createCopy(
        id: String,
        name: String = this.name,
        gender: String = this.gender,
        stats: StatContainer = this.stats,
        skills: SkillContainer = this.skills,
        abilities: AbilityContainer = this.abilities,
        inventory: EquipContainer = this.inventory,
        isAlive: Boolean = this.isAlive,
        hasBeenRecruited: Boolean = this.hasBeenRecruited
    ): HeroItem {
        return createFullyInitialized(id, name, gender, stats, skills, abilities, inventory, isAlive, hasBeenRecruited)
    }

    fun hasSameIdAs(candidateHero: HeroItem): Boolean {
        return id == candidateHero.id
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    fun revive() {
        isAlive = true
        recoverFullHp()
        recoverFullSp()
    }

    fun gainXp(amount: Int) {
        xpPoints += amount
        totalXp += amount
    }

    fun hasEnoughXpFor(xpCost: Int): Boolean {
        return xpPoints >= xpCost
    }

    fun doUpgrade(statItem: StatItem, xpCost: Int) {
        xpPoints -= xpCost

        val oldMaximumHp: Int = maximumHp
        val oldMaximumSp: Int = maximumSp

        statItem.doUpgrade()
        stats.setRank(statItem.id, statItem.rank)

        currentHp += maximumHp - oldMaximumHp
        currentSp += maximumSp - oldMaximumSp
    }

    fun doUpgrade(skillItem: SkillItem, xpCost: Int) {
        xpPoints -= xpCost
        skillItem.doUpgrade()
        skills.setRank(skillItem.id, skillItem.rank)
    }

    fun learn(abilityItemId: AbilityItemId, xpCost: Int) {
        xpPoints -= xpCost
        abilities.add(abilityItemId)
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    fun getStatById(statItemId: StatItemId): StatItem {
        return stats.getById(statItemId)
    }

    fun getSkillById(skillItemId: SkillItemId): SkillItem {
        return skills.getById(skillItemId)
    }

    fun getAbilityById(abilityItemId: AbilityItemId): AbilityItem? {
        return abilities.getById(abilityItemId)
    }

    fun getAllStats(): List<StatItem> {
        return stats.getAll()
    }

    fun getAllSkillsAboveZero(): List<SkillItem> {
        return skills.getAllAboveZero()
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    fun getStatValueOf(inventoryGroup: InventoryGroup, statItemId: StatItemId): Int {
        return inventory.getStatValueOf(inventoryGroup, statItemId)
    }

    fun getSkillValueOf(inventoryGroup: InventoryGroup, skillItemId: SkillItemId): Int {
        return inventory.getSkillValueOf(inventoryGroup, skillItemId)
    }

    fun getCalcValueOf(inventoryGroup: InventoryGroup, calcAttributeId: CalcAttributeId): Int {
        return inventory.getCalcValueOf(inventoryGroup, calcAttributeId)
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    fun hasInventoryItem(itemId: String): Boolean {
        return inventory.hasInventoryItem(itemId)
    }

    fun clearInventory() {
        inventory.clearAll()
    }

    fun getAllRepairableInventoryItems(mechanicRank: Int): List<InventoryItem> {
        return inventory.getAllRepairableInventoryItems(mechanicRank)
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    fun createMessageIfNotAbleToEquip(inventoryItem: InventoryItem): String? {
        return createMessageIfHeroIsDead()
            ?: createMessageIfNothingToDequip(inventoryItem)
            ?: createMessageIfHeroHasNotEnoughFor(inventoryItem)
            ?: createMessageIfWeaponAndShieldAreNotCompatible(inventoryItem)
            ?: createMessageIfNotAbleToDequip(getInventoryItem(inventoryItem.group)
                                                  ?: InventoryItem())   // does nothing
    }

    fun createMessageIfNotAbleToDequip(enhancerItem: InventoryItem): String? {
        return StatItemId.entries
            .filter { enhancerItem.getAttributeOfStatItemId(it) > 0 }
            .flatMap { createMessageIfNotAbleToDequip(enhancerItem, it) }
            .firstOrNull()
    }

    fun getReplaceableItemIncompatibleWith(inventoryItem: InventoryItem): InventoryItem? {
        return getEquippedItemIncompatibleWith(inventoryItem)
            ?.takeIf { createMessageIfHeroIsDead() == null }
            ?.takeIf { createMessageIfHeroHasNotEnoughFor(inventoryItem) == null }
    }

    fun createQuestionToUnequip(incompatibleItem: InventoryItem, newItem: InventoryItem): String {
        val isReplacingCurrentItemToo: Boolean = getInventoryItem(newItem.group) != null
        return if (isReplacingCurrentItemToo) {
            newItem.createQuestionToAlsoUnequip(incompatibleItem)
        } else {
            newItem.createQuestionToReplace(incompatibleItem)
        }
    }

    private fun createMessageIfNotAbleToDequip(enhancerItem: InventoryItem, statItemId: StatItemId): List<String> {
        return inventory.getItemsWithMinimalOf(statItemId)
            .filter { isMinimalToHigh(statItemId, it, enhancerItem) }
            .map { enhancerItem.createMessageFailToDequip(it) }
    }

    private fun isMinimalToHigh(statItemId: StatItemId, dependantItem: InventoryItem, enhancerItem: InventoryItem
    ): Boolean {
        return dependantItem.getMinimalAttributeOfStatItemId(statItemId) >
            getCalculatedTotalStatOf(statItemId) - enhancerItem.getAttributeOfStatItemId(statItemId)
    }

    private fun createMessageIfWeaponAndShieldAreNotCompatible(inventoryItem: InventoryItem): String? {
        return getEquippedItemIncompatibleWith(inventoryItem)
            ?.let { equippedItem -> inventoryItem.createMessageFailToEquipTwoHanded(equippedItem) }
    }

    private fun getEquippedItemIncompatibleWith(inventoryItem: InventoryItem): InventoryItem? {
        return when {
            inventoryItem.name.contains("Unequip") -> null
            inventoryItem.isTwoHanded -> getInventoryItem(InventoryGroup.SHIELD)
            inventoryItem.isShield -> getInventoryItem(InventoryGroup.WEAPON)?.takeIf { it.isTwoHanded }
            else -> null
        }
    }

    fun createMessageIfHeroHasNotEnoughFor(inventoryItem: InventoryItem): String? {
        return InventoryMinimal.entries
            .firstNotNullOfOrNull { it.createMessageIfHeroHasNotEnoughFor(inventoryItem, this) }
            ?: createMessageIfHeroKnowsNoAbilityFor(inventoryItem)
    }

    private fun createMessageIfHeroKnowsNoAbilityFor(inventoryItem: InventoryItem): String? {
        return inventoryItem.skill
            ?.takeIf { inventoryItem.group == InventoryGroup.WEAPON }
            ?.takeIf { knowsNoAbilityFor(inventoryItem) }
            ?.let { "$name needs a ${it.elementalTitle} ability\nto use that ${inventoryItem.name}." }
    }

    private fun knowsNoAbilityFor(weapon: InventoryItem): Boolean {
        return getAllAbilities()
            .filterNot { it.isSpecial }
            .none { it.isWeaponAllowed(weapon) }
    }

    private fun createMessageIfNothingToDequip(inventoryItem: InventoryItem): String? {
        if (inventory.getInventoryItem(inventoryItem.group) == null
            && inventoryItem.name.contains("Unequip")) {
            return "Nothing to unequip."
        } else {
            return null
        }
    }

    private fun createMessageIfHeroIsDead(): String? {
        return if (isDead) "$name is deceased." else null
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    fun getExtraStatForVisualOf(statItem: StatItem): Int {
        val extra = inventory.getSumOfStat(statItem.id) + bonus.getStatBonus(statItem.id)
        return if (extra < 0 && extra < -statItem.rank) -statItem.rank else extra
    }

    fun getExtraSkillOf(skillItem: SkillItem): Int {
        return inventory.getSumOfSkill(skillItem.id) + bonus.getSkillBonus(skillItem.id)
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    fun getTransformation(): String {
        return when (getSumOfEquipmentOfCalc(CalcAttributeId.TRANSFORMATION)) {
            1 -> Constant.TRANSFORMATION_ORC
            else -> Constant.PLAYER_ID
        }
    }

}
