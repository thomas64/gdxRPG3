package nl.t64.cot.screens.battle.menu

import nl.t64.cot.components.battle.EnemyItem
import nl.t64.cot.components.battle.SWITCH_WEAPON_AP
import nl.t64.cot.components.party.inventory.BattleWeaponItem
import nl.t64.cot.components.party.inventory.InventoryGroup
import nl.t64.cot.components.party.inventory.InventoryItem


class EquipmentComparison(
    val currentWeapon: InventoryItem?,
    val currentShield: InventoryItem?,
    val highlighted: BattleWeaponItem,
    private val itemToAlsoUnequip: InventoryItem?,
    val enemies: List<EnemyItem>,
    val canUseShield: Boolean,
    val isPreBattle: Boolean
) {
    val isUnequippingShield: Boolean get() = highlighted.isUnequipping && highlighted.group == InventoryGroup.SHIELD
    val isAlsoUnequippingWeapon: Boolean get() = itemToAlsoUnequip?.group == InventoryGroup.WEAPON
    val isAlsoUnequippingShield: Boolean get() = itemToAlsoUnequip?.group == InventoryGroup.SHIELD

    val weaponAfterSwitch: InventoryItem?
        get() = when {
            highlighted.group == InventoryGroup.WEAPON -> itemToEquip
            isAlsoUnequippingWeapon -> null
            else -> currentWeapon
        }

    val shieldAfterSwitch: InventoryItem?
        get() = when {
            highlighted.group == InventoryGroup.SHIELD -> itemToEquip
            isAlsoUnequippingShield -> null
            else -> currentShield
        }

    val isWeaponChanging: Boolean get() = weaponAfterSwitch !== currentWeapon
    val isShieldChanging: Boolean get() = shieldAfterSwitch !== currentShield
    val isCriticalHitShown: Boolean get() = listOfNotNull(currentWeapon, weaponAfterSwitch).any { it.critHit > 0 }

    val apCost: Int get() = if (isPreBattle || highlighted.isBack) 0 else SWITCH_WEAPON_AP

    private val itemToEquip: InventoryItem? get() = highlighted.inventoryItem.takeUnless { highlighted.isUnequipping }

}
