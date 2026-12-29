package nl.t64.cot.components.party.abilities

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty
import nl.t64.cot.components.party.PersonalityItem
import nl.t64.cot.components.party.inventory.InventoryItem
import nl.t64.cot.components.party.skills.SkillItemId
import kotlin.math.roundToInt


const val AP_USE_ALL = 99
const val AP_USE_REMAINING = 98
const val MINIMUM_REMAINING_AP = 1
private const val XP_COST_MULTIPLIER = 0.12f

@JsonIgnoreProperties(ignoreUnknown = true)
data class AbilityItem(
    override val id: AbilityItemId = AbilityItemId.STAGGER,  // Value will be replaced when constructed.
    override val name: String = "",
    override val description: List<String> = emptyList(),
    val imageId: String = "",
    @JsonProperty("gold_cost") val goldCost: Int = 50,
    @JsonProperty("xp_cost") private val xpCost: Int = 200, // todo, eventueel goedkopere waarden in json voor fire, wind, etc?
    @JsonProperty("resource") val requiredResource: ResourceType = ResourceType.NONE,
    @JsonProperty("is_special") val isSpecial: Boolean = false,
    val target: Target = Target.AREA,
    val ap: Int = 0,
    val sp: Int = 0,
    val skill: SkillItemId = SkillItemId.NONE,
    @JsonProperty("min_skill") val minSkill: Int = 0,
    @JsonProperty("weapon_skills") private val weaponSkills: List<SkillItemId> = emptyList(),
    @JsonProperty("hit_multiplier") val hitMultiplier: Float = 1f,
    @JsonProperty("damage_multiplier") val damageMultiplier: Float = 1f,
    val isPreview: Boolean = false
) : PersonalityItem() {

    fun createCopy(): AbilityItem {
        return copy()
    }

    fun withSpCostFor(speed: Int): AbilityItem {
        val isPerformance: Boolean = skill == SkillItemId.TROUBADOUR
        return if (isPerformance) copy(sp = calculatePerformSp(sp, speed)) else this
    }

    fun isWeaponAllowed(weapon: InventoryItem?): Boolean {
        if (weapon == null && weaponSkills.isNotEmpty()) return false
        if (weaponSkills.isEmpty()) return true
        return weapon!!.skill in weaponSkills
    }

    override fun getTotalDescription(): String {
        return getTotalDescription(shouldShowMinSkill = false)
    }

    fun getTeacherDescription(totalXp: Int): String {
        return (getTotalDescription(shouldShowMinSkill = true) + System.lineSeparator()
            + System.lineSeparator()
            + "[GOLD]XP cost: ${calculateXpCost(totalXp)}" + System.lineSeparator()
            + "[GOLD]Gold cost: $goldCost")
    }

    fun calculateXpCost(totalXp: Int): Int {
        return maxOf((totalXp * XP_COST_MULTIPLIER).roundToInt(), xpCost)
    }

    private fun getTotalDescription(shouldShowMinSkill: Boolean): String {
        if (description.isEmpty()) return ""
        return (description.joinToString(System.lineSeparator())
            + System.lineSeparator()
            + createRequiredSkill(shouldShowMinSkill)
            + createRequiredWeapon()
            + createRequiredResource()
            + createRange()
            + createApCost()
            + createSpCost())
    }

    private fun createRange(): String {
        return when (target) {
            Target.ALLY_NEAR -> System.lineSeparator() + "Range: 1"
            Target.ALLY_RANGE_3 -> System.lineSeparator() + "Range: 1-3"
            Target.ENEMY_RANGE_4 -> System.lineSeparator() + "Range: 1-4"
            else -> ""
        }
    }

    private fun createRequiredSkill(shouldShowMinSkill: Boolean): String {
        if (skill == SkillItemId.NONE) {
            return ""
        } else {
            val skillText = if (shouldShowMinSkill) {
                "Required skill: ${skill.title} $minSkill"
            } else {
                "Required skill: ${skill.title}"
            }
            return System.lineSeparator() + skillText
        }
    }

    private fun createRequiredWeapon(): String {
        if (weaponSkills.isEmpty()) {
            return ""
        } else {
            return System.lineSeparator() + "Required weapon: " + weaponSkills.joinToString(", ") { it.title }
        }
    }

    private fun createRequiredResource(): String {
        if (requiredResource == ResourceType.NONE) {
            return ""
        } else {
            return System.lineSeparator() + "Requires: " + requiredResource.title
        }
    }

    private fun createApCost(): String {
        if (ap == AP_USE_ALL || ap == AP_USE_REMAINING) {
            return System.lineSeparator() + "AP cost: All"
        } else {
            return System.lineSeparator() + "AP cost: $ap"
        }
    }

    private fun createSpCost(): String {
        if (sp > 0) {
            return System.lineSeparator() + "SP cost: $sp"
        } else {
            return ""
        }
    }

}
