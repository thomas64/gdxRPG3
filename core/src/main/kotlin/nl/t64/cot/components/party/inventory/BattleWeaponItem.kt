package nl.t64.cot.components.party.inventory

import nl.t64.cot.removeColorCoding


private const val DURABILITY_COLUMN_WIDTH = 7

class BattleWeaponItem(
    val inventoryItem: InventoryItem
) {
    val name: String = inventoryItem.name
    val group: InventoryGroup = inventoryItem.group

    override fun toString(): String {
        return when (name) {
            "Unequip current weapon",
            "Unequip current shield",
            "Back" -> name
            else -> String.format("%-25s%s", name, createDurabilityText())
        }
    }

    private fun createDurabilityText(): String {
        val durabilityText: String = inventoryItem.getStaticDurabilityText()
        val visibleLength: Int = durabilityText.removeColorCoding().length
        val padding: String = " ".repeat((DURABILITY_COLUMN_WIDTH - visibleLength).coerceAtLeast(0))
        return padding + durabilityText
    }

}
