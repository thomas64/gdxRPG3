package nl.t64.cot.screens.inventory

import com.badlogic.gdx.scenes.scene2d.actions.Actions
import com.badlogic.gdx.scenes.scene2d.ui.Image
import nl.t64.cot.Utils
import nl.t64.cot.Utils.gameData
import nl.t64.cot.Utils.preferenceManager
import nl.t64.cot.Utils.screenManager
import nl.t64.cot.Utils.worldScreen
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.components.battle.Character
import nl.t64.cot.components.loot.Loot
import nl.t64.cot.components.party.HeroItem
import nl.t64.cot.components.party.abilities.ResourceType
import nl.t64.cot.components.party.inventory.InventoryDatabase
import nl.t64.cot.components.party.skills.SkillItemId
import nl.t64.cot.constants.ScreenType
import nl.t64.cot.screens.ParchmentScreen
import nl.t64.cot.screens.ScreenUI
import nl.t64.cot.screens.dialog.MessageDialog
import nl.t64.cot.screens.world.conversation.ConversationDialog
import nl.t64.cot.screens.world.conversation.ConversationObserver


private const val TRY_CRYSTAL_MESSAGE = "Select and use the Crystal of Time to revert time to 07:30."
private const val DEFAULT_TABLE_INDEX = 4
private const val SKILL_SCREEN_TABLE_INDEX = 1

class InventoryScreen : ParchmentScreen(), ConversationObserver {

    private val conversationDialog: ConversationDialog = ConversationDialog(this)
    private lateinit var inventoryUI: InventoryUI
    private lateinit var listener: InventoryScreenListener
    private var startingSelectedTableIndex: Int = DEFAULT_TABLE_INDEX
    private var loadedFromSkillScreen: SkillItemId? = null
    private var savedBackground: Pair<Image, Image>? = null
    private var isBackgroundSet: Boolean = false

    companion object {
        fun loadFromMechanic(screenShot: Image, parchment: Image) {
            loadOnSameParchment(screenShot, parchment, SKILL_SCREEN_TABLE_INDEX, SkillItemId.MECHANIC)
        }

        fun loadFromAlchemist(screenShot: Image, parchment: Image) {
            loadOnSameParchment(screenShot, parchment, SKILL_SCREEN_TABLE_INDEX, SkillItemId.ALCHEMIST)
        }

        fun loadFromQuestLog(screenShot: Image, parchment: Image) {
            loadOnSameParchment(screenShot, parchment, DEFAULT_TABLE_INDEX, null)
        }

        fun loadFromKillLog(screenShot: Image, parchment: Image) {
            loadOnSameParchment(screenShot, parchment, DEFAULT_TABLE_INDEX, null)
        }

        fun loadFromCancelCrystal() {
            prepareReturnFromCrystal().createRegularListener()
        }

        fun loadFromCancelTryCrystal() {
            prepareReturnFromCrystal().createTryCrystalListener()
        }

        fun load() {
            loadAndGetInventoryScreen().createRegularListener()
        }

        fun loadForCutsceneTryCrystal() {
            loadAndGetInventoryScreen().apply {
                this.stage.addAction(Actions.sequence(
                    Actions.delay(0.5f),
                    Actions.run {
                        MessageDialog(TRY_CRYSTAL_MESSAGE).show(this.stage, AudioEvent.SE_CONVERSATION_NEXT, 2f)
                        this.createTryCrystalListener()
                    }))
            }
        }

        fun loadForPreBattle() {
            loadAndGetInventoryScreen().apply {
                this.createAndSetListener(openQuestLogFunction = { playSe(AudioEvent.SE_MENU_ERROR) },
                                          closeScreenFunction = { this.closeScreen(ScreenType.BATTLE) },
                                          doActionFunction = { this.doPreBattleAction() },
                                          tryToDropItemFunction = { this.refuseActionDuringBattle() },
                                          tryToDismissHeroFunction = { this.refuseActionDuringBattle() },
                                          tryToMoveHeroLeftFunction = { this.refuseActionDuringBattle() },
                                          tryToMoveHeroRightFunction = { this.refuseActionDuringBattle() })
                this.addInputListenerWithSmallDelay()
            }
        }

        fun loadForBattle(character: Character) {
            InventoryUtils.setSelectedHero(character as HeroItem)
            loadAndGetInventoryScreen().apply {
                this.createAndSetListener(openQuestLogFunction = { playSe(AudioEvent.SE_MENU_ERROR) },
                                          closeScreenFunction = { this.closeScreen(ScreenType.BATTLE) },
                                          doActionFunction = { this.refuseActionDuringBattle() },
                                          tryToDropItemFunction = { this.refuseActionDuringBattle() },
                                          tryToDismissHeroFunction = { this.refuseActionDuringBattle() },
                                          tryToMoveHeroLeftFunction = { this.refuseActionDuringBattle() },
                                          tryToMoveHeroRightFunction = { this.refuseActionDuringBattle() })
                this.addInputListenerWithSmallDelay()
            }
        }

        private fun loadOnSameParchment(screenShot: Image,
                                        parchment: Image,
                                        tableIndex: Int,
                                        skillScreen: SkillItemId?) {
            playSe(AudioEvent.SE_MENU_CURSOR)
            (screenManager.getScreen(ScreenType.INVENTORY) as InventoryScreen).apply {
                this.setBackground(screenShot, parchment)
                this.startingSelectedTableIndex = tableIndex
                this.loadedFromSkillScreen = skillScreen
                this.createRegularListener()
            }
            screenManager.setScreen(ScreenType.INVENTORY)
        }

        private fun loadAndGetInventoryScreen(): InventoryScreen {
            playSe(AudioEvent.SE_SCROLL)
            screenManager.openParchmentLoadScreen(ScreenType.INVENTORY)
            return (screenManager.getScreen(ScreenType.INVENTORY) as InventoryScreen).apply {
                this.startingSelectedTableIndex = DEFAULT_TABLE_INDEX
                this.loadedFromSkillScreen = null
            }
        }

        private fun prepareReturnFromCrystal(): InventoryScreen {
            return (screenManager.getScreen(ScreenType.INVENTORY) as InventoryScreen).apply {
                this.possibleSetBackground()
                this.startingSelectedTableIndex = DEFAULT_TABLE_INDEX
                this.loadedFromSkillScreen = null
            }
        }
    }

