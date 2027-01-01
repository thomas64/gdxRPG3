package nl.t64.cot.components.battle

import nl.t64.cot.Utils.gameData
import nl.t64.cot.components.party.HeroItem
import nl.t64.cot.components.party.inventory.BattleWeaponItem
import nl.t64.cot.components.party.inventory.InventoryGroup
import nl.t64.cot.components.party.inventory.InventoryItem
import nl.t64.cot.screens.battle.BattleUtils


const val SWITCH_WEAPON_AP: Int = 3

class WeaponAction(
    private val currentParticipant: Participant,
    private val selectedEquipment: BattleWeaponItem,
    private val switchWeaponAp: Int = SWITCH_WEAPON_AP
) {
    private val character: Character = currentParticipant.character
    private val hero: HeroItem = character as HeroItem
    private val incompatibleItemToUnequip: InventoryItem? =
        hero.getReplaceableItemIncompatibleWith(selectedEquipment.inventoryItem)

    fun isUnableToEquip(): String? {
        return createMessageIfNotAbleToEquip()
            ?: createMessageIfNoRoomToUnequip()
            ?: createMessageIfCostingTooMuchAp()
    }

    fun handle() {
        currentParticipant.currentAP -= switchWeaponAp
        when (selectedEquipment.group) {
            InventoryGroup.WEAPON -> handleWeapon()
            InventoryGroup.SHIELD -> equipOrUnequip()
            else -> throw IllegalArgumentException("Invalid inventory group: ${selectedEquipment.group}")
        }
        incompatibleItemToUnequip?.let { unequip(it.group, it) }
    }

    private fun handleWeapon() {
        equipOrUnequip()
        BattleUtils.reapplyEffectsOfPerformance()
    }

    private fun equipOrUnequip() {
        val currentItem: InventoryItem? = hero.getInventoryItem(selectedEquipment.group)
        if (selectedEquipment.isUnequipping) {
            unequip(selectedEquipment.group, currentItem)
        } else {
            equip(selectedEquipment.group, selectedEquipment.inventoryItem, currentItem)
        }
    }

    private fun unequip(group: InventoryGroup, currentItem: InventoryItem?) {
        hero.clearInventoryItemFor(group)
        currentItem?.let { gameData.inventory.autoSetItem(it) }
    }

    private fun equip(group: InventoryGroup, itemToEquip: InventoryItem, currentItem: InventoryItem?) {
        gameData.inventory.forceRemoveItem(itemToEquip)
        hero.forceSetInventoryItemFor(group, itemToEquip)
        currentItem?.let { gameData.inventory.autoSetItem(it) }
    }

    private fun createMessageIfNotAbleToEquip(): String? {
        return when (incompatibleItemToUnequip) {
            null -> hero.createMessageIfNotAbleToEquip(selectedEquipment.inventoryItem)
            else -> null
        }
    }

    private fun createMessageIfNoRoomToUnequip(): String? {
        val isInventoryFull: Boolean = gameData.inventory.findFirstEmptySlotIndex() == null
        return if (isEmptySlotNeeded() && isInventoryFull) "Inventory is full." else null
    }

    private fun isEmptySlotNeeded(): Boolean {
        val isReplacingTwoItems: Boolean = incompatibleItemToUnequip != null
            && hero.getInventoryItem(selectedEquipment.group) != null
        return selectedEquipment.isUnequipping || isReplacingTwoItems
    }

    private fun createMessageIfCostingTooMuchAp(): String? {
        return when {
            currentParticipant.currentAP < switchWeaponAp -> "Not enough AP!"
            else -> null
        }
    }

}
