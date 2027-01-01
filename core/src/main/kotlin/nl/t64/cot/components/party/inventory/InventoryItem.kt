package nl.t64.cot.components.party.inventory

import com.fasterxml.jackson.annotation.JsonProperty
import nl.t64.cot.components.party.CalcAttributeId
import nl.t64.cot.components.party.abilities.ResourceType
import nl.t64.cot.components.party.skills.SkillItemId
import nl.t64.cot.components.party.stats.StatItemId
import kotlin.math.floor
import kotlin.math.roundToInt


data class ItemProgress(
    val id: String = "",
    val slot: Int = 0,
    val amount: Int = 0,
    // null means the item was never worn down, so the durability from the config is kept.
    val changedDurability: Int? = null,
    val isSoldToShop: Boolean = false
)

data class InventoryItem(
    var amount: Int = 0,
    val id: String = "",
    val name: String = "",
    val sort: Int = 0,
    val description: List<String> = emptyList(),
    val group: InventoryGroup = InventoryGroup.EMPTY,
    @JsonProperty("is_unique")
    val isUnique: Boolean = false,
    @JsonProperty("is_two_handed")
    val isTwoHanded: Boolean = false,
    @JsonProperty("is_droppable")
    val isDroppable: Boolean = true,
    val skill: SkillItemId? = null,
    private val price: Int = 0,
    @JsonProperty("is_sellable")
    private val isSellable: Boolean = false,
    var durability: Int = 0,
    val maxDurability: Int = durability,
    @JsonProperty("min_intelligence")
    private val minIntelligence: Int = 0,
    @JsonProperty("min_dexterity")
    private val minDexterity: Int = 0,
    @JsonProperty("min_strength")
    private val minStrength: Int = 0,
    @JsonProperty("min_willpower")
    private val minWillpower: Int = 0,
    @JsonProperty("min_stamina")
    private val minStamina: Int = 0,
    private val range: List<Int> = emptyList(),
    @JsonProperty("base_hit")
    private val baseHit: Int = 0,
    @JsonProperty("crit_hit")
    val critHit: Int = 0,
    private val damage: Int = 0,
    private val armor: Int = 0,
    private val protection: Int = 0,
    private val defense: Int = 0,
    @JsonProperty("spell_battery")
    private val spellBattery: Int = 0,
    private val transformation: Int = 0,
    val hp: Int = 0,
    val sp: Int = 0,
    @JsonProperty("stoneskin_hits")
    val stoneskinHits: Int = 0,
    @JsonProperty("action_points")
    val actionPoints: Int = 0,
    @JsonProperty("ap_debt")
    val apDebt: Int = 0,
    val intelligence: Int = 0,
    val dexterity: Int = 0,
    val strength: Int = 0,
    val speed: Int = 0,
    val willpower: Int = 0,
    private val constitution: Int = 0,
    private val alchemist: Int = 0,
    private val diplomat: Int = 0,
    private val healer: Int = 0,
    private val loremaster: Int = 0,
    private val mechanic: Int = 0,
    private val ranger: Int = 0,
    val stealth: Int = 0,
    private val thief: Int = 0,
    private val troubadour: Int = 0,
    private val warrior: Int = 0,
    private val wizard: Int = 0,
    @JsonProperty("cheat_death")
    private val cheatDeath: Boolean = false,
    @JsonProperty("quick_switch")
    private val quickSwitch: Boolean = false,
    @JsonProperty("spell_boost")
    private val spellBoost: Boolean = false,
    var isSoldToShop: Boolean = false,
    @JsonProperty("min_mechanic")
    private val minMechanic: Int = -1,
    private val leather: Int = 0,
    private val wood: Int = 0,
    private val metal: Int = 0,
    @JsonProperty("min_alchemist")
    private val minAlchemist: Int = -1,
    private val herb: Int = 0,
    private val spice: Int = 0,
    private val gemstone: Int = 0,
    @JsonProperty("gold_pouch")
    val goldPouch: Int = 0,
    val replaces: List<String> = emptyList(),
) {
    val isStackable: Boolean = group.isStackable()
    val isShield: Boolean = group == InventoryGroup.SHIELD

    // equipment has no slot number, it is keyed by its inventory group.
    fun toProgress(slot: Int = 0): ItemProgress {
        return ItemProgress(id = id,
                            slot = slot,
                            amount = amount,
                            changedDurability = getDurabilityIfChanged(),
                            isSoldToShop = isSoldToShop)
    }

    fun createCopy(amount: Int): InventoryItem {
        return copy(amount = amount)
    }

    fun getAttributeOfMinimal(minimal: InventoryMinimal): Any {
        return when (minimal) {
            InventoryMinimal.SKILL -> skill ?: 0
            InventoryMinimal.MIN_INTELLIGENCE -> minIntelligence
            InventoryMinimal.MIN_DEXTERITY -> minDexterity
            InventoryMinimal.MIN_STRENGTH -> minStrength
            InventoryMinimal.MIN_WILLPOWER -> minWillpower
            InventoryMinimal.MIN_STAMINA -> minStamina
        }
    }

    fun getMinimalAttributeOfStatItemId(statItemId: StatItemId): Int {
        return when (statItemId) {
            StatItemId.INTELLIGENCE -> minIntelligence
            StatItemId.DEXTERITY -> minDexterity
            StatItemId.STRENGTH -> minStrength
            StatItemId.WILLPOWER -> minWillpower
            StatItemId.STAMINA -> minStamina
            StatItemId.CONSTITUTION,
            StatItemId.SPEED -> 0
        }
    }

    fun getStatItemIdOfMinimalTypeOfWeapon(): StatItemId {
        val weaponMinimals = listOf(minIntelligence, minStrength, minDexterity)
        check(weaponMinimals.count { it > 0 } == 1) { "Only one minimal possible for a weapon." }
        return when {
            minIntelligence != 0 -> StatItemId.INTELLIGENCE
            minDexterity != 0 -> StatItemId.DEXTERITY
            minStrength != 0 -> StatItemId.STRENGTH
            else -> throw IllegalStateException("Not all minimals can be 0 for a weapon.")
        }
    }

    fun getAttributeOfStatItemId(statItemId: StatItemId): Int {
        return when (statItemId) {
            StatItemId.INTELLIGENCE -> intelligence
            StatItemId.DEXTERITY -> dexterity
            StatItemId.STRENGTH -> strength
            StatItemId.SPEED -> speed
            StatItemId.WILLPOWER -> willpower
            StatItemId.CONSTITUTION -> constitution
            StatItemId.STAMINA -> 0
        }
    }

    fun getAttributeOfSkillItemId(skillItemId: SkillItemId): Int {
        return when (skillItemId) {
            SkillItemId.NONE -> 0
            SkillItemId.ALCHEMIST -> alchemist
            SkillItemId.BARBARIAN -> 0
            SkillItemId.DIPLOMAT -> diplomat
            SkillItemId.DRUID -> 0
            SkillItemId.GAMBLER -> 0
            SkillItemId.HEALER -> healer
            SkillItemId.JESTER -> 0
            SkillItemId.LOREMASTER -> loremaster
            SkillItemId.MECHANIC -> mechanic
            SkillItemId.MERCHANT -> 0
            SkillItemId.STEALTH -> stealth
            SkillItemId.RANGER -> ranger
            SkillItemId.THIEF -> thief
            SkillItemId.TROUBADOUR -> troubadour
            SkillItemId.WARRIOR -> warrior
            SkillItemId.WIZARD -> wizard

            SkillItemId.SWORD,
            SkillItemId.AXE,
            SkillItemId.SPEAR,
            SkillItemId.DAGGER,
            SkillItemId.THROW,
            SkillItemId.BOW,
            SkillItemId.STAFF,
            SkillItemId.STAFF_FIRE,
            SkillItemId.STAFF_WIND,
            SkillItemId.STAFF_THUNDER,
            SkillItemId.SHIELD -> 0
        }
    }

    fun getAttributeOfCalcAttributeId(calcAttributeId: CalcAttributeId): Int {
        return when (calcAttributeId) {
            CalcAttributeId.ACTION_POINTS -> 0
            CalcAttributeId.BASE_HIT -> baseHit
            CalcAttributeId.DAMAGE -> damage
            CalcAttributeId.ARMOR -> armor
            CalcAttributeId.PROTECTION -> protection
            CalcAttributeId.MAGIC_PROTECTION -> 0
            CalcAttributeId.DEFENSE -> defense
            CalcAttributeId.SPELL_BATTERY -> spellBattery
            CalcAttributeId.TRANSFORMATION -> transformation
            CalcAttributeId.DURABILITY -> durability
        }
    }

    fun getMinimalsOtherItemHasAndYouDont(otherItem: InventoryItem): Set<InventoryMinimal> {
        return when {
            hasOnlyOneMinimal() && otherItem.hasOnlyOneMinimal() -> emptySet()
            else -> InventoryMinimal.entries
                .filter { getAttributeOfMinimal(it) is Int }
                .filter { getAttributeOfMinimal(it) as Int == 0 }
                .filter { otherItem.getAttributeOfMinimal(it) as Int > 0 }
                .toSet()
        }
    }

    private fun hasOnlyOneMinimal(): Boolean {
        return InventoryMinimal.entries
            .filter { getAttributeOfMinimal(it) is Int }
            .filter { getAttributeOfMinimal(it) as Int > 0 }
            .size == 1
    }

    fun getCalcsOtherItemHasAndYouDont(otherItem: InventoryItem): Set<CalcAttributeId> {
        return CalcAttributeId.entries
            .filter { getAttributeOfCalcAttributeId(it) == 0 }
            .filter { otherItem.getAttributeOfCalcAttributeId(it) > 0 }
            .toSet()
    }

    fun getStatsOtherItemHasAndYouDont(otherItem: InventoryItem): Set<StatItemId> {
        return StatItemId.entries
            .filter { getAttributeOfStatItemId(it) == 0 }
            .filter { otherItem.getAttributeOfStatItemId(it) > 0 }
            .toSet()
    }

    fun getSkillsOtherItemHasAndYouDont(otherItem: InventoryItem): Set<SkillItemId> {
        return SkillItemId.entries
            .filter { getAttributeOfSkillItemId(it) == 0 }
            .filter { otherItem.getAttributeOfSkillItemId(it) != 0 }
            .toSet()
    }

    fun hasSameIdAs(candidateItem: InventoryItem): Boolean {
        return hasSameIdAs(candidateItem.id)
    }

    fun hasSameIdAs(candidateId: String): Boolean {
        return id.equals(candidateId, true)
    }

    fun getWeaponRange(): List<Int> {
        return when (skill) {
            SkillItemId.SWORD,
            SkillItemId.AXE,
            SkillItemId.SPEAR,
            SkillItemId.DAGGER,
            SkillItemId.THROW,
            SkillItemId.BOW,
            SkillItemId.STAFF_FIRE,
            SkillItemId.STAFF_WIND,
            SkillItemId.STAFF_THUNDER -> range.ifEmpty { listOf(1) }
            else -> throw IllegalArgumentException("Only possible to ask a Weapon Skill.")
        }
    }

    fun getBuyPriceTotal(totalMerchant: Int): Int {
        return getBuyPricePiece(totalMerchant) * amount
    }

    fun getBuyPricePiece(totalMerchant: Int): Int {
        if (isSoldToShop) return getSellValuePiece(totalMerchant)
        return (price - ((price / 100f) * totalMerchant)).roundToInt().coerceAtLeast(1)
    }

    fun getSellValueTotal(totalMerchant: Int): Int {
        return getSellValuePiece(totalMerchant) * amount
    }

    fun getSellValuePiece(totalMerchant: Int): Int {
        if (!canBeSold()) return 0
        val durabilityValue: Float = if (maxDurability > 0 && durability < maxDurability) {
            price * (durability.toFloat() / maxDurability.toFloat()).coerceAtMost(1f)
        } else {
            price.toFloat()
        }
        val sellValue: Float = floor(durabilityValue / 3f)
        return (sellValue + ((sellValue / 300f) * totalMerchant)).roundToInt().coerceAtLeast(1)
    }

    fun increaseAmountWith(sourceItem: InventoryItem) {
        increaseAmountWith(sourceItem.amount)
    }

    fun increaseAmountWith(amount: Int) {
        this.amount += amount
    }

    fun decreaseAmountWith(amount: Int) {
        this.amount -= amount
        check(this.amount >= 1) { "Amount cannot be below 1." }
    }

    fun createMessageFailToDequip(dependantItem: InventoryItem): String {
        return """
            Cannot unequip $name.
            ${dependantItem.name} depends on it.""".trimIndent()
    }

    fun createMessageFailToReplace(): String {
        return "First unequip $name."
    }

    fun createMessageFailToEquipTwoHanded(otherItem: InventoryItem): String {
        return """
            Cannot equip $name.
            First unequip ${otherItem.name}.""".trimIndent()
    }

    fun createQuestionToReplace(incompatibleItem: InventoryItem): String {
        val twoHandedWeapon: InventoryItem = if (isTwoHanded) this else incompatibleItem
        return """
            ${twoHandedWeapon.name} requires two hands.

            Replace ${incompatibleItem.name}
            with $name?""".trimIndent()
    }

    fun createQuestionToAlsoUnequip(shield: InventoryItem): String {
        return """
            $name requires two hands.

            Also unequip ${shield.name}?""".trimIndent()
    }

    fun getRangeText(): String {
        val weaponRange: List<Int> = getWeaponRange()
        return if (weaponRange.size == 1) {
            "1"
        } else {
            "${weaponRange.first()}-${weaponRange.last()}"
        }
    }

    fun getDurabilityText(): String {
        val alarmEffectStart = "{GRADIENT=FIREBRICK;#B2222240;1.0;3.0}"
        val alarmEffectEnd = "{ENDGRADIENT}"

        return if (isAlmostBroken()) {
            "$alarmEffectStart$durability$alarmEffectEnd/$maxDurability"
        } else {
            "$durability/$maxDurability"
        }
    }

    /**
     * For a regular Label or List, which can't show the text effect of [getDurabilityText].
     */
    fun getStaticDurabilityText(): String {
        return if (isAlmostBroken()) {
            // [] restores the previous font color, instead of forcing one.
            "[FIREBRICK]$durability[]/$maxDurability"
        } else {
            "$durability/$maxDurability"
        }
    }

    fun isAlmostBroken(): Boolean {
        return durability <= minOf(5, maxDurability / 2)
    }

    fun isBrewableForAlchemistRank(rank: Int): Boolean {
        return minAlchemist in 1..rank
    }

    fun isCraftableForMechanicRank(rank: Int): Boolean {
        return minMechanic in 1..<rank
    }

    fun isRepairable(): Boolean {
        return minMechanic >= 1
    }

    fun isRepairableForMechanicRank(rank: Int): Boolean {
        return minMechanic in 1..rank && durability < maxDurability
    }

    fun getBrewCosts(): Map<ResourceType, Int> {
        return getCraftCosts()
    }

    fun getRepairCosts(): Map<ResourceType, Int> {
        if (maxDurability <= 0 || durability >= maxDurability) return emptyMap()

        val repairPercentage: Float = 1f - (durability.toFloat() / maxDurability.toFloat())
        return getCraftCosts()
            .mapValues { maxOf(1f, it.value * repairPercentage).roundToInt() }
    }

    fun getCraftCosts(): Map<ResourceType, Int> {
        return ResourceType.entries
            .associateWith { getAttributeOfResourceType(it) }
            .filterValues { it > 0 }
    }

    private fun getAttributeOfResourceType(resourceType: ResourceType): Int {
        return when (resourceType) {
            ResourceType.NONE -> 0
            ResourceType.GOLD -> 0
            ResourceType.HERB -> herb
            ResourceType.SPICE -> spice
            ResourceType.GEMSTONE -> gemstone
            ResourceType.LEATHER -> leather
            ResourceType.WOOD -> wood
            ResourceType.METAL -> metal
        }
    }

    private fun getDurabilityIfChanged(): Int? {
        if (durability == maxDurability) return null
        return durability
    }

    private fun canBeSold(): Boolean {
        return isSellable || group !in listOf(InventoryGroup.RESOURCE, InventoryGroup.ITEM)
    }

}
