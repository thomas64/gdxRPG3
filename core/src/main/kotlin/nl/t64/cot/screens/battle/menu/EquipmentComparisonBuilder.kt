package nl.t64.cot.screens.battle.menu

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.ui.Image
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle
import com.badlogic.gdx.scenes.scene2d.ui.Stack
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.utils.Drawable
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.Scaling
import com.github.tommyettinger.textra.Styles
import com.github.tommyettinger.textra.TypingLabel
import nl.t64.cot.Utils
import nl.t64.cot.Utils.resourceManager
import nl.t64.cot.components.battle.EnemyItem
import nl.t64.cot.components.battle.WeaponAdvantage
import nl.t64.cot.components.party.CalcAttributeId
import nl.t64.cot.components.party.inventory.InventoryItem
import nl.t64.cot.components.party.skills.SkillItemId
import nl.t64.cot.components.party.stats.StatItemId
import nl.t64.cot.screens.FontProvider
import nl.t64.cot.screens.battle.AdvantageImageBuilder
import nl.t64.cot.screens.createTierColor
import nl.t64.cot.splitIntoLines
import nl.t64.cot.toDrawable


const val PANEL_GAP: Float = 10f
const val PANEL_WIDTH: Float = 310f
const val COLUMN_TITLE_HEIGHT: Float = 40f

private const val HORIZONTAL_PADDING: Float = 10f
private const val VERTICAL_PADDING: Float = 8f
private const val ICON_SIZE: Float = 62f
private const val TITLE_WIDTH: Float = 172f
private const val TITLE_HEIGHT: Float = 78f
private const val TITLE_LINE_HEIGHT: Float = 23f
private const val TITLE_LINE_LENGTH: Int = 14
private const val LINE_HEIGHT: Float = 28f
private const val DIFFERENCE_WIDTH: Float = 45f
private const val ENEMY_CELLS_TOP_PADDING: Float = 12f

private const val ALARM_EFFECT_START: String = "{GRADIENT=#FF4040;WHITE;1.0;3.0}"
private const val ALARM_EFFECT_END: String = "{ENDGRADIENT}"

private val SEPARATOR_COLOR = Color(0.33f, 0.33f, 0.33f, 1f)
private val WORSE_COLOR = Color(1f, 0.25f, 0.25f, 1f)

