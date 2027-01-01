package nl.t64.cot.screens.battle.menu

import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.InputListener
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.actions.Actions
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import nl.t64.cot.Utils.gameData
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.components.battle.*
import nl.t64.cot.components.party.HeroItem
import nl.t64.cot.components.party.abilities.AbilityItem
import nl.t64.cot.components.party.abilities.BattleAbilityItem
import nl.t64.cot.components.party.abilities.Target
import nl.t64.cot.components.party.inventory.BattlePotionItem
import nl.t64.cot.components.party.inventory.BattleWeaponItem
import nl.t64.cot.components.party.inventory.InventoryGroup
import nl.t64.cot.components.party.inventory.InventoryItem
import nl.t64.cot.components.party.skills.SkillItemId
import nl.t64.cot.screens.battle.DelaySelection
import nl.t64.cot.screens.battle.ExpectedRecovery
import nl.t64.cot.screens.battle.HighlightedCost
import nl.t64.cot.screens.battle.TargetSelection
import nl.t64.cot.screens.battle.menu.listeners.*
import com.badlogic.gdx.scenes.scene2d.ui.List as GdxList


private const val AP_UNAVAILABLE: Int = 99
private const val MOVE_AP: Int = 1
private const val REST_AP: Int = 1
private const val CONFIRM_DELAY: Float = 0.5f

private const val ATTACK: String = "Attack"
private const val MOVE: String = "Move"
private const val PUSH_ON: String = "Push on"
private const val FLEE: String = "Flee"
private const val REST: String = "Rest"
private const val END_TURN: String = "End turn"
private const val BACK: String = "Back"