    override fun onNotifyExitConversation() {
        setInputProcessors(stage)
    }

    override fun onNotifyHeroDismiss() {
        val selectedHero = InventoryUtils.getSelectedHero()
        gameData.heroes.addHero(selectedHero)
        val heroToDismiss = selectedHero.id
        selectPreviousHero()
        gameData.party.removeHero(heroToDismiss)
        worldScreen.updateParty()
    }

    override fun getScreenUI(): ScreenUI {
        return inventoryUI
    }

    /** A fresh actor of the world screenshot this inventory faded in over, without the inventory's dark tint. */
    fun createWorldScreenshotCopy(): Image? = savedBackground?.first?.drawable?.let { Image(it) }

    private fun possibleSetBackground() {
        if (!isBackgroundSet) {
            val (screenshot, parchment) = savedBackground
                ?: (Utils.createScreenshot(true) to Utils.createLargeParchment())
            setBackground(screenshot, parchment)
        }
    }

    override fun setBackground(screenshot: Image, parchment: Image) {
        savedBackground = screenshot to parchment
        super.setBackground(screenshot, parchment)
        isBackgroundSet = true
    }

    override fun show() {
        setInputProcessors(stage)
        inventoryUI = InventoryUI(stage, startingSelectedTableIndex, loadedFromSkillScreen)
        ButtonLabels(stage).create()
    }

    override fun render(dt: Float) {
        renderStage(dt)
        inventoryUI.update()
        conversationDialog.update(dt)
    }

    override fun hide() {
        isBackgroundSet = false
        inventoryUI.stopTablesScrolling()
        super.hide()
        setInputProcessors(null)
        removeTriggersListener()
        updateSparklesForPossibleRangerChange()
    }

    private fun updateSparklesForPossibleRangerChange() {
        worldScreen.updateLoot()
    }

    override fun dispose() {
        super.dispose()
        conversationDialog.dispose()
    }

    override fun removeTriggersListener() {
        listener.removeTriggers()
    }

