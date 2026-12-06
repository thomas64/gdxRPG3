package nl.t64.cot.components.party.inventory

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test


/**
 * Wearing a complete armor set of one weight gives a speed bonus: light +1, medium +2, heavy +3.
 * Only the weight has to be the same, the quality (basic, fine, ...) may be mixed.
 */
internal class ArmorSetBonusTest {

    @Test
    fun `when wearing no armor, should have no speed bonus`() {
        val armor: MutableMap<InventoryGroup, InventoryItem> = mutableMapOf()

        assertThat(armor.getPossibleSpeedBonus()).isEqualTo(0)
    }

    @Test
    fun `when wearing complete light set, should have a speed bonus of 1`() {
        val armor: MutableMap<InventoryGroup, InventoryItem> = createCompleteSetOf("basic_light")

        assertThat(armor.getPossibleSpeedBonus()).isEqualTo(1)
    }

    @Test
    fun `when wearing complete medium set, should have a speed bonus of 2`() {
        val armor: MutableMap<InventoryGroup, InventoryItem> = createCompleteSetOf("basic_medium")

        assertThat(armor.getPossibleSpeedBonus()).isEqualTo(2)
    }

    @Test
    fun `when wearing complete heavy set, should have a speed bonus of 3`() {
        val armor: MutableMap<InventoryGroup, InventoryItem> = createCompleteSetOf("basic_heavy")

        assertThat(armor.getPossibleSpeedBonus()).isEqualTo(3)
    }

    @Test
    fun `when wearing complete set of mixed quality but same weight, should have a speed bonus`() {
        val armor: MutableMap<InventoryGroup, InventoryItem> = createCompleteSetOf("basic_medium")
        armor.wear(InventoryGroup.HELMET, "fine_medium_helmet")
        armor.wear(InventoryGroup.BOOTS, "specialist_medium_boots")

        assertThat(armor.getPossibleSpeedBonus()).isEqualTo(2)
    }

    @Test
    fun `when one piece has another weight, should have no speed bonus`() {
        val armor: MutableMap<InventoryGroup, InventoryItem> = createCompleteSetOf("basic_light")
        armor.wear(InventoryGroup.GLOVES, "basic_heavy_gloves")

        assertThat(armor.getPossibleSpeedBonus()).isEqualTo(0)
    }

    @Test
    fun `when one piece is missing, should have no speed bonus`() {
        val armor: MutableMap<InventoryGroup, InventoryItem> = createCompleteSetOf("basic_light")
        armor.remove(InventoryGroup.CLOAK)

        assertThat(armor.getPossibleSpeedBonus()).isEqualTo(0)
    }

    @Test
    fun `when pants are missing, should have no speed bonus`() {
        val armor: MutableMap<InventoryGroup, InventoryItem> = createCompleteSetOf("basic_light")
        armor.remove(InventoryGroup.PANTS)

        assertThat(armor.getPossibleSpeedBonus()).isEqualTo(0)
    }

    @Test
    fun `when one piece is an epic without weight, should have no speed bonus`() {
        val armor: MutableMap<InventoryGroup, InventoryItem> = createCompleteSetOf("basic_heavy")
        armor.wear(InventoryGroup.HELMET, "epic_hat_of_wisdom")

        assertThat(armor.getPossibleSpeedBonus()).isEqualTo(0)
    }

    @Test
    fun `when a piece outside the set has another weight, should still have a speed bonus`() {
        val armor: MutableMap<InventoryGroup, InventoryItem> = createCompleteSetOf("basic_light")
        armor.wear(InventoryGroup.SHIELD, "basic_heavy_shield")

        assertThat(armor.getPossibleSpeedBonus()).isEqualTo(1)
    }

    private fun createCompleteSetOf(qualityAndWeight: String): MutableMap<InventoryGroup, InventoryItem> {
        val armor: MutableMap<InventoryGroup, InventoryItem> = mutableMapOf()
        InventoryGroup.getArmorSetParts().forEach {
            armor.wear(it, "${qualityAndWeight}_${it.name.lowercase()}")
        }
        return armor
    }

    private fun MutableMap<InventoryGroup, InventoryItem>.wear(group: InventoryGroup, itemId: String) {
        this[group] = InventoryItem(id = itemId, group = group)
    }

    private fun Map<InventoryGroup, InventoryItem>.getPossibleSpeedBonus(): Int {
        return ArmorSetBonus.getPossibleSpeedBonus(this::get)
    }

}
