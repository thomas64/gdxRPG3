package nl.t64.cot.components.party.inventory


/**
 * Wearing a complete armor set of one weight gives a speed bonus.
 * Only the weight has to be the same, the quality (basic, fine, ...) may be mixed.
 */
class ArmorSetBonus private constructor(
    private val getArmorPieceOf: (InventoryGroup) -> InventoryItem?
) {

    companion object {
        fun getPossibleSpeedBonus(getArmorPieceOf: (InventoryGroup) -> InventoryItem?): Int {
            return ArmorSetBonus(getArmorPieceOf).calculateSpeed()
        }
    }

    private fun calculateSpeed(): Int {
        val examplePieceWithWeight: InventoryItem = getArmorPieceOf.invoke(InventoryGroup.PANTS) ?: return 0
        val armorWeight: String = examplePieceWithWeight.getArmorWeightFromId()
        if (!isWholeArmorSetOf(armorWeight)) return 0
        return when (armorWeight) {
            "light" -> 1
            "medium" -> 2
            "heavy" -> 3
            else -> 0
        }
    }

    private fun isWholeArmorSetOf(armorWeight: String): Boolean {
        return InventoryGroup.getArmorSetParts()
            .all { it.hasArmorWeight(armorWeight) }
    }

    private fun InventoryGroup.hasArmorWeight(armorWeight: String): Boolean {
        return getArmorPieceOf.invoke(this)?.getArmorWeightFromId() == armorWeight
    }

    private fun InventoryItem.getArmorWeightFromId(): String {
        val (_, armorWeight, _) = this.id.split("_")
        return armorWeight
    }

}
