package nl.t64.cot.screens.inventory.inventoryslot

import nl.t64.cot.Utils.gameData
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.stopSe
import nl.t64.cot.components.party.inventory.InventoryGroup
import nl.t64.cot.components.party.inventory.InventoryItem
import nl.t64.cot.screens.dialog.MessageDialog
import nl.t64.cot.screens.dialog.QuestionDialog
import nl.t64.cot.screens.inventory.InventoryUtils
import nl.t64.cot.screens.inventory.itemslot.InventoryImage
import nl.t64.cot.screens.inventory.itemslot.ItemSlot
import nl.t64.cot.screens.inventory.itemslot.ItemSlotSelector
import nl.t64.cot.screens.inventory.itemslot.ItemSlotsExchanger


internal class InventorySlotTaker(private val selector: ItemSlotSelector) {

    private lateinit var choice: Choice
    private lateinit var sourceSlot: ItemSlot
    private lateinit var candidateItem: InventoryImage

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    fun equip(itemSlot: ItemSlot) {
        sourceSlot = itemSlot
        tryPutInventorySlotToEquipSlot()
    }

    private fun tryPutInventorySlotToEquipSlot() {
        sourceSlot
            .getPossibleInventoryImage()
            ?.let { tryPutInventorySlotToEquipSlot(it) }
    }

    private fun tryPutInventorySlotToEquipSlot(candidateItem: InventoryImage) {
        this.candidateItem = candidateItem
        getPossibleEquipSlotOfGroup(candidateItem.inventoryGroup)
            ?.let { exchangeOrAskToReplaceIncompatibleItem(it) }
    }

    private fun exchangeOrAskToReplaceIncompatibleItem(targetSlot: ItemSlot) {
        getPossibleEquipSlotOfIncompatibleItem()
            ?.let { tryAskToReplaceIncompatibleItem(it, targetSlot) }
            ?: exchangeWithEquipSlotOfSameInventoryGroup(targetSlot)
    }

    private fun getPossibleEquipSlotOfIncompatibleItem(): ItemSlot? {
        return InventoryUtils.getSelectedHero()
            .getReplaceableItemIncompatibleWith(candidateItem.inventoryItem)
            ?.let { getPossibleEquipSlotOfGroup(it.group) }
    }

    private fun tryAskToReplaceIncompatibleItem(incompatibleSlot: ItemSlot, targetSlot: ItemSlot) {
        getPossibleInventorySlotForIncompatibleItem(targetSlot)
            ?.let { askToReplaceIncompatibleItem(incompatibleSlot, it, targetSlot) }
            ?: MessageDialog("Inventory is full.").show(sourceSlot.stage, AudioEvent.SE_MENU_ERROR)
    }

    private fun getPossibleInventorySlotForIncompatibleItem(targetSlot: ItemSlot): ItemSlot? {
        val isSourceSlotNeededForCurrentItem: Boolean = targetSlot.hasItem()
        return if (isSourceSlotNeededForCurrentItem) {
            InventoryUtils.getScreenUI().getInventorySlotsTable().getPossibleEmptySlot()
        } else {
            sourceSlot
        }
    }

    private fun askToReplaceIncompatibleItem(incompatibleSlot: ItemSlot,
                                             inventorySlot: ItemSlot,
                                             targetSlot: ItemSlot
    ) {
        val incompatibleItem: InventoryItem = incompatibleSlot.getCertainInventoryImage().inventoryItem
        val question: String = InventoryUtils.getSelectedHero()
            .createQuestionToUnequip(incompatibleItem, candidateItem.inventoryItem)
        QuestionDialog(question) {
            stopSe(AudioEvent.SE_MENU_CONFIRM)
            replaceIncompatibleItem(incompatibleSlot, inventorySlot, targetSlot)
        }.show(sourceSlot.stage, AudioEvent.SE_CONVERSATION_NEXT, 0, 0.5f)
    }

    private fun replaceIncompatibleItem(incompatibleSlot: ItemSlot,
                                        inventorySlot: ItemSlot,
                                        targetSlot: ItemSlot) {
        takeFromSourceSlot {
            val incompatibleItem: InventoryImage = incompatibleSlot.getCertainInventoryImage()
            incompatibleSlot.clearStack()
            inventorySlot.putInSlot(incompatibleItem)
            ItemSlotsExchanger(candidateItem, sourceSlot, targetSlot).exchange()
        }
    }

