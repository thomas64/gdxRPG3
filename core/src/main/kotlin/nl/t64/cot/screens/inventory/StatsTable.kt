package nl.t64.cot.screens.inventory

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle
import nl.t64.cot.Utils
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.components.party.CalcAttributeId
import nl.t64.cot.components.party.PersonalityItem
import nl.t64.cot.components.party.SuperEnum
import nl.t64.cot.components.party.inventory.InventoryGroup
import nl.t64.cot.components.party.skills.SkillItemId
import nl.t64.cot.components.party.stats.StatItem
import nl.t64.cot.components.party.stats.StatItemId
import nl.t64.cot.screens.inventory.tooltip.PersonalityTooltip


private const val FIRST_COLUMN_WIDTH = 200f
private const val SECOND_COLUMN_WIDTH = 15f
private const val THIRD_COLUMN_WIDTH = 40f
private const val FOURTH_COLUMN_WIDTH = 35f
private const val CONTAINER_HEIGHT = 704f
private const val FIRST_INDEX_OF_CALCS = 18
private const val FOUR_COLUMNS = 4
private const val TOOLTIP_X = 130f
private const val TOOLTIP_Y = -18f

internal class StatsTable(
    tooltip: PersonalityTooltip
) : BaseTable(tooltip) {

    private val verticalKeyListener = ListenerKeyVertical { updateIndex(it, table.rows) }

    init {
        table.columnDefaults(0).width(FIRST_COLUMN_WIDTH)
        table.columnDefaults(1).width(SECOND_COLUMN_WIDTH)
        table.columnDefaults(2).width(THIRD_COLUMN_WIDTH)
        table.columnDefaults(3).width(FOURTH_COLUMN_WIDTH)

        container.add(table).height(CONTAINER_HEIGHT)
        container.background = Utils.createTopBorder()
        container.addListener(verticalKeyListener)

        super.update()
    }

    override fun selectAnotherSlotWhenIndexBecameOutOfBounds() {
        // empty
    }

    override fun getTooltipPosition() = Vector2(TOOLTIP_X, getSelected().y + TOOLTIP_Y)

    override fun updateIndex(deltaIndex: Int, size: Int) {
        selectedIndex += deltaIndex
        if (selectedIndex < 0) {
            selectedIndex = size - 1
        } else if (selectedIndex == StatItemId.entries.count()) {
            selectedIndex = FIRST_INDEX_OF_CALCS
        } else if (selectedIndex == FIRST_INDEX_OF_CALCS - 1) {
            selectedIndex = StatItemId.entries.count() - 1
        } else if (selectedIndex >= size) {
            selectedIndex = 0
        }
        hasJustUpdated = true
        playSe(AudioEvent.SE_MENU_CURSOR)
    }

    override fun fillRows() {
        fillStats()
        fillExperience()
        fillCalcs()
    }

    override fun doPreBattleAction() {
        playSe(AudioEvent.SE_MENU_ERROR)
    }

    override fun doAction() {
        if (isCalcsSelected()) return
        hideTooltip()
        val statToUpgrade = selectedHero.getAllStats()[selectedIndex]
        StatUpgrader.upgradeStat(statToUpgrade, table.stage) { hasJustUpdated = true }
    }

    fun stopScrolling() {
        verticalKeyListener.cleanup()
    }

    private fun fillStats() {
        selectedHero.getAllStats().forEachIndexed { index, statItem -> fillRow(statItem, index) }
    }

    private fun fillExperience() {
        fillEmptyRow()
        fillRow("XP Points", selectedHero.xpPoints)
        fillRow("Total XP", selectedHero.totalXp)
        fillEmptyRow()
        fillEmptyRow()
    }

    private fun fillCalcs() {
        fillRow("--------------------------------")
        fillEmptyRow()
        fillEmptyRow()
        fillRow("Derived Attributes:")
        fillEmptyRow()

        table.add(createCalcLabel(CalcAttributeId.ACTION_POINTS))
        table.add("")
        table.add(selectedHero.getCalculatedActionPoints().toString())
        table.add("").row()

        table.add(createCalcLabel(CalcAttributeId.BASE_HIT, "Chance to hit", isPercentage = true))
        table.add("")
        val baseHit: Int = selectedHero.getCalcValueOf(InventoryGroup.WEAPON, CalcAttributeId.BASE_HIT)
        table.add(baseHit.toString())
        val bonusHit: Int = selectedHero.getCalculatedTotalHitWithBonus() - baseHit
        addExtraToTable(bonusHit)

        table.add(createCalcLabel(CalcAttributeId.DEFENSE, isPercentage = true))
        table.add("")
        val baseDefense: Int = selectedHero.getCalcValueOf(InventoryGroup.SHIELD, CalcAttributeId.DEFENSE)
        table.add(baseDefense.toString())
        val skillDefense: Int = selectedHero.getCalculatedTotalDefense() - baseDefense
        val guardDefense: Int = selectedHero.bonus.defenseFromGuard
        val bonusDefense: Int = skillDefense + guardDefense
        addExtraToTable(bonusDefense)

        table.add(createCalcLabel(CalcAttributeId.DAMAGE))
        table.add("")
        val baseDamage: Int = selectedHero.getCalcValueOf(InventoryGroup.WEAPON, CalcAttributeId.DAMAGE)
        table.add(baseDamage.toString())
        val bonusDamage: Int = selectedHero.getCalculatedTotalDamage() - baseDamage
        addExtraToTable(bonusDamage)

        table.add(createCalcLabel(CalcAttributeId.ARMOR))
        table.add("")
        table.add(selectedHero.getArmorOfEquipment().toString())
        table.add("").row()

        table.add(createCalcLabel(CalcAttributeId.PROTECTION, isPercentage = true))
        table.add("")
        val baseProtection: Int = selectedHero.getProtectionFromArmor()
        table.add(baseProtection.toString())
        val bonusProtection: Int = selectedHero.getCalculatedTotalProtection() - baseProtection
        addExtraToTable(bonusProtection)

        table.add(createCalcLabel(CalcAttributeId.MAGIC_PROTECTION, isPercentage = true))
        table.add("")
        table.add(selectedHero.getCalculatedTotalMagicProtection().toString())
        table.add("").row()

        table.add(createCalcLabel(CalcAttributeId.SPELL_BATTERY))
        table.add("")
        table.add(selectedHero.getSumOfEquipmentOfCalc(CalcAttributeId.SPELL_BATTERY).toString())
        table.add("").row()

        possibleSetSelected()
    }

    private fun fillRow(statItem: StatItem, index: Int) {
        val statTitle = Label(statItem.name, createLabelStyle())
        table.add(statTitle)
        val upgrade = Label("^", LabelStyle(font, Color.PURPLE))
        if (statItem.canBeUpgraded()) table.add(upgrade) else table.add("")
        table.add(statItem.rank.toString())
        val totalExtra = selectedHero.getExtraStatForVisualOf(statItem)
        addExtraToTable(totalExtra)
        super.possibleSetSelected(index, statTitle, statItem)
    }

    private fun StatItem.canBeUpgraded(): Boolean {
        if (selectedHero.isDead) return false
        val xpCost: Int = this.getXpCostForNextRank()
        return xpCost > 0 && selectedHero.xpPoints >= xpCost
    }

    private fun fillEmptyRow() {
        table.add("")
        table.add("")
        table.add("")
        table.add("").row()
    }

    private fun fillRow(key: String) {
        table.add(key)
        table.add("")
        table.add("")
        table.add("").row()
    }

    private fun fillRow(key: String, value: Int) {
        table.add(key)
        table.add("")
        table.add(value.toString())
        table.add("").row()
    }

    private fun possibleSetSelected() {
        if (table.hasKeyboardFocus() && isCalcsSelected()) {
            val calcTitle = table.getChild(selectedIndex * FOUR_COLUMNS) as Label
            super.setSelected(calcTitle, getPersonalityItemForDescriptionOnly(calcTitle))
        }
    }

    private fun getPersonalityItemForDescriptionOnly(calcTitle: Label): PersonalityItem {
        return object : PersonalityItem() {
            override val id: SuperEnum = SkillItemId.NONE
            override val name: String = ""
            override val description: List<String> = emptyList()
            override fun getTotalDescription(): String {
                return CalcAttributeId.valueOf(calcTitle.name).getDescription()
            }
        }
    }

    private fun createCalcLabel(calcAttributeId: CalcAttributeId,
                                title: String = calcAttributeId.title,
                                isPercentage: Boolean = false): Label {
        val text = if (isPercentage) "$title (%)" else title
        return Label(text, createLabelStyle()).apply { name = calcAttributeId.name }
    }

    private fun createLabelStyle(): LabelStyle {
        return LabelStyle(font, Color.BLACK)
    }

    private fun isCalcsSelected(): Boolean {
        return selectedIndex >= FIRST_INDEX_OF_CALCS
    }

}