class BattleMenuManager(
    private val battleId: String,
    private val stage: Stage,
    private val menuBuilder: BattleMenuBuilder,
    private val turnManager: TurnManager,
    private val battleField: BattleField,
    private val livingEnemies: () -> List<EnemyItem>,
    private val currentParticipant: () -> Participant,
    private val visionSlots: () -> Int,
    private val targetSelection: TargetSelection,
    private val delaySelection: DelaySelection,
    private val highlightedCost: HighlightedCost,
    private val expectedRecovery: ExpectedRecovery,
    private val menuHandlers: BattleMenuHandlers
) {

    private val currentHero: HeroItem get() = currentParticipant.invoke().character as HeroItem
    private val canUseShield: Boolean get() = currentHero.getSkillById(SkillItemId.SHIELD).rank > 0
    private val canSwitchHero: Boolean get() = gameData.party.getAllHeroesAlive().size > 1

    private val menuStack: ArrayDeque<() -> Unit> = ArrayDeque()
    private var currentMenu: () -> Unit = {}
    private var currentTable: Table = Table()
    private var comparisonTable: Table = Table()
    private var advantageLegend: Table = Table()
    private var heroTitle: Table = Table()
    private var abilityPreviewPanel: Table = Table()
    private var mainMenuIndex: Int = 0
    private var heroMenuIndex: Int = 0
    private var attackMenuIndex: Int = 0
    private var lastActionMenuTurn: Int = -1
    private val lastTargetPerHero: MutableMap<String, Participant> = mutableMapOf()

    private lateinit var selectedPotion: BattlePotionItem

    private val preBattleMainMenuListener = SelectPreBattleListener(menuHandlers.cheatWinBattle, menuHandlers.openPauseMenu, menuHandlers.showInventoryScreenPreBattle, menuHandlers.showHelpScreen)
    private val actionMainMenuListener = SelectActionListener(menuHandlers.cheatWinBattle, menuHandlers.openPauseMenu, menuHandlers.showInventoryScreen, menuHandlers.showHelpScreen)
    private val preBattleEquipmentListener = SelectWeaponListener(menuHandlers.equipPreBattle, ::goBack, ::refuseInventoryScreen, menuHandlers.showHelpScreen, ::selectPreviousHero, ::selectNextHero)
    private val actionEquipmentListener = SelectWeaponListener(menuHandlers.equip, ::goBack, menuHandlers.showInventoryScreen, menuHandlers.showHelpScreen)
    private val preBattleHeroForPotionListener = SelectHeroListener(menuHandlers.heroIsSelectedForPrePotion, ::goBack, ::refuseInventoryScreen, menuHandlers.showHelpScreen)
    private val preBattlePreviewListener = SelectAttackListener(::anAttackIsSelectedInPreview, ::goBack, ::refuseInventoryScreen, menuHandlers.showHelpScreen, ::selectPreviousHero, ::selectNextHero)
    private val previewAttacksListener = SelectAttackListener(::anAttackIsSelectedInPreview, ::goBack, ::refuseInventoryScreen, menuHandlers.showHelpScreen)
    private val actionAttackListener = SelectAttackListener(::anAttackIsSelectedInAttackList, ::goBack, menuHandlers.showInventoryScreen, menuHandlers.showHelpScreen)
    private val actionSpecialListener = SelectAttackListener(::aSpecialIsSelectedInSpecialList, ::goBack, menuHandlers.showInventoryScreen, menuHandlers.showHelpScreen)
    private val previewTargetListener = SelectTargetListener(targetSelection, { _, _ -> handleEscape(::goBack) }, ::goBack, ::refuseInventoryScreen, menuHandlers.showHelpScreen, ::showAbilityPreview)
    private val actionAttackTargetListener = SelectTargetListener(targetSelection, ::aTargetIsSelectedForAttack, ::goBack, menuHandlers.showInventoryScreen, menuHandlers.showHelpScreen, ::showAbilityPreview)
    private val actionSpecialTargetListener = SelectTargetListener(targetSelection, ::aTargetIsSelectedForSpecial, ::goBack, menuHandlers.showInventoryScreen, menuHandlers.showHelpScreen, ::showAbilityPreview)
    private val actionMoveListener = SelectMoveListener(::moveHeroLeft, ::moveHeroRight, menuHandlers.confirmMovement, ::goBack, menuHandlers.showInventoryScreen, menuHandlers.showHelpScreen)
    private val stealthMovementListener = SelectMoveListener(battleField::moveHeroLeftWithStealth, battleField::moveHeroRightWithStealth, menuHandlers.confirmStealthMovement, battleField::cancelMovement, ::refuseInventoryScreen, menuHandlers.showHelpScreen)
    private val actionDelayListener = SelectMoveListener(delaySelection::waitOneTurnLess, delaySelection::waitOneTurnMore, ::confirmDelay, ::goBack, menuHandlers.showInventoryScreen, menuHandlers.showHelpScreen)
    private val preBattlePotionListener = SelectPotionListener(::aPotionIsSelectedInPreBattle, ::goBack, ::refuseInventoryScreen, menuHandlers.showHelpScreen)
    private val actionPotionListener = SelectPotionListener(menuHandlers.showConfirmPotionDialog, ::goBack, menuHandlers.showInventoryScreen, menuHandlers.showHelpScreen)

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    fun openPreBattleMenu() {
        mainMenuIndex = 0
        openRootMenu(::showPreBattleTable)
    }

    fun openStealthMovementMenu() {
        openRootMenu(::showStealthMovementTable)
    }

    fun possibleOpenActionMenu() {
        if (currentTable.hasParent()) return
        possibleResetCursorForNewTurn()
        openRootMenu(::showActionTable)
    }

    fun confirmPotionForSelectedHero() {
        heroMenuIndex = currentSelectedIndex
        menuHandlers.showConfirmPotionDialogPreBattle(selectedPotion)
    }

    fun goBack() {
        openMenu(menuStack.removeLast())
    }

    fun reopenCurrentMenu() {
        openMenu(currentMenu)
    }

    fun clearExpectedChanges() {
        highlightedCost.clear()
        targetSelection.clearExpectedHpChange()
        expectedRecovery.clear()
    }

    fun closeMenu() {
        clearMenu()
        stage.keyboardFocus = null
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    private fun refuseInventoryScreen() {
        playSe(AudioEvent.SE_MENU_ERROR)
    }

    private fun possibleResetCursorForNewTurn() {
        if (lastActionMenuTurn == turnManager.amountOfTurns) return
        lastActionMenuTurn = turnManager.amountOfTurns
        mainMenuIndex = 0
    }

    private fun selectPreviousHero() {
        selectHero(-1)
    }

    private fun selectNextHero() {
        selectHero(1)
    }

    private fun selectHero(offset: Int) {
        if (!canSwitchHero) return

        val heroes: List<HeroItem> = gameData.party.getAllHeroesAlive()
        val selectedHero: HeroItem = heroes[(heroes.indexOf(currentHero) + offset).mod(heroes.size)]
        heroMenuIndex = turnManager.getOnlyHeroes().indexOfFirst { it.character == selectedHero }
        playSe(AudioEvent.SE_MENU_CURSOR)
        menuHandlers.switchPreBattleHero.invoke(selectedHero)
    }

    private fun aPotionIsSelectedInPreBattle(potion: BattlePotionItem) {
        selectedPotion = potion
        openSubMenu(::showHeroTable)
    }

    private fun anAttackIsSelectedInPreview(attack: BattleAbilityItem) {
        openSubMenuFromAttackMenu { showPreviewTargetSelection(attack) }
    }

    private fun anAttackIsSelectedInAttackList(attack: BattleAbilityItem) {
        openTargetSelectionOrRefuse(attack, actionAttackTargetListener)
    }

    private fun aSpecialIsSelectedInSpecialList(special: BattleAbilityItem) {
        openTargetSelectionOrRefuse(special, actionSpecialTargetListener)
    }

    private fun openTargetSelectionOrRefuse(ability: BattleAbilityItem, targetListener: SelectTargetListener) {
        if (getAvailableTargetsFor(ability).isEmpty()) {
            playSe(AudioEvent.SE_MENU_ERROR)
        } else {
            openSubMenuFromAttackMenu { showTargetSelection(ability, targetListener) }
        }
    }

    private fun aTargetIsSelectedForAttack(attack: BattleAbilityItem, target: Participant) {
        lastTargetPerHero[currentHero.name] = target
        menuHandlers.attack.invoke(attack, target)
    }

    private fun aTargetIsSelectedForSpecial(special: BattleAbilityItem, target: Participant) {
        if (special.abilityItem.target != Target.SELF && !special.isTargetingAll()) {
            lastTargetPerHero[currentHero.name] = target
        }
        menuHandlers.useSpecial.invoke(special, target)
    }

    private fun moveHeroLeft() {
        battleField.moveHeroLeft()
        showMoveCost()
    }

    private fun moveHeroRight() {
        battleField.moveHeroRight()
        showMoveCost()
    }

    private fun showMoveCost() {
        val moveAction = MoveAction(battleField, currentParticipant.invoke())
        highlightedCost.changeTo(moveAction.apCost, swappedAllies = moveAction.shiftedAllies.map { it.character })
    }

    private fun confirmDelay() {
        if (delaySelection.turnsToWait == 0) {
            handleEscape(::goBack)
        } else {
            handleEnter { menuHandlers.delayTurnConfirmed.invoke(delaySelection.turnsToWait) }
        }
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    private fun showPreBattleTable() {
        val options: List<BattleMenuOption> = createPreBattleOptions()
        showTable(menuBuilder.createButtonTablePreBattle(options, mainMenuIndex), preBattleMainMenuListener)
    }

    private fun showStealthMovementTable() {
        battleField.setStartingSpace()
        val stealthMovementTable: Table =
            menuBuilder.createButtonTableStealthMovement(currentParticipant.invoke().character.name,
                                                         battleField.getFreeStealthStepsForHero())
        showTable(stealthMovementTable, stealthMovementListener)
    }

    private fun showHeroTable() {
        val heroTable: Table = menuBuilder.createButtonTableHero(turnManager.getOnlyHeroes(), heroMenuIndex)
        showTable(heroTable, preBattleHeroForPotionListener)
        showPotionEffectOnHighlightedHero()
        onHighlightChange(::showPotionEffectOnHighlightedHero)
    }

    private fun showPotionEffectOnHighlightedHero() {
        val highlightedHero: String = currentList.selected as String
        expectedRecovery.clear()
        if (highlightedHero != BACK) {
            showPotionEffect(selectedPotion, turnManager.getParticipant(highlightedHero), potionAp = 0)
        }
    }

    private fun showPotionEffect(potion: BattlePotionItem, drinker: Participant, potionAp: Int) {
        val potionAction = PotionAction(drinker, potion, potionAp)
        val (canDrink, _) = potionAction.isAble()
        if (!canDrink) return

        if (potionAction.isAdrenaline) {
            expectedRecovery.changeTo(drinker.character, ap = potionAction.gainedApAfterCost)
        } else {
            highlightedCost.changeTo(potionAp)
            expectedRecovery.changeTo(drinker.character, hp = potion.inventoryItem.hp, sp = potion.inventoryItem.sp)
        }
    }

    private fun showDelayTable() {
        delaySelection.startWithin(getParticipantsToWaitFor().size)
        showTable(menuBuilder.createButtonTableDelay(), actionDelayListener)
    }

    private fun showActionTable() {
        battleField.cancelMovement()
        battleField.resetStartingSpace()
        val areEnemiesInRange: Boolean = battleField.getTargetableEnemiesForActingHero().isNotEmpty()
        val options: List<BattleMenuOption> = createActionOptions(areEnemiesInRange)
        moveCursorToUsableOption(options, areEnemiesInRange)
        showTable(menuBuilder.createButtonTableAction(options, mainMenuIndex), actionMainMenuListener)
        showEffectOfHighlightedOption()
        onHighlightChange(::showEffectOfHighlightedOption)
    }

    private fun showEffectOfHighlightedOption() {
        val highlightedOption: BattleMenuOption = currentList.selected as BattleMenuOption
        highlightedCost.clear()
        expectedRecovery.clear()
        when (highlightedOption.name) {
            PUSH_ON -> showPushOnEffect(currentParticipant.invoke())
            FLEE -> showFleeEffect(currentParticipant.invoke())
            REST -> showRestEffect(currentParticipant.invoke())
        }
    }

    private fun showPushOnEffect(participant: Participant) {
        val canPushOn: Boolean = PushOnAction(participant).isUnable() == null
        if (canPushOn) {
            highlightedCost.changeTo(apCost = 0, spCost = participant.pushOnSp)
            expectedRecovery.changeTo(participant.character, ap = PUSH_ON_AP)
        }
    }

    private fun showFleeEffect(participant: Participant) {
        val fleeAction = FleeAction(participant, battleId)
        val (canFlee, _) = fleeAction.isAble()
        if (canFlee) {
            highlightedCost.changeTo(fleeAction.apCost)
        }
    }

    private fun showRestEffect(participant: Participant) {
        val restAction = RestAction(participant)
        val (canRest, _) = restAction.isAble()
        if (canRest) {
            highlightedCost.changeTo(restAction.apCost)
            expectedRecovery.changeTo(participant.character, hp = restAction.recoveredHp)
        }
    }

    private fun showMoveTable() {
        battleField.setStartingSpace()
        showTable(menuBuilder.createButtonTableMove(), actionMoveListener)
    }

    private fun showPreBattlePreviewTable() {
        val abilities: List<BattleAbilityItem> = createPreviewAbilities()
        moveCursorToUsableAbility(abilities)
        val previewTable: Table = menuBuilder.createButtonTableAttackPreBattle(abilities, attackMenuIndex)
        showAbilityTable(previewTable, preBattlePreviewListener)
        showHeroTitle(previewTable, canSwitchHero)
    }

    private fun showPreviewAttackTable() {
        val abilities: List<BattleAbilityItem> = createPreviewAbilities()
        moveCursorToUsableAbility(abilities)
        showAbilityTable(menuBuilder.createButtonTableAttack(abilities, attackMenuIndex), previewAttacksListener)
    }

    private fun showAttackTable() {
        val abilities: List<BattleAbilityItem> = createAttackAbilities()
        moveCursorToUsableAbility(abilities)
        showAbilityTable(menuBuilder.createButtonTableAttack(abilities, attackMenuIndex), actionAttackListener)
    }

    private fun showSpecialTable() {
        val abilities: List<BattleAbilityItem> = createSpecialAbilities()
        moveCursorToUsableAbility(abilities)
        showAbilityTable(menuBuilder.createButtonTableSpecial(abilities, attackMenuIndex), actionSpecialListener)
    }

    private fun showAbilityTable(table: Table, listener: SelectAttackListener) {
        showTable(table, listener)
        showHighlightedAbility()
        onHighlightChange(::showHighlightedAbility)
    }

    private fun onHighlightChange(action: () -> Unit) {
        currentList.addListener(object : ChangeListener() {
            override fun changed(event: ChangeEvent, actor: Actor) {
                action.invoke()
            }
        })
    }

    private fun showHighlightedAbility() {
        val highlightedAbility: BattleAbilityItem = currentList.selected as BattleAbilityItem
        targetSelection.clear()
        highlightedCost.clear()
        if (highlightedAbility.name != BACK) {
            highlight(highlightedAbility)
        }
    }

    private fun showPreviewTargetSelection(selectedAttack: BattleAbilityItem) {
        choosePreviewTargetOf(selectedAttack)
        previewTargetListener.setSelectedAbility(selectedAttack)
        showTable(menuBuilder.createButtonTablePreviewTarget(targetSelection.canSelectOther), previewTargetListener)
        showAbilityPreview(selectedAttack, targetSelection.selectedTarget)
    }

    private fun showAbilityPreview(ability: BattleAbilityItem, selectedTarget: Participant) {
        ability.target = selectedTarget
        targetSelection.showExpectedHpChange(ability.calculateExpectedHpChange())
        abilityPreviewPanel.remove()
        abilityPreviewPanel = menuBuilder.createAbilityPreviewPanel(ability.createPreviewMessage(), currentTable)
        stage.addActor(abilityPreviewPanel)
    }

    private fun showTargetSelection(ability: BattleAbilityItem, targetListener: SelectTargetListener) {
        chooseTargetOf(ability)
        targetListener.setSelectedAbility(ability)
        showTable(menuBuilder.createButtonTableTarget(targetSelection.canSelectOther), targetListener)
        currentTable.addAction(Actions.delay(CONFIRM_DELAY))
        showAbilityPreview(ability, targetSelection.selectedTarget)
    }

    private fun choosePreviewTargetOf(attack: BattleAbilityItem) {
        targetSelection.chooseOneOf(getEnemiesFromLeftToRight(), previousTarget = null)
        highlight(attack)
    }

    private fun chooseTargetOf(ability: BattleAbilityItem) {
        val availableTargets: List<Participant> = getAvailableTargetsFor(ability)
        if (ability.isTargetingAll()) {
            targetSelection.chooseAllOf(availableTargets)
        } else {
            targetSelection.chooseOneOf(availableTargets, lastTargetPerHero[currentHero.name])
        }
        highlight(ability)
    }

    private fun BattleAbilityItem.isTargetingAll(): Boolean {
        return this.abilityItem.target == Target.ALL_ALLIES || this.abilityItem.target == Target.ALL_ENEMIES
    }

    private fun getAvailableTargetsFor(ability: BattleAbilityItem): List<Participant> {
        return when (ability.abilityItem.target) {
            Target.SELF -> listOf(currentParticipant.invoke())
            Target.SELF_OR_ALLY -> getHeroesFromLeftToRight()
            Target.ALLY_ANYWHERE, Target.ALL_ALLIES -> getHeroesFromLeftToRight().filterNot { it == currentParticipant.invoke() }
            Target.ALLY_RANGE_3, Target.ALLY_NEAR -> getHeroSpacesInRangeOf(ability).mapNotNull { battleField.heroSpaces[it] }
            Target.ENEMY_ANYWHERE, Target.ALL_ENEMIES -> getEnemiesFromLeftToRight()
            Target.ENEMY_RANGE_4, Target.ENEMY -> getEnemySpacesInRangeOf(ability).sorted().mapNotNull { battleField.enemySpaces[it] }
            Target.AREA -> TODO()
        }
    }

    private fun highlight(ability: BattleAbilityItem) {
        targetSelection.showRange(getEnemySpacesInRangeOf(ability), getHeroSpacesInRangeOf(ability))
        val isOnlyShortOnResources: Boolean = ability.hasEnoughApSp() && !ability.hasEnoughResources()
        if (ability.isWeaponAllowed() && !isOnlyShortOnResources) {
            highlightedCost.changeTo(ability.ap, ability.sp)
        }
    }

    private fun getEnemySpacesInRangeOf(ability: BattleAbilityItem): List<Int> {
        return when (ability.abilityItem.target) {
            Target.ENEMY -> battleField.getWeaponRangeOfActingHero()
            Target.ENEMY_RANGE_4 -> battleField.getRangeOfActingHero(4)
            else -> emptyList()
        }
    }

    private fun getHeroSpacesInRangeOf(ability: BattleAbilityItem): List<Int> {
        return when (ability.abilityItem.target) {
            Target.ALLY_RANGE_3 -> battleField.getAllySpacesInRangeOfActingHero(3)
            Target.ALLY_NEAR -> battleField.getAllySpacesInRangeOfActingHero(1)
            else -> emptyList()
        }
    }

    private fun getHeroesFromLeftToRight(): List<Participant> {
        return battleField.heroSpaces.filterNotNull()
    }

    private fun getEnemiesFromLeftToRight(): List<Participant> {
        return battleField.enemySpaces.filterNotNull()
    }

    private fun showPreBattlePotionTable() {
        showPotionTable(preBattlePotionListener)
    }

    private fun showActionPotionTable() {
        showPotionTable(actionPotionListener)
        showEffectOfHighlightedPotion()
        onHighlightChange(::showEffectOfHighlightedPotion)
    }

    private fun showEffectOfHighlightedPotion() {
        val highlightedPotion: BattlePotionItem = currentList.selected as BattlePotionItem
        highlightedCost.clear()
        expectedRecovery.clear()
        if (highlightedPotion.name != BACK) {
            showPotionEffect(highlightedPotion, currentParticipant.invoke(), POTION_AP)
        }
    }

    private fun showPotionTable(potionListener: SelectPotionListener) {
        val potions: List<InventoryItem> = gameData.inventory.getAllOf(InventoryGroup.POTION)
            .filter { it.name.contains(" Potion") }
        showTable(menuBuilder.createButtonTablePotion(potions), potionListener)
    }

    private fun showPreBattleWeaponTable() {
        val equipment: List<InventoryItem> = currentHero.getAllWeaponsAbleToEquip() + currentHero.getAllShieldsAbleToEquip()
        val weaponTable: Table = menuBuilder.createButtonTableWeaponPreBattle(equipment, currentHero.getEquippedWeaponAndShield(), canUseShield)
        showWeaponTable(weaponTable, preBattleEquipmentListener, isPreBattle = true)
    }

    private fun showActionWeaponTable() {
        val weapons: List<InventoryItem> = currentHero.getAllWeaponsAbleToEquip()
        val weaponTable: Table = menuBuilder.createButtonTableWeapon(weapons, currentHero.getEquippedWeaponAndShield())
        showWeaponTable(weaponTable, actionEquipmentListener, isPreBattle = false)
    }

    private fun showWeaponTable(
        weaponTable: Table,
        weaponListener: SelectWeaponListener,
        isPreBattle: Boolean
    ) {
        showTable(weaponTable, weaponListener)
        weaponTable.addAction(Actions.delay(CONFIRM_DELAY))
        advantageLegend = menuBuilder.createAdvantageLegend(weaponTable)
        stage.addActor(advantageLegend)
        showHeroTitle(weaponTable, isPreBattle && canSwitchHero)
        showHighlightedEquipment(isPreBattle)
        onHighlightChange { showHighlightedEquipment(isPreBattle) }
    }

    private fun showHeroTitle(menuTable: Table, isHeroSwitchable: Boolean) {
        heroTitle = menuBuilder.createHeroTitle(currentHero.name, isHeroSwitchable, menuTable)
        stage.addActor(heroTitle)
    }

    private fun showHighlightedEquipment(isPreBattle: Boolean) {
        val highlighted: BattleWeaponItem = currentList.selected as BattleWeaponItem
        val comparison: EquipmentComparison = createComparison(highlighted, isPreBattle)
        comparisonTable.remove()
        comparisonTable = menuBuilder.createComparisonTable(comparison, currentTable)
        stage.addActor(comparisonTable)
        highlightedCost.changeTo(comparison.apCost)
        showRangeOf(comparison.weaponAfterSwitch)
    }

    private fun createComparison(highlighted: BattleWeaponItem, isPreBattle: Boolean): EquipmentComparison {
        return EquipmentComparison(
            currentWeapon = currentHero.getInventoryItem(InventoryGroup.WEAPON),
            currentShield = currentHero.getInventoryItem(InventoryGroup.SHIELD),
            highlighted = highlighted,
            itemToAlsoUnequip = currentHero.getReplaceableItemIncompatibleWith(highlighted.inventoryItem),
            enemies = livingEnemies.invoke(),
            canUseShield = canUseShield,
            isPreBattle = isPreBattle
        )
    }

    private fun showRangeOf(weapon: InventoryItem?) {
        val enemySpacesInRange: List<Int> = weapon?.let { battleField.getRangeOfActingHeroWith(it) }.orEmpty()
        targetSelection.showRange(enemySpacesInRange, heroSpacesInRange = emptyList())
    }

    private fun HeroItem.getEquippedWeaponAndShield(): List<InventoryItem> {
        return listOfNotNull(this.getInventoryItem(InventoryGroup.WEAPON), this.getInventoryItem(InventoryGroup.SHIELD))
    }

    private fun HeroItem.getAllWeaponsAbleToEquip(): List<InventoryItem> {
        return gameData.inventory.getAllOf(InventoryGroup.WEAPON)
            .filter { this.createMessageIfHeroHasNotEnoughFor(it) == null }
    }

    private fun HeroItem.getAllShieldsAbleToEquip(): List<InventoryItem> {
        return gameData.inventory.getAllOf(InventoryGroup.SHIELD)
            .filter { this.createMessageIfHeroHasNotEnoughFor(it) == null }
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    private fun createPreBattleOptions(): List<BattleMenuOption> {
        return listOf(
            // @formatter:off
            BattleMenuOption("Party preparation", "", true, menuHandlers.showInventoryScreenPreBattle),
            BattleMenuOption("Select equipment",  "", true, { openSubMenuFromMainMenu(::showPreBattleWeaponTable) }),
            BattleMenuOption("Drink potion",      "", true, { openSubMenuFromMainMenu(::showPreBattlePotionTable) }),
            BattleMenuOption("Preview attacks",   "", true, { openSubMenuFromMainMenu(::showPreBattlePreviewTable) }),
            BattleMenuOption("Start battle",      "", true, menuHandlers.startBattle)
            // @formatter:on
        )
    }

    private fun createActionOptions(areEnemiesInRange: Boolean): List<BattleMenuOption> {
        val participant: Participant = currentParticipant.invoke()
        val currentAp: Int = participant.currentAP
        val currentSp: Int = participant.character.currentSp
        val shownAp: Int = maxOf(1, currentAp)
        val pushOnSp: Int = participant.pushOnSp
        val fleeAp: Int = maxOf(shownAp, participant.maximumAP)

        val canAttack: Boolean = currentAp >= participant.getCheapestUsableAttackAp(areEnemiesInRange)
        val attackApLabel: String = participant.getCheapestAttackAp().toApLabel()

        val canUseSpecial: Boolean = currentAp >= participant.getCheapestUsableSpecialAp()
        val specialApLabel: String = participant.getCheapestSpecialAp().toApLabel()

        val canMove: Boolean = battleField.getModifiedApForHero() > 0 && currentAp >= MOVE_AP
        val canSwitchEquipment: Boolean = currentAp >= SWITCH_WEAPON_AP && currentHero.hasEquipmentToSwitch()
        val canDrinkPotion: Boolean = currentAp >= POTION_AP
        val canDelayTurn: Boolean = currentAp >= 1 && getParticipantsToWaitFor().isNotEmpty()
        val canPushOn: Boolean = currentSp >= pushOnSp && !participant.isPerforming && !participant.hasFailedToFlee && !participant.isGuarding
        val canFlee: Boolean = currentAp >= fleeAp
        val canRest: Boolean = currentAp >= REST_AP

        return listOf(
            // @formatter:off
            BattleMenuOption(ATTACK,       attackApLabel,          canAttack,          { openSubMenuFromMainMenu(::showAttackTable) }),
            BattleMenuOption("Special",    specialApLabel,         canUseSpecial,      { openSubMenuFromMainMenu(::showSpecialTable) }),
            BattleMenuOption(MOVE,         "1+ AP",                canMove,            { openSubMenuFromMainMenu(::showMoveTable) }),
            BattleMenuOption("Equipment",  "$SWITCH_WEAPON_AP AP", canSwitchEquipment, { openSubMenuFromMainMenu(::showActionWeaponTable) }),
            BattleMenuOption("Potion",     "$POTION_AP AP",        canDrinkPotion,     { openSubMenuFromMainMenu(::showActionPotionTable) }),
            BattleMenuOption("Delay turn", "",                     canDelayTurn,       { openSubMenuFromMainMenu(::showDelayTable) }),
            BattleMenuOption(PUSH_ON,      "$pushOnSp SP",         canPushOn,          menuHandlers.tryPushOn),
            BattleMenuOption(FLEE,         "$fleeAp AP",           canFlee,            menuHandlers.showFleeDialog),
            BattleMenuOption("Preview",    "",                     true,               { openSubMenuFromMainMenu(::showPreviewAttackTable) }),
            BattleMenuOption("Party",      "",                     true,               menuHandlers.showInventoryScreen),
            BattleMenuOption(REST,         "$shownAp AP",          canRest,            menuHandlers.showConfirmRestDialog),
            BattleMenuOption(END_TURN,     "",                     true,               menuHandlers.endTurn)
            // @formatter:on
        )
    }

    private fun HeroItem.hasEquipmentToSwitch(): Boolean {
        return this.getEquippedWeaponAndShield().isNotEmpty() || this.getAllWeaponsAbleToEquip().isNotEmpty()
    }

    private fun Int.toApLabel(): String {
        return if (this == AP_UNAVAILABLE) "" else "$this+ AP"
    }

    private fun createPreviewAbilities(): List<BattleAbilityItem> {
        val participant: Participant = currentParticipant.invoke()
        val abilities: List<BattleAbilityItem> = participant.getBattleAbilities()
            .filterNot { it.abilityItem.isSpecial }
            .map { it.createCopyForPreview() }
        return abilities + createBackButton(participant)
    }

    private fun createAttackAbilities(): List<BattleAbilityItem> {
        val participant: Participant = currentParticipant.invoke()
        val abilities: List<BattleAbilityItem> = participant.getBattleAbilities()
            .filterNot { it.abilityItem.isSpecial }
        return abilities + createBackButton(participant)
    }

    private fun createSpecialAbilities(): List<BattleAbilityItem> {
        val participant: Participant = currentParticipant.invoke()
        val abilities: List<BattleAbilityItem> = participant.getBattleAbilities()
            .filter { it.abilityItem.isSpecial }
        return abilities + createBackButton(participant)
    }

    private fun createBackButton(participant: Participant): BattleAbilityItem {
        return object : BattleAbilityItem(AbilityItem(name = BACK), participant) {
            override fun createCopyForPreview(): BattleAbilityItem = this
            override fun createPreviewMessage(): String = ""
            override fun handleSuccess(attackData: AttackData) {}
        }
    }

    private fun moveCursorToUsableAbility(abilities: List<BattleAbilityItem>) {
        if (attackMenuIndex > abilities.lastIndex || !abilities[attackMenuIndex].isSelectable()) {
            attackMenuIndex = abilities.indexOfFirst { it.isSelectable() }
        }
    }

    private fun BattleAbilityItem.isSelectable(): Boolean {
        return name == BACK || isUsable()
    }

    private fun moveCursorToUsableOption(options: List<BattleMenuOption>, areEnemiesInRange: Boolean) {
        if (!areEnemiesInRange && options[mainMenuIndex].name == ATTACK) {
            mainMenuIndex = options.indexOfFirst { it.name == MOVE }
        }
        if (isOutOfAp()) {
            mainMenuIndex = options.indexOfFirst { it.name == END_TURN }
        } else if (!options[mainMenuIndex].isEnabled) {
            mainMenuIndex = options.indexOfFirst { it.isEnabled }
        }
    }

    private fun isOutOfAp(): Boolean {
        return currentParticipant.invoke().currentAP <= 0
    }

    private fun getParticipantsToWaitFor(): List<Participant> {
        return turnManager.getParticipantsToWaitFor(visionSlots.invoke())
    }

    private fun Participant.getCheapestUsableAttackAp(areEnemiesInRange: Boolean): Int {
        if (!areEnemiesInRange) return AP_UNAVAILABLE
        return getAvailableAttacks().filter { it.hasEnoughApSp() }.getCheapestAp()
    }

    private fun Participant.getCheapestUsableSpecialAp(): Int {
        return getAvailableSpecials().filter { it.hasEnoughApSp() }.getCheapestAp()
    }

    private fun Participant.getCheapestAttackAp(): Int {
        return getAvailableAttacks().getCheapestAp()
    }

    private fun Participant.getCheapestSpecialAp(): Int {
        return getAvailableSpecials().getCheapestAp()
    }

    private fun Participant.getAvailableAttacks(): List<BattleAbilityItem> {
        return getBattleAbilities().filter { !it.abilityItem.isSpecial && it.isWeaponAllowed() }
    }

    private fun Participant.getAvailableSpecials(): List<BattleAbilityItem> {
        return getBattleAbilities().filter { it.abilityItem.isSpecial && it.isWeaponAllowed() }
    }

    private fun List<BattleAbilityItem>.getCheapestAp(): Int {
        return this.minOfOrNull { it.minimumAp } ?: AP_UNAVAILABLE
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    private fun openRootMenu(menu: () -> Unit) {
        menuStack.clear()
        openMenu(menu)
    }

    private fun openSubMenuFromMainMenu(menu: () -> Unit) {
        mainMenuIndex = currentSelectedIndex
        openSubMenu(menu)
    }

    private fun openSubMenuFromAttackMenu(menu: () -> Unit) {
        attackMenuIndex = currentSelectedIndex
        openSubMenu(menu)
    }

    private fun openSubMenu(menu: () -> Unit) {
        playSe(AudioEvent.SE_MENU_CONFIRM)
        menuStack.addLast(currentMenu)
        openMenu(menu)
    }

    private fun openMenu(menu: () -> Unit) {
        clearMenu()
        currentMenu = menu
        menu.invoke()
    }

    private fun clearMenu() {
        removeTables()
        targetSelection.clear()
        delaySelection.clear()
        highlightedCost.clear()
        expectedRecovery.clear()
    }

    private fun removeTables() {
        currentTable.remove()
        comparisonTable.remove()
        advantageLegend.remove()
        heroTitle.remove()
        abilityPreviewPanel.remove()
    }

    private fun showTable(table: Table, listener: InputListener) {
        currentTable = table
        stage.addActor(table)
        table.addListener(listener)
        stage.keyboardFocus = table.getFocusableMenuActor()
    }

    private val currentSelectedIndex: Int get() = currentList.selectedIndex
    private val currentList: GdxList<*> get() = currentTable.getFocusableMenuActor() as GdxList<*>

}
