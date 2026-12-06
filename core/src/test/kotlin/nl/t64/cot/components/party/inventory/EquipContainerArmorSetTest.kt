package nl.t64.cot.components.party.inventory

import nl.t64.cot.components.party.stats.StatItemId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test


/**
 * How the bonus of [ArmorSetBonus] ends up in the stats of the equipment.
 */
internal class EquipContainerArmorSetTest {

    @Test
    fun `when wearing complete set, should add the speed bonus to the speed of the items`() {
        val equipment: EquipContainer = createCompleteHeavySet()
        equipment.forceSetInventoryItem(InventoryGroup.BOOTS,
                                        InventoryItem(id = "basic_heavy_boots", group = InventoryGroup.BOOTS, speed = -2))

        assertThat(equipment.getSumOfStat(StatItemId.SPEED)).isEqualTo(1)
    }

    @Test
    fun `when wearing complete set, should not give bonus to other stats`() {
        val equipment: EquipContainer = createCompleteHeavySet()

        assertThat(equipment.getSumOfStat(StatItemId.STRENGTH)).isEqualTo(0)
    }

    private fun createCompleteHeavySet(): EquipContainer {
        val equipment = EquipContainer()
        InventoryGroup.getArmorSetParts().forEach {
            equipment.forceSetInventoryItem(it, InventoryItem(id = "basic_heavy_${it.name.lowercase()}", group = it))
        }
        return equipment
    }

}
