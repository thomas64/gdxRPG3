package nl.t64.cot.components.battle

import nl.t64.cot.components.party.CalcAttributeId
import nl.t64.cot.components.party.abilities.AbilityContainer
import nl.t64.cot.components.party.abilities.AbilityItem
import nl.t64.cot.components.party.inventory.EquipContainer
import nl.t64.cot.components.party.inventory.InventoryGroup
import nl.t64.cot.components.party.inventory.InventoryItem
import nl.t64.cot.components.party.skills.SkillContainer
import nl.t64.cot.components.party.skills.SkillItem
import nl.t64.cot.components.party.skills.SkillItemId
import nl.t64.cot.components.party.stats.StatContainer
import nl.t64.cot.components.party.stats.StatItemId
import kotlin.math.roundToInt
import kotlin.random.Random


const val AP_CAP: Int = 10
private const val WILLPOWER_FOR_MAX_BASE_MAGIC_PROTECTION: Float = 40f

abstract class Character(
    val id: String = "",
    val name: String = "",
    val gender: String = "",
    protected val stats: StatContainer = StatContainer(),
    protected val skills: SkillContainer = SkillContainer(),
    protected val abilities: AbilityContainer = AbilityContainer(),
    protected val inventory: EquipContainer = EquipContainer(),
    var isAlive: Boolean = true
) {
    val isDead: Boolean get() = !isAlive
    val isUnarmed: Boolean get() = inventory.getSkillOfCurrentWeapon() == null
    open val hasUnlimitedSp: Boolean = false
    open val maximumHp: Int get() = stats.maximumHp
    var currentHp: Int = 0
    val maximumSp: Int get() = stats.maximumSp
    var currentSp: Int = 0
    @Transient
    val bonus: BonusContainer = BonusContainer()

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // todo, speciale bonus toepassen inventoryItem: epic_ring_of_healing, die 1 hp geeft om je leven 1malig te redden.
    fun takeDamage(damage: Int) {
        currentHp = (currentHp - damage).coerceAtLeast(0)
        if (currentHp <= 0) {
            currentSp = 0
            isAlive = false
        }
    }

    fun recoverFullHp() {
        currentHp = maximumHp
    }

    fun recoverPartHp(healPoints: Int) {
        currentHp = (currentHp + healPoints).coerceAtMost(maximumHp)
    }

    fun recoverFullSp() {
        currentSp = maximumSp
    }

    fun recoverPartSp(recoverPoints: Int) {
        currentSp = (currentSp + recoverPoints).coerceAtMost(maximumSp)
    }

    fun canUsePotion(potion: InventoryItem): Boolean {
        if (isDead) return false

        val needsHp: Boolean = potion.hp > 0 && currentHp < maximumHp
        val needsSp: Boolean = potion.sp > 0 && currentSp < maximumSp
        val canUseBuff: Boolean = bonus.wouldPotionHaveEffect(potion)

        return needsHp || needsSp || canUseBuff
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    fun getInventoryItem(inventoryGroup: InventoryGroup): InventoryItem? {
        return inventory.getInventoryItem(inventoryGroup)
    }

    fun clearInventoryItemFor(inventoryGroup: InventoryGroup) {
        inventory.clearInventoryItem(inventoryGroup)
    }

    fun forceSetInventoryItemFor(inventoryGroup: InventoryGroup, inventoryItem: InventoryItem) {
        inventory.forceSetInventoryItem(inventoryGroup, inventoryItem)
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    fun getAllAbilities(): List<AbilityItem> {
        val speed: Int = getCalculatedTotalStatOf(StatItemId.SPEED)
        return abilities.getAll().map { it.withSpCostFor(speed) }
    }

    fun getCalculatedTotalStatOf(statItemId: StatItemId): Int {
        return getRealTotalStatOf(statItemId).takeIf { it > 0 } ?: 1
    }

    fun getCalculatedTotalSkillOf(skillItemId: SkillItemId): Int {
        val skillItem = skills.getById(skillItemId)
        if (skillItem.rank <= 0) return 0
        return getRealTotalSkillOf(skillItem).takeIf { it > 0 } ?: 0
    }

    private fun getRealTotalStatOf(statItemId: StatItemId): Int {
        return getStatWithoutBonusOf(statItemId) + bonus.getStatBonus(statItemId)
    }

    fun getStatWithoutBonusOf(statItemId: StatItemId): Int {
        return stats.getById(statItemId).rank + inventory.getSumOfStat(statItemId)
    }

    private fun getRealTotalSkillOf(skillItem: SkillItem): Int {
        return skillItem.rank + inventory.getSumOfSkill(skillItem.id) + bonus.getSkillBonus(skillItem.id)
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    open fun getCalculatedActionPoints(): Int {
        val sumOfStats: Int = getCalculatedTotalStatOf(StatItemId.INTELLIGENCE) +
            getCalculatedTotalStatOf(StatItemId.DEXTERITY) +
            getCalculatedTotalStatOf(StatItemId.STRENGTH) +
            getCalculatedTotalStatOf(StatItemId.SPEED)
        val actionPoints: Int = (sumOfStats / 20f).roundToInt() + 2
        return actionPoints.coerceAtMost(AP_CAP)
    }

    fun getCalculatedTotalHitWithBonus(): Int {
        return (getCalculatedTotalHit() + bonus.getHitBonus()).coerceAtLeast(1)
    }

    fun getCalculatedTotalHit(): Int {
        val weaponSkill: SkillItemId = inventory.getSkillOfCurrentWeapon() ?: return 0

        val weaponHit: Int = getSumOfEquipmentOfCalc(CalcAttributeId.BASE_HIT)
        val weaponSkillAmount: Int = getCalculatedTotalSkillOf(weaponSkill)
        val attackerHit: Float = (weaponHit / 100f) * (5f * weaponSkillAmount)
        return (weaponHit + attackerHit).roundToInt()
    }

    fun getCalculatedTotalDamage(): Int {
        if (isUnarmed) return 0

        // todo, moet voor ranged wel sum of all equipment zijn? volgens mij geven andere item geen damage meer.
        val totalDamageOfAllEquipment: Int = getSumOfEquipmentOfCalc(CalcAttributeId.DAMAGE)
        val attributeAmount: Int = getCalculatedTotalStatOf(getMinimalOfCurrentWeapon())
        val attackerDamage: Float = (totalDamageOfAllEquipment / 100f) * (5f * attributeAmount)
        return (totalDamageOfAllEquipment + attackerDamage).roundToInt()
    }

    fun getMinimalOfCurrentWeapon(): StatItemId {
        return inventory.getStatItemIdOfMinimalOfCurrentWeapon()!!
    }

    fun getCalculatedTotalProtection(): Int {
        val totalProtection: Int = getProtectionFromArmor() + getDirectProtectionOfEquipment()
        return totalProtection.coerceAtMost(MAX_PROTECTION_PERCENT)
    }

    fun getProtectionFromArmor(): Int {
        return ArmorReductionCalculator(getArmorOfEquipment()).toPercent()
    }

    private fun getDirectProtectionOfEquipment(): Int {
        return getSumOfEquipmentOfCalc(CalcAttributeId.PROTECTION)
    }

    fun getArmorOfEquipment(): Int {
        return getSumOfEquipmentOfCalc(CalcAttributeId.ARMOR)
    }

    fun getCalculatedTotalMagicProtection(): Int {
        val willpower: Int = getCalculatedTotalStatOf(StatItemId.WILLPOWER)
        return ((willpower * MAX_BASE_PROTECTION_PERCENT) / WILLPOWER_FOR_MAX_BASE_MAGIC_PROTECTION)
            .roundToInt().coerceAtMost(MAX_PROTECTION_PERCENT)
    }

    fun getCalculatedTotalDefense(): Int {
        return when {
            inventory.getInventoryItem(InventoryGroup.SHIELD) == null -> 0
            else -> {
                val shieldDefense: Int = getSumOfEquipmentOfCalc(CalcAttributeId.DEFENSE)
                val shieldSkillAmount: Int = getCalculatedTotalSkillOf(SkillItemId.SHIELD)
                val defenderDefense: Float = (shieldDefense / 100f) * (10f * shieldSkillAmount)
                return (shieldDefense + defenderDefense).roundToInt()
            }
        }
    }

    fun getSumOfEquipmentOfCalc(calcAttributeId: CalcAttributeId): Int {
        return inventory.getSumOfCalc(calcAttributeId)
    }

    fun applyGamblerBonusTo(amount: Float): Float {
        val gamblerRank: Int = getCalculatedTotalSkillOf(SkillItemId.GAMBLER)
        if (gamblerRank <= 0) return amount
        val maxBonus: Float = amount * (gamblerRank * 0.05f)
        val gamblerBonus: Float = Random.nextFloat() * (maxBonus * 2) - maxBonus
        return amount + gamblerBonus
    }

}