    private fun exchangeWithEquipSlotOfSameInventoryGroup(targetSlot: ItemSlot) {
        takeFromSourceSlot {
            ItemSlotsExchanger(candidateItem, sourceSlot, targetSlot).exchange()
        }
    }

    private fun takeFromSourceSlot(addToTarget: () -> Unit) {
        sourceSlot.deselect()
        gameData.inventory.updateQuestsOnceAfter {
            sourceSlot.clearStack()
            addToTarget.invoke()
        }
        selector.setNewSelectedByIndex(sourceSlot.index)
    }

    private fun getPossibleEquipSlotOfGroup(inventoryGroup: InventoryGroup): ItemSlot? {
        return InventoryUtils.getScreenUI()
            .getEquipSlotsTables()
            .getCurrentEquipSlots()
            .getPossibleSlotOfGroup(inventoryGroup)
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    fun sellOne(itemSlot: ItemSlot) {
        choice = Choice.ONE
        tryPutInventorySlotToCounterpartSlot(itemSlot)
    }

    fun sellHalf(itemSlot: ItemSlot) {
        choice = Choice.HALF
        tryPutInventorySlotToCounterpartSlot(itemSlot)
    }

    fun sellFull(itemSlot: ItemSlot) {
        choice = Choice.FULL
        tryPutInventorySlotToCounterpartSlot(itemSlot)
    }

    private fun tryPutInventorySlotToCounterpartSlot(sourceSlot: ItemSlot) {
        this.sourceSlot = sourceSlot
        sourceSlot
            .getPossibleInventoryImage()
            ?.takeUnless { it.inventoryItem.isUnique }
            ?.let { tryPutInventorySlotToCounterpartSlot(it) }
    }

    private fun tryPutInventorySlotToCounterpartSlot(candidateItem: InventoryImage) {
        this.candidateItem = candidateItem
        InventoryUtils.getScreenUI()
            .getCounterpartSlotsTable()
            .getPossibleSameStackableItemSlotWith(candidateItem.inventoryItem)
            ?.let { exchangeWithCounterpartSlot(it) }
            ?: exchangeWithPossibleEmptyCounterpartSlot()
    }

    private fun exchangeWithPossibleEmptyCounterpartSlot() {
        InventoryUtils.getScreenUI()
            .getCounterpartSlotsTable()
            .getPossibleEmptySlot()
            ?.let { exchangeWithCounterpartSlot(it) }
    }

    private fun exchangeWithCounterpartSlot(targetSlot: ItemSlot) {
        sourceSlot.deselect()
        gameData.inventory.updateQuestsOnceAfter {
            val takeAmount: Int = getAndTakeAmount()
            ItemSlotsExchanger(candidateItem, takeAmount, sourceSlot, targetSlot).exchange()
        }
        selector.setNewSelectedByIndex(sourceSlot.index)
    }

    private fun getAndTakeAmount(): Int {
        val startAmount = sourceSlot.getAmount()
        return when (choice) {
            Choice.ONE -> getAndTakeOne(startAmount)
            Choice.HALF -> getAndTakeHalf(startAmount)
            Choice.FULL -> getAndTakeFull(startAmount)
        }
    }

    private fun getAndTakeOne(startAmount: Int): Int {
        return when (startAmount) {
            1 -> getAndTakeFull(startAmount)
            else -> {
                sourceSlot.decrementAmountBy(1)
                1
            }
        }
    }

    private fun getAndTakeHalf(startAmount: Int): Int {
        return when (startAmount) {
            1 -> getAndTakeFull(startAmount)
            else -> {
                val takeAmount = sourceSlot.getHalfOfAmount()
                sourceSlot.decrementAmountBy(takeAmount)
                takeAmount
            }
        }
    }

    private fun getAndTakeFull(startAmount: Int): Int {
        sourceSlot.clearStack()
        return startAmount
    }

    private enum class Choice {
        ONE, HALF, FULL
    }

}
