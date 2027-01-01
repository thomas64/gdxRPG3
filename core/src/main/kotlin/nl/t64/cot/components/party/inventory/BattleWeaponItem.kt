package nl.t64.cot.components.party.inventory


class BattleWeaponItem(
    val inventoryItem: InventoryItem
) {
    val name: String = inventoryItem.name
    val group: InventoryGroup = inventoryItem.group
    val isBack: Boolean = name == "Back"
    val isUnequipping: Boolean = name.contains("Unequip")

    fun hasDurability(): Boolean {
        return inventoryItem.maxDurability > 0
    }

}