    private fun createRegularListener() {
        createAndSetListener(openQuestLogFunction = { switchToScreenOnSameParchment(ScreenType.QUEST_LOG) },
                             closeScreenFunction = { closeScreen() },
                             doActionFunction = { doAction() },
                             tryToDropItemFunction = { tryToDropItem() },
                             tryToDismissHeroFunction = { tryToDismissHero() },
                             tryToMoveHeroLeftFunction = { moveHeroLeft() },
                             tryToMoveHeroRightFunction = { moveHeroRight() })
        addInputListenerWithSmallDelay()
    }

    private fun createTryCrystalListener() {
        val tryCrystalMessage = MessageDialog(TRY_CRYSTAL_MESSAGE)
        createAndSetListener(openQuestLogFunction = { playSe(AudioEvent.SE_MENU_ERROR) },
                             closeScreenFunction = { tryCrystalMessage.show(stage, AudioEvent.SE_CONVERSATION_NEXT) },
                             doActionFunction = { doCrystalTryAction() },
                             tryToDropItemFunction = {},
                             tryToDismissHeroFunction = {},
                             tryToMoveHeroLeftFunction = {},
                             tryToMoveHeroRightFunction = {})
        addInputListenerWithSmallDelay()
    }

    private fun addInputListenerWithSmallDelay() {
        stage.addAction(Actions.sequence(Actions.delay(0.1f),
                                         Actions.addListener(listener, false)))
    }

    private fun createAndSetListener(openQuestLogFunction: () -> Unit,
                                     closeScreenFunction: () -> Unit,
                                     doActionFunction: () -> Unit,
                                     tryToDropItemFunction: () -> Unit,
                                     tryToDismissHeroFunction: () -> Unit,
                                     tryToMoveHeroLeftFunction: () -> Unit,
                                     tryToMoveHeroRightFunction: () -> Unit) {
        listener = InventoryScreenListener(stage,
                                           closeScreenFunction,
                                           openQuestLogFunction,
                                           doActionFunction,
                                           { selectPreviousHero() },
                                           { selectNextHero() },
                                           tryToMoveHeroLeftFunction,
                                           tryToMoveHeroRightFunction,
                                           { selectPreviousTable() },
                                           { selectNextTable() },
                                           tryToDropItemFunction,
                                           tryToDismissHeroFunction,
                                           { sortInventory() },
                                           { toggleTooltip() },
                                           { toggleCompare() },
                                           { cheatAddGold() },
                                           { cheatRemoveGold() })
    }

    private fun doCrystalTryAction() {
        inventoryUI.stopTablesScrolling()
        inventoryUI.doCrystalTryAction()
    }

    private fun doPreBattleAction() {
        inventoryUI.stopTablesScrolling()
        inventoryUI.doPreBattleAction()
    }

    private fun refuseActionDuringBattle() {
        inventoryUI.stopTablesScrolling()
        MessageDialog("This action is not allowed here during battle.").show(stage, AudioEvent.SE_MENU_ERROR)
    }

    private fun doAction() {
        inventoryUI.stopTablesScrolling()
        inventoryUI.doAction()
    }

    private fun selectPreviousHero() {
        inventoryUI.stopTablesScrolling()
        playSe(AudioEvent.SE_MENU_CURSOR)
        inventoryUI.updateSelectedHero { InventoryUtils.selectPreviousHero() }
    }

    private fun selectNextHero() {
        inventoryUI.stopTablesScrolling()
        playSe(AudioEvent.SE_MENU_CURSOR)
        inventoryUI.updateSelectedHero { InventoryUtils.selectNextHero() }
    }

    private fun moveHeroLeft() {
        moveHero({ gameData.party.canMoveHeroLeft(it) }, { gameData.party.moveHeroLeft(it) })
    }

    private fun moveHeroRight() {
        moveHero({ gameData.party.canMoveHeroRight(it) }, { gameData.party.moveHeroRight(it) })
    }

    private fun moveHero(canMoveHeroFunction: (HeroItem) -> Boolean, moveHeroFunction: (HeroItem) -> Unit) {
        inventoryUI.stopTablesScrolling()
        val selectedHero: HeroItem = InventoryUtils.getSelectedHero()
        if (canMoveHeroFunction.invoke(selectedHero)) {
            playSe(AudioEvent.SE_MENU_CONFIRM)
            moveHeroFunction.invoke(selectedHero)
            worldScreen.updateParty()
        } else {
            playSe(AudioEvent.SE_MENU_ERROR)
        }
    }

    private fun selectPreviousTable() {
        inventoryUI.stopTablesScrolling()
        playSe(AudioEvent.SE_MENU_CURSOR)
        inventoryUI.selectPreviousTable()
    }

