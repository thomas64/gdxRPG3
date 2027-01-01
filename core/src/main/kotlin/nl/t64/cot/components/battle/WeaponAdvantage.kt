package nl.t64.cot.components.battle

import nl.t64.cot.components.party.inventory.InventoryGroup
import nl.t64.cot.components.party.inventory.InventoryItem
import nl.t64.cot.components.party.skills.SkillItemId


enum class WeaponAdvantage(val title: String, private val colorTag: String) {
    ADVANTAGE("Advantage", "[FOREST]"),
    DISADVANTAGE("Disadvantage", "[FIREBRICK]"),
    NEUTRAL("Neutral", "[GRAY]");

    fun toTextWithIcon(): String {
        val icon = "[WHITE][+$title]"
        return "$icon$colorTag $title[BLACK]"
    }

    companion object {
        fun of(weapon: InventoryItem?, opponent: Character): WeaponAdvantage {
            if (weapon == null) return DISADVANTAGE

            val skill: SkillItemId = weapon.skill!!
            val opposingSkill: SkillItemId? = opponent.getInventoryItem(InventoryGroup.WEAPON)?.skill
            return when {
                skill.hasAdvantageOver(opposingSkill) -> ADVANTAGE
                skill.hasDisadvantageFrom(opposingSkill) -> DISADVANTAGE
                else -> NEUTRAL
            }
        }
    }

}
