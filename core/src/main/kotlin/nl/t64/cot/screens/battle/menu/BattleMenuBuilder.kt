package nl.t64.cot.screens.battle.menu

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.ui.Image
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle
import com.badlogic.gdx.scenes.scene2d.ui.List.ListStyle
import com.badlogic.gdx.scenes.scene2d.ui.Skin
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.utils.Drawable
import ktx.assets.disposeSafely
import nl.t64.cot.Utils
import nl.t64.cot.components.battle.Participant
import nl.t64.cot.components.battle.SWITCH_WEAPON_AP
import nl.t64.cot.components.battle.WeaponAdvantage
import nl.t64.cot.components.party.abilities.BattleAbilityItem
import nl.t64.cot.components.party.inventory.BattlePotionItem
import nl.t64.cot.components.party.inventory.BattleWeaponItem
import nl.t64.cot.components.party.inventory.InventoryGroup
import nl.t64.cot.components.party.inventory.InventoryItem
import nl.t64.cot.removeColorCoding
import nl.t64.cot.screens.FontProvider
import nl.t64.cot.screens.battle.AdvantageImageBuilder
import nl.t64.cot.toDrawable
import com.badlogic.gdx.scenes.scene2d.ui.List as GdxList


private const val MINIMUM_EQUIPMENT_LINE_LENGTH: Int = 24
private const val DURABILITY_COLUMN_WIDTH: Int = 7
private const val FIRST_LETTER_OVERHANG: Float = 4f
private const val HERO_TITLE_HORIZONTAL_PADDING: Float = 10f
private const val LEGEND_HORIZONTAL_PADDING: Float = 10f
private const val LEGEND_VERTICAL_PADDING: Float = 7f
private const val LEGEND_ENTRY_SPACING: Float = 6f
private const val ABILITY_PREVIEW_GAP: Float = 60f
private const val BATTLE_FIELD_TOP: Float = 194f
private const val TURN_ORDER_BOTTOM: Float = 984f