    private fun selectNextTable() {
        inventoryUI.stopTablesScrolling()
        playSe(AudioEvent.SE_MENU_CURSOR)
        inventoryUI.selectNextTable()
    }

    private fun tryToDropItem() {
        inventoryUI.stopTablesScrolling()
        if (inventoryUI.doSecondaryAction()) return
        val itemsToDrop: Loot? = inventoryUI.getItemsToDrop()
        if (itemsToDrop != null) {
            playSe(AudioEvent.SE_DROP)
            worldScreen.dropItems(itemsToDrop)
        } else {
            playSe(AudioEvent.SE_MENU_ERROR)
        }
    }

    private fun tryToDismissHero() {
        val currentHero = InventoryUtils.getSelectedHero()
        if (gameData.party.isPlayer(currentHero.id)) {
            MessageDialog("You cannot dismiss the party leader.").show(stage, AudioEvent.SE_MENU_ERROR)
        } else if (currentHero.isAlive) {
            conversationDialog.loadConversation("dismiss_${currentHero.id}", currentHero.id)
            conversationDialog.show()
        } else {
            conversationDialog.loadConversation("bury_${currentHero.id}", currentHero.id)
            conversationDialog.show()
        }
    }

    private fun sortInventory() {
        inventoryUI.stopTablesScrolling()
        playSe(AudioEvent.SE_MENU_CONFIRM)
        gameData.inventory.sort()
        inventoryUI.reloadInventory()
    }

    private fun toggleTooltip() {
        inventoryUI.toggleTooltip()
    }

    private fun toggleCompare() {
        inventoryUI.toggleCompare()
    }

    private fun cheatAddGold() {
        if (preferenceManager.isDebugModeOn) {
            val inventory = gameData.inventory
            if (inventory.hasRoomForResource(ResourceType.GOLD.id)
                && inventory.hasRoomForResource(ResourceType.HERB.id)
                && inventory.hasRoomForResource(ResourceType.SPICE.id)
                && inventory.hasRoomForResource(ResourceType.GEMSTONE.id)
                && inventory.hasRoomForResource(ResourceType.LEATHER.id)
                && inventory.hasRoomForResource(ResourceType.WOOD.id)
                && inventory.hasRoomForResource(ResourceType.METAL.id)
                && inventory.hasRoomForResource("green_jelly")
                && inventory.hasRoomForResource("blue_jelly")
            ) {
                playSe(AudioEvent.SE_MENU_ERROR)
                gameData.party.gainXp(400)
                inventory.autoSetItem(InventoryDatabase.createInventoryItem(ResourceType.GOLD.id, 99))
                inventory.autoSetItem(InventoryDatabase.createInventoryItem(ResourceType.HERB.id, 10))
                inventory.autoSetItem(InventoryDatabase.createInventoryItem(ResourceType.SPICE.id, 10))
                inventory.autoSetItem(InventoryDatabase.createInventoryItem(ResourceType.GEMSTONE.id, 10))
                inventory.autoSetItem(InventoryDatabase.createInventoryItem(ResourceType.LEATHER.id, 10))
                inventory.autoSetItem(InventoryDatabase.createInventoryItem(ResourceType.WOOD.id, 10))
                inventory.autoSetItem(InventoryDatabase.createInventoryItem(ResourceType.METAL.id, 10))
                inventory.autoSetItem(InventoryDatabase.createInventoryItem("green_jelly", 10))
                inventory.autoSetItem(InventoryDatabase.createInventoryItem("blue_jelly", 10))
                inventory.autoSetItem(InventoryDatabase.createInventoryItem("yellow_jelly", 10))
                inventoryUI.reloadInventory()
            }
        }
    }

    private fun cheatRemoveGold() {
        if (preferenceManager.isDebugModeOn) {
            val inventory = gameData.inventory
            if (inventory.hasEnoughOfItem(ResourceType.GOLD.id, 1)) {
                playSe(AudioEvent.SE_MENU_ERROR)
                gameData.party.getAllHeroesAlive().forEach {
                    it.takeDamage(1)
                    it.currentSp -= 1
                }
                inventory.autoRemoveItem(ResourceType.GOLD.id, 1)
                inventoryUI.reloadInventory()
            }
        }
    }

}