class EquipmentComparisonBuilder(
    private val panelBackground: Drawable,
    private val advantageImageBuilder: AdvantageImageBuilder
) {

    fun createTableAround(equipmentListWidth: Float, comparison: EquipmentComparison): Table {
        return Table().apply {
            defaults().top().width(PANEL_WIDTH).padBottom(PANEL_GAP)
            columnDefaults(0).padRight(PANEL_GAP + equipmentListWidth + PANEL_GAP)
            add(createColumnTitle("Current equipment")).height(COLUMN_TITLE_HEIGHT)
            add(createColumnTitle("New equipment")).height(COLUMN_TITLE_HEIGHT).row()
            add(createCurrentWeaponPanel(comparison))
            add(createNewWeaponPanel(comparison).takeIf { comparison.isWeaponChanging }).row()
            if (comparison.canUseShield) {
                add(createCurrentShieldPanel(comparison))
                add(createNewShieldPanel(comparison).takeIf { comparison.isShieldChanging }).row()
            }
            createWarning(comparison)?.let {
                add()
                add(createWarningPanel(it))
            }
            pack()
        }
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    private fun createColumnTitle(title: String): Table {
        return createPanel().apply { add(createLabel(title, Color.WHITE)) }
    }

    private fun createCurrentWeaponPanel(comparison: EquipmentComparison): Table {
        val weapon: InventoryItem? = comparison.currentWeapon
        return createPanel().apply {
            addTitle(weapon.nameOr("No weapon"), weapon)
            addLines(createWeaponLines(weapon, weapon, comparison.isCriticalHitShown))
            addAdvantagesAgainst(comparison.enemies, weapon)
        }
    }

    private fun createCurrentShieldPanel(comparison: EquipmentComparison): Table {
        val shield: InventoryItem? = comparison.currentShield
        return createPanel().apply {
            addTitle(shield.nameOr("No shield"), shield)
            addLines(createShieldLines(shield, shield))
        }
    }

    private fun createNewWeaponPanel(comparison: EquipmentComparison): Table {
        val weapon: InventoryItem? = comparison.weaponAfterSwitch
        return createPanel().apply {
            addTitle(weapon.nameOr("No weapon"), weapon)
            addComparedLines(createWeaponLines(weapon, comparison.currentWeapon, comparison.isCriticalHitShown))
            addAdvantagesAgainst(comparison.enemies, weapon)
        }
    }

    private fun createNewShieldPanel(comparison: EquipmentComparison): Table {
        val shield: InventoryItem? = comparison.shieldAfterSwitch
        return createPanel().apply {
            addTitle(shield.nameOr("No shield"), shield)
            addComparedLines(createShieldLines(shield, comparison.currentShield))
        }
    }

    private fun InventoryItem?.nameOr(nameWhenEmpty: String): String {
        return this?.name ?: nameWhenEmpty
    }

    private fun createWarning(comparison: EquipmentComparison): String? {
        val isDuringBattle: Boolean = !comparison.isPreBattle
        return when {
            comparison.isUnequippingShield && isDuringBattle -> "The shield will be unequipped for the rest of the battle."
            comparison.isAlsoUnequippingWeapon -> "Your two-handed weapon will be unequipped."
            comparison.isAlsoUnequippingShield && isDuringBattle -> "Two-handed: the shield will be unequipped for the rest of the battle."
            comparison.isAlsoUnequippingShield -> "Two-handed: your shield will be unequipped."
            else -> null
        }
    }

    private fun createWarningPanel(warning: String): Table {
        val label: Label = createLabel(warning, WORSE_COLOR).apply { setWrap(true) }
        return createPanel().apply {
            add(label).width(PANEL_WIDTH - 2 * HORIZONTAL_PADDING)
        }
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    private fun createWeaponLines(weapon: InventoryItem?,
                                  currentWeapon: InventoryItem?,
                                  isCriticalHitShown: Boolean
    ): List<AttributeLine> {
        return buildList {
            add(AttributeLine("Range", weapon?.getRangeText() ?: "-"))
            add(createDurabilityLine(weapon))
            add(createNumberLine("Base hit", weapon, currentWeapon, "%") { it.getAttributeOfCalcAttributeId(CalcAttributeId.BASE_HIT) })
            add(createNumberLine(CalcAttributeId.DAMAGE.title, weapon, currentWeapon) { it.getAttributeOfCalcAttributeId(CalcAttributeId.DAMAGE) })
            if (isCriticalHitShown) {
                add(createNumberLine("Critical Hit", weapon, currentWeapon, "%") { it.critHit })
            }
        }
    }

    private fun createShieldLines(shield: InventoryItem?, currentShield: InventoryItem?): List<AttributeLine> {
        return listOf(
            createDurabilityLine(shield),
            createNumberLine(CalcAttributeId.PROTECTION.title, shield, currentShield, "%") { it.getAttributeOfCalcAttributeId(CalcAttributeId.PROTECTION) },
            createNumberLine(CalcAttributeId.DEFENSE.title, shield, currentShield, "%") { it.getAttributeOfCalcAttributeId(CalcAttributeId.DEFENSE) },
            createNumberLine(StatItemId.SPEED.title, shield, currentShield) { it.speed },
            createNumberLine(SkillItemId.STEALTH.title, shield, currentShield) { it.stealth }
        )
    }

    private fun createDurabilityLine(item: InventoryItem?): AttributeLine {
        return AttributeLine(CalcAttributeId.DURABILITY.title, item?.createDurabilityValue() ?: "-")
    }

    private fun InventoryItem.createDurabilityValue(): String {
        return if (this.isAlmostBroken()) {
            "$ALARM_EFFECT_START${this.durability}$ALARM_EFFECT_END/${this.maxDurability}"
        } else {
            "${this.durability}/${this.maxDurability}"
        }
    }

    private fun createNumberLine(title: String,
                                 item: InventoryItem?,
                                 currentItem: InventoryItem?,
                                 unit: String = "",
                                 getNumber: (InventoryItem) -> Int
    ): AttributeLine {
        val number: Int = item?.let { getNumber.invoke(it) } ?: 0
        val currentNumber: Int = currentItem?.let { getNumber.invoke(it) } ?: 0
        return AttributeLine(title, "$number$unit", number - currentNumber)
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    private fun createPanel(): Table {
        return Table().apply {
            defaults().left()
            pad(VERTICAL_PADDING, HORIZONTAL_PADDING, VERTICAL_PADDING, HORIZONTAL_PADDING)
            background = panelBackground
        }
    }

    private fun Table.addTitle(itemName: String, item: InventoryItem?) {
        val title: Table = Table().apply {
            top().left()
            add(createIcon(item)).size(ICON_SIZE).top().padTop(3f).padRight(HORIZONTAL_PADDING)
            add(createTitleText(itemName)).padTop(3f)
        }
        add(title).height(TITLE_HEIGHT).growX().row()
    }

    private fun createIcon(item: InventoryItem?): Stack {
        return Stack().apply {
            add(createTierColor(item))
            item?.let { add(Image(resourceManager.getAtlasTexture(it.id)).apply { setScaling(Scaling.fit) }) }
            add(Image(Utils.createFullBorderWhite()))
        }
    }

    private fun createTitleText(itemName: String): Table {
        return Table().apply {
            defaults().left().width(TITLE_WIDTH).height(TITLE_LINE_HEIGHT)
            itemName.splitIntoLines(TITLE_LINE_LENGTH).forEach { add(createLabel(it, Color.WHITE)).row() }
        }
    }

    private fun Table.addLines(lines: List<AttributeLine>) {
        val linesTable: Table = createLinesTable()
        lines.forEach {
            linesTable.addTitleAndValue(it)
            linesTable.row()
        }
        add(linesTable).growX().row()
    }

    private fun Table.addComparedLines(lines: List<AttributeLine>) {
        val linesTable: Table = createLinesTable()
        lines.forEach {
            linesTable.addTitleAndValue(it)
            linesTable.addDifference(it.difference)
            linesTable.row()
        }
        add(linesTable).growX().row()
    }

    private fun createLinesTable(): Table {
        return Table().apply { defaults().height(LINE_HEIGHT) }
    }

    private fun Table.addTitleAndValue(line: AttributeLine) {
        add(createLabel(line.title, Color.WHITE)).left().expandX()
        add(createValueLabel(line.value)).right()
    }

    private fun createValueLabel(value: String): TypingLabel {
        val style = Styles.LabelStyle(FontProvider.typingInconsolata24, Color.WHITE)
        return TypingLabel(value, style).apply { skipToTheEnd() }
    }

    private fun Table.addDifference(difference: Int) {
        val text: String = if (difference == 0) "" else String.format("%+d", difference)
        val color: Color = if (difference > 0) Color.LIME else WORSE_COLOR
        val label: Label = createLabel(text, color).apply { setAlignment(Align.right) }

        add(Image(SEPARATOR_COLOR.toDrawable())).width(1f).padLeft(HORIZONTAL_PADDING)
        add(label).width(DIFFERENCE_WIDTH)
    }

    private fun Table.addAdvantagesAgainst(enemies: List<EnemyItem>, weapon: InventoryItem?) {
        add(createEnemyCells(enemies, weapon)).padTop(ENEMY_CELLS_TOP_PADDING).row()
    }

    private fun createEnemyCells(enemies: List<EnemyItem>, weapon: InventoryItem?): Table {
        return Table().apply {
            enemies.forEach { enemy ->
                val advantage: WeaponAdvantage = WeaponAdvantage.of(weapon, enemy)
                add(advantageImageBuilder.createEnemyCell(enemy.id, enemies.getNumberOf(enemy), advantage))
            }
        }
    }

    private fun List<EnemyItem>.getNumberOf(enemy: EnemyItem): String {
        val hasLookalikes: Boolean = this.count { it.id == enemy.id } > 1
        return if (hasLookalikes) enemy.name.last().toString() else ""
    }

    private fun createLabel(text: String, color: Color): Label {
        return Label(text, LabelStyle(FontProvider.inconsolata24, color))
    }

    private class AttributeLine(
        val title: String,
        val value: String,
        val difference: Int = 0
    )

}
