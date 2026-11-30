package nl.t64.cot.screens.inventory.equipslot

import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.screens.inventory.itemslot.ItemSlot


internal class EquipSlotSelector(
    private val equipSlotList: List<ItemSlot>
) {
    private lateinit var itemSlot: ItemSlot

    fun getCurrentSlot(): ItemSlot =
        itemSlot

    fun deselectCurrentSlot() {
        itemSlot.deselect()
    }

    fun selectCurrentSlot() {
        itemSlot.select()
    }

    fun getIndex(): Int =
        equipSlotList.indexOf(itemSlot)

    fun setNewCurrentByIndex(index: Int) {
        itemSlot = equipSlotList[index]
    }

    fun trySelectNewSlot(deltaIndex: Int) {
        val newSlot: ItemSlot? = findItemSlotWithIndex(itemSlot.index + deltaIndex)
        if (newSlot != null) {
            selectNewSlot(newSlot)
        } else {
            trySelectSlotInNextColumn(deltaIndex)
        }
    }

    private fun trySelectSlotInNextColumn(deltaIndex: Int) {
        val newSelectedIndex: Int = when {
            deltaIndex > 0 -> itemSlot.index + deltaIndex + SIDE_STEP
            else -> itemSlot.index + deltaIndex - SIDE_STEP
        }
        findItemSlotWithIndex(newSelectedIndex)
            ?.let { selectNewSlot(it) }
    }

    private fun selectNewSlot(newSlot: ItemSlot) {
        playSe(AudioEvent.SE_MENU_CURSOR)
        itemSlot.deselect()
        setNewSelected(newSlot)
    }

    private fun findItemSlotWithIndex(newSelectedIndex: Int): ItemSlot? {
        return equipSlotList.firstOrNull { it.index == newSelectedIndex }
    }

    fun setNewSelected(newSlot: ItemSlot) {
        itemSlot = newSlot
        itemSlot.select()
    }

}
