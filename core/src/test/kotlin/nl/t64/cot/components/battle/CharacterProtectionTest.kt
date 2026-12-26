package nl.t64.cot.components.battle

import nl.t64.cot.components.party.inventory.EquipContainer
import nl.t64.cot.components.party.inventory.InventoryGroup
import nl.t64.cot.components.party.inventory.InventoryItem
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test


/**
 * 'Armor' is the sum of the armor points of all the equipment.
 * That sum goes linear through [ArmorReductionCalculator] and becomes 'Protection' in %, up to 70%.
 * The protection of some equipment is already in %,
 * so it is added after that, up to the max protection.
 */
internal class CharacterProtectionTest {

    @Test
    fun `when no armor, should have no protection`() {
        val character: Character = createCharacter()

        assertThat(character.getArmorOfEquipment()).isEqualTo(0)
        assertThat(character.getCalculatedTotalProtection()).isEqualTo(0)
    }

    @Test
    fun `when wearing armor, should convert armor to protection linear`() {
        val character: Character = createCharacter(InventoryGroup.CHEST to 28)

        assertThat(character.getArmorOfEquipment()).isEqualTo(28)
        assertThat(character.getProtectionFromArmor()).isEqualTo(11)
        assertThat(character.getCalculatedTotalProtection()).isEqualTo(11)
    }

    @Test
    fun `when wearing multiple pieces, should sum armor before converting`() {
        val character: Character = createCharacter(InventoryGroup.CHEST to 21,
                                                   InventoryGroup.HELMET to 7)

        // 21 armor alone gives 9% and 7 armor alone gives 3%, but together they are 28 armor, so 11%.
        assertThat(character.getArmorOfEquipment()).isEqualTo(28)
        assertThat(character.getCalculatedTotalProtection()).isEqualTo(11)
    }

    @Test
    fun `when wearing any armor, should gain the same protection from the same equipment`() {
        val noArmor: Character = createCharacter()
        val lightArmor: Character = createCharacter(InventoryGroup.CHEST to 28)
        val mediumArmor: Character = createCharacter(InventoryGroup.CHEST to 72)
        listOf(noArmor, lightArmor, mediumArmor).forEach { it.wearProtectionItem(InventoryGroup.RING, 15) }

        assertThat(noArmor.getCalculatedTotalProtection()).isEqualTo(15)     // 0  -> 15%
        assertThat(lightArmor.getCalculatedTotalProtection()).isEqualTo(26)  // 11 -> 26%
        assertThat(mediumArmor.getCalculatedTotalProtection()).isEqualTo(44) // 29 -> 44%
    }

    @Test
    fun `when wearing equipment with protection, should add it as protection without converting`() {
        val character: Character = createCharacter()
        character.wearProtectionItem(InventoryGroup.RING, 5)

        assertThat(character.getArmorOfEquipment()).isEqualTo(0)
        assertThat(character.getProtectionFromArmor()).isEqualTo(0)
        assertThat(character.getCalculatedTotalProtection()).isEqualTo(5)
    }

    @Test
    fun `when wearing armor and equipment with protection, should add both`() {
        val character: Character = createCharacter(InventoryGroup.CHEST to 28)
        character.wearProtectionItem(InventoryGroup.RING, 5)
        character.wearProtectionItem(InventoryGroup.NECKLACE, 5)

        assertThat(character.getArmorOfEquipment()).isEqualTo(28)
        assertThat(character.getProtectionFromArmor()).isEqualTo(11)
        assertThat(character.getCalculatedTotalProtection()).isEqualTo(21)
    }

    @Test
    fun `when armor plus equipment with protection is very high, should not pass max protection`() {
        val character: Character = createCharacter(InventoryGroup.CHEST to 172)
        character.wearProtectionItem(InventoryGroup.RING, 15)
        character.wearProtectionItem(InventoryGroup.NECKLACE, 10)

        assertThat(character.getProtectionFromArmor()).isEqualTo(70)
        assertThat(character.getCalculatedTotalProtection()).isEqualTo(MAX_PROTECTION_PERCENT)
    }

    private fun createCharacter(vararg armorPerGroup: Pair<InventoryGroup, Int>): Character {
        val equipment = EquipContainer()
        armorPerGroup.forEach { (group: InventoryGroup, armor: Int) ->
            equipment.forceSetInventoryItem(group, InventoryItem(group = group, armor = armor))
        }
        return object : Character(inventory = equipment) {}
    }

    private fun Character.wearProtectionItem(group: InventoryGroup, protection: Int) {
        this.forceSetInventoryItemFor(group, InventoryItem(group = group, protection = protection))
    }

}