class BattleMenuBuilder(
    private val advantageImageBuilder: AdvantageImageBuilder
) {

    private val tableSkin: Skin = createSkin()
    private val combined: Drawable = Utils.createCombinedDrawable(Utils.createTransparency(),
                                                                  Utils.createFullBorderWhite())
    private val comparisonBuilder = EquipmentComparisonBuilder(combined, advantageImageBuilder)
    private val menuTop: Float get() = Gdx.graphics.height * 0.85f

    fun dispose() {
        tableSkin.disposeSafely()
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    fun createButtonTablePreBattle(options: List<BattleMenuOption>, selectedIndex: Int): Table {
        return createStyledEmptyList<BattleMenuOption>()
            .fillWith(options.toTypedArray(), selectedIndex)
            .toPreBattleTable()
    }

    fun createButtonTableHero(heroes: List<Participant>, selectedIndex: Int): Table {
        return createStyledEmptyList<String>().fillWithHeroes(heroes, selectedIndex).toHeroTable()
    }

    fun createButtonTableAction(options: List<BattleMenuOption>, selectedIndex: Int): Table {
        return createStyledEmptyList<BattleMenuOption>()
            .fillWith(options.toTypedArray(), selectedIndex)
            .toActionTable()
    }

    fun createButtonTableAttackPreBattle(abilities: List<BattleAbilityItem>, selectedIndex: Int): Table {
        return createSelectionTable().apply {
            add("Select Attack:").padBottom(10f).row()
            finishBelowHeroTitle(createStyledEmptyList<BattleAbilityItem>().fillWith(abilities.toTypedArray(), selectedIndex))
        }
    }

    fun createButtonTableAttack(abilities: List<BattleAbilityItem>, selectedIndex: Int): Table {
        return createStyledEmptyList<BattleAbilityItem>()
            .fillWith(abilities.toTypedArray(), selectedIndex)
            .toAttackTable()
    }

    fun createButtonTableSpecial(abilities: List<BattleAbilityItem>, selectedIndex: Int): Table {
        return createStyledEmptyList<BattleAbilityItem>()
            .fillWith(abilities.toTypedArray(), selectedIndex)
            .toSpecialTable()
    }

    fun createButtonTableMove(): Table {
        return createSelectionTable().apply {
            add("Move left or right and confirm.")
            placeAboveBattleField()
        }
    }

    fun createButtonTableStealthMovement(heroName: String, stealthSteps: Int): Table {
        return createSelectionTable().apply {
            add("Take position: $heroName - Stealth $stealthSteps").padBottom(5f).row()
            add("Move left or right and confirm.")
            placeAboveBattleField()
        }
    }

    fun createButtonTableTarget(canSelectOther: Boolean): Table {
        return createSelectionTable().apply {
            add(if (canSelectOther) "Select your target and confirm." else "Confirm your target.")
            placeAboveBattleField()
        }
    }

    fun createButtonTablePreviewTarget(canSelectOther: Boolean): Table {
        return createSelectionTable().apply {
            add(if (canSelectOther) "Select your target." else "Attack preview")
            placeAboveBattleField()
        }
    }

    fun createAbilityPreviewPanel(previewMessage: String, targetTable: Table): AbilityPreviewPanel {
        return AbilityPreviewPanel(previewMessage).apply {
            x = (Gdx.graphics.width - width) / 2f
            placeBelowOrOver(targetTable)
        }
    }

    fun createButtonTableDelay(): Table {
        return createSelectionTable().apply {
            add("Select how long to delay and confirm.")
            placeAboveBattleField()
        }
    }

    fun createButtonTablePotion(potions: List<InventoryItem>): Table {
        return createStyledEmptyList<BattlePotionItem>().fillWithPotions(potions).toPotionTable()
    }

    fun createButtonTableWeaponPreBattle(equipment: List<InventoryItem>, equippedItems: List<InventoryItem>, canUseShield: Boolean): Table {
        val title: String = if (canUseShield) "Select Weapon or Shield:" else "Select Weapon:"
        return createEquipmentTable(title, equipment, equippedItems)
    }

    fun createButtonTableWeapon(weapons: List<InventoryItem>, equippedItems: List<InventoryItem>): Table {
        return createEquipmentTable("Select Weapon: ($SWITCH_WEAPON_AP AP)", weapons, equippedItems)
    }

    fun createHeroTitle(heroName: String, canSwitchHero: Boolean, menuTable: Table): Table {
        val goldStyle = LabelStyle(FontProvider.inconsolata24, Color.GOLD)
        return Table().apply {
            background = combined
            pad(0f, HERO_TITLE_HORIZONTAL_PADDING, 0f, HERO_TITLE_HORIZONTAL_PADDING)
            if (canSwitchHero) add(Label("<", goldStyle))
            add(Label(heroName, goldStyle)).expandX()
            if (canSwitchHero) add(Label(">", goldStyle))
            setSize(menuTable.width, COLUMN_TITLE_HEIGHT)
            setPosition(menuTable.x, menuTop - height)
        }
    }

    fun createComparisonTable(comparison: EquipmentComparison, weaponTable: Table): Table {
        return comparisonBuilder.createTableAround(weaponTable.width, comparison).apply {
            x = weaponTable.x - PANEL_GAP - PANEL_WIDTH
            y = menuTop - height
        }
    }

    fun createAdvantageLegend(weaponTable: Table): Table {
        return Table().apply {
            background = combined
            pad(LEGEND_VERTICAL_PADDING, LEGEND_HORIZONTAL_PADDING, LEGEND_VERTICAL_PADDING, LEGEND_HORIZONTAL_PADDING)
            add(Label("Your weapon vs enemy:", LabelStyle(FontProvider.default, Color.WHITE))).left().row()
            addSeparator()
            addLegendEntries()
            width = weaponTable.width
            height = minHeight
            x = weaponTable.x
            y = weaponTable.y - PANEL_GAP - height
        }
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    private fun AbilityPreviewPanel.placeBelowOrOver(targetTable: Table) {
        val yBelowTarget: Float = targetTable.y - ABILITY_PREVIEW_GAP - this.height
        val yOverTarget: Float = (BATTLE_FIELD_TOP + TURN_ORDER_BOTTOM - this.height) / 2f
        this.y = if (yBelowTarget >= BATTLE_FIELD_TOP) yBelowTarget else yOverTarget
    }

    private fun Table.placeAboveBattleField() {
        background = combined
        pack()
        x = (Gdx.graphics.width - width) / 2f
        y = menuTop - height
    }

    private fun Table.addLegendEntries() {
        defaults().left().expandX().spaceBottom(LEGEND_ENTRY_SPACING)
        WeaponAdvantage.entries.forEach { add(advantageImageBuilder.createLegendEntry(it)).row() }
    }

    private fun GdxList<String>.fillWithHeroes(heroes: List<Participant>,
                                               selectedIndex: Int): GdxList<String> {
        heroes
            .filter { it.character.isAlive }
            .forEach { items.add(it.character.name) }
        items.add("Back")
        this.selectedIndex = selectedIndex
        return this
    }

    private fun <T> GdxList<T>.fillWith(items: Array<T>, selectedIndex: Int): GdxList<T> {
        this.setItems(*items)
        this.selectedIndex = selectedIndex
        return this
    }

    private fun GdxList<BattlePotionItem>.fillWithPotions(potions: List<InventoryItem>): GdxList<BattlePotionItem> {
        val allItems: List<BattlePotionItem> = buildList {
            addAll(potions.map { BattlePotionItem(it) })
            add(BattlePotionItem("Back"))
        }
        this.setItems(*allItems.toTypedArray())
        this.selectedIndex = 0
        return this
    }

    private fun createEquipmentTable(title: String, equipment: List<InventoryItem>, equippedItems: List<InventoryItem>): Table {
        val items: List<BattleWeaponItem> = createEquipmentItems(equipment, equippedItems)
        val lineLength: Int = maxOf(MINIMUM_EQUIPMENT_LINE_LENGTH, items.maxOf { it.getMinimumLineLength() })
        val equipmentList: GdxList<BattleWeaponItem> = createEmptyEquipmentList(lineLength).fillWith(items.toTypedArray(), 0)
        return createSelectionTable().apply {
            add(title).row()
            addSeparator()
            defaults().padLeft(-FIRST_LETTER_OVERHANG)
            finishBelowHeroTitle(ScrollableEquipmentList(equipmentList))
        }
    }

    private fun createEquipmentItems(equipment: List<InventoryItem>, equippedItems: List<InventoryItem>): List<BattleWeaponItem> {
        return buildList {
            addAll(equipment.map { BattleWeaponItem(it) })
            addAll(equippedItems.map { createUnequipItem(it.group) })
            add(BattleWeaponItem(InventoryItem(name = "Back")))
        }
    }

    private fun createUnequipItem(group: InventoryGroup): BattleWeaponItem {
        return BattleWeaponItem(InventoryItem(name = "Unequip current ${group.title.lowercase()}", group = group))
    }

    private fun BattleWeaponItem.getMinimumLineLength(): Int {
        return if (this.hasDurability()) this.name.length + DURABILITY_COLUMN_WIDTH else this.name.length
    }

    private fun createEmptyEquipmentList(lineLength: Int): GdxList<BattleWeaponItem> {
        val listStyle: ListStyle = createListStyle().apply { selection.leftWidth = FIRST_LETTER_OVERHANG }
        return object : GdxList<BattleWeaponItem>(listStyle) {
            override fun toString(item: BattleWeaponItem): String {
                return if (item.hasDurability()) {
                    val durabilityColor: String = if (item === selected) "" else "[GRAY]"
                    item.name.padEnd(lineLength - DURABILITY_COLUMN_WIDTH) + durabilityColor + item.createDurabilityColumn()
                } else {
                    item.name
                }
            }
        }
    }

    private fun BattleWeaponItem.createDurabilityColumn(): String {
        val durabilityText: String = this.inventoryItem.getStaticDurabilityText()
        val visibleLength: Int = durabilityText.removeColorCoding().length
        return " ".repeat(DURABILITY_COLUMN_WIDTH - visibleLength) + durabilityText
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    private fun GdxList<BattleMenuOption>.toPreBattleTable(): Table {
        val listWithActions = this
        return createSelectionTable().apply {
            add("Prepare for Battle:").padBottom(10f).row()
            finish(listWithActions)
        }
    }

    private fun GdxList<String>.toHeroTable(): Table {
        val listWithHeroes = this
        return createSelectionTable().apply {
            add("Select Hero:").padBottom(10f).row()
            finish(listWithHeroes)
        }
    }

    private fun GdxList<BattleMenuOption>.toActionTable(): Table {
        val listWithActions = this
        return createSelectionTable().apply {
            add("Select Action:").padBottom(10f).row()
            finish(listWithActions)
        }
    }

    private fun GdxList<BattleAbilityItem>.toAttackTable(): Table {
        val listWithAttacks = this
        return createSelectionTable().apply {
            add("Select Attack:").padBottom(10f).row()
            finish(listWithAttacks)
        }
    }

    private fun GdxList<BattleAbilityItem>.toSpecialTable(): Table {
        val listWithSpecials = this
        return createSelectionTable().apply {
            add("Select Ability / Spell:").padBottom(10f).row()
            finish(listWithSpecials)
        }
    }

    private fun GdxList<BattlePotionItem>.toPotionTable(): Table {
        val listWithPotions = this
        return createSelectionTable().apply {
            add("Select Potion (Amount):").padBottom(10f).row()
            finish(listWithPotions)
        }
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    private fun <T> createStyledEmptyList(): GdxList<T> {
        return GdxList<T>(createListStyle())
    }

    private fun createListStyle(): ListStyle {
        return ListStyle().apply {
            font = FontProvider.inconsolata24
            fontColorSelected = Color.GOLD
            fontColorUnselected = Color.WHITE
            background = Color.CLEAR.toDrawable()
            selection = Color.CLEAR.toDrawable()
            selection.topHeight = 3f
            selection.bottomHeight = 3f
        }
    }

    private fun createSelectionTable(): Table {
        return Table(tableSkin).apply {
            defaults().top().left()
            padTop(5f)
            padLeft(10f)
            padRight(10f)
            padBottom(5f)
        }
    }

    private fun Table.finish(menuActor: Actor) {
        add(menuActor)
        background = combined
        pack()
        x = (Gdx.graphics.width - width) / 2f
        y = menuTop - height
    }

    private fun Table.addSeparator() {
        add(Image(Color.GRAY.toDrawable())).height(1f).growX().padTop(5f).padBottom(8f).row()
    }

    private fun Table.finishBelowHeroTitle(menuActor: Actor) {
        finish(menuActor)
        y -= COLUMN_TITLE_HEIGHT + PANEL_GAP
    }

    private fun createSkin(): Skin {
        val style = LabelStyle(FontProvider.inconsolata24, Color.WHITE)
        return Skin().apply { add("default", style) }
    }

}
