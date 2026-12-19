package nl.t64.cot.screens.questlog

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.ui.Image
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.Window
import com.badlogic.gdx.scenes.scene2d.utils.Drawable
import nl.t64.cot.Utils
import nl.t64.cot.Utils.gameData
import nl.t64.cot.components.battle.EnemyDatabase
import nl.t64.cot.components.battle.EnemyFamily
import nl.t64.cot.components.battle.EnemyType
import nl.t64.cot.components.kill.KillTitle
import nl.t64.cot.constants.Constant
import nl.t64.cot.screens.FontProvider


private const val TITLE_OVERALL = "Overall"
private const val PAD_SIDES = 20f
private const val PAD_TOP_BOTTOM = 16f
private const val ROW_HEIGHT = Constant.TILE_SIZE
private const val TYPE_COLUMNS = 2
private const val MIN_TYPE_ROWS = 4
private const val TYPE_COLUMN_SPACING = 40f
private const val SPRITE_PAD_RIGHT = 6f
private const val SPRITE_FACING_SOUTH = 0
private const val SPRITE_STANDING_STILL = 1
private const val UNKNOWN_ENEMY = "???"

internal class KillCardTable private constructor(
    title: String,
    private val familyOfTypeList: EnemyFamily,
    killTitles: List<KillTitle>,
    familyWithCritBonus: EnemyFamily?,
    private val countKills: () -> Int,
    private val isAlwaysVisible: Boolean,
    progressFill: Drawable
) {

    private val killCount: Label = Label("", LabelStyle(FontProvider.spectralExtraBold28, Color.BLACK))
    private val typeList: Table = Table().apply {
        top()
        defaults().spaceRight(TYPE_COLUMN_SPACING)
    }
    private val titleProgressTable = TitleProgressTable(killTitles, familyWithCritBonus, progressFill)
    val window: Window = createWindow(title)

    companion object {
        fun createOverall(progressFill: Drawable): KillCardTable {
            return KillCardTable(TITLE_OVERALL,
                                 EnemyFamily.BOSSES,
                                 KillTitle.getAllWithoutFamily(),
                                 null,
                                 { gameData.kills.getTotalKills() },
                                 true,
                                 progressFill)
        }

        fun createFor(family: EnemyFamily, progressFill: Drawable): KillCardTable {
            return KillCardTable(family.title,
                                 family,
                                 KillTitle.getAllOf(family),
                                 family,
                                 { gameData.kills.getKillsOf(family) },
                                 false,
                                 progressFill)
        }
    }

    fun populate() {
        killCount.setText(countKills.invoke().toString())
        typeList.clearChildren()
        typeList.addTypesColumnByColumn(EnemyDatabase.getAllTypesOf(familyOfTypeList))
        titleProgressTable.populate()
    }

    fun isUnlocked(): Boolean {
        return isAlwaysVisible || countKills.invoke() > 0
    }

    private fun Table.addTypesColumnByColumn(enemyTypes: List<EnemyType>) {
        val numberOfRows: Int = (enemyTypes.size + TYPE_COLUMNS - 1) / TYPE_COLUMNS
        (0 until numberOfRows).forEach { row ->
            this.addRowOf(enemyTypes.slice(row until enemyTypes.size step numberOfRows))
        }
    }

    private fun Table.addRowOf(enemyTypes: List<EnemyType>) {
        enemyTypes.forEach { this.add(createType(it)).uniformX().growX() }
        repeat(TYPE_COLUMNS - enemyTypes.size) { this.add().uniformX().growX() }
        this.row()
    }

    private fun createType(enemyType: EnemyType): Table {
        val kills: Int = gameData.kills.getKillsOf(enemyType)
        return if (kills > 0) {
            createType(createSprite(enemyType), enemyType.name, kills, Color.BLACK)
        } else {
            createType(createSilhouette(enemyType), UNKNOWN_ENEMY, kills, Color.GRAY)
        }
    }

    private fun createSilhouette(enemyType: EnemyType): Image {
        return createSprite(enemyType).apply { color = Color.BLACK }
    }

    private fun createSprite(enemyType: EnemyType): Image {
        return Image(Utils.getCharImage(enemyType.id)[SPRITE_FACING_SOUTH][SPRITE_STANDING_STILL])
    }

    private fun createType(sprite: Image, name: String, kills: Int, color: Color): Table {
        val style = LabelStyle(FontProvider.spectralExtraBold20, color)
        return Table().apply {
            add(sprite).size(Constant.TILE_SIZE).padRight(SPRITE_PAD_RIGHT)
            add(Label(name, style)).left().expandX().height(ROW_HEIGHT)
            add(Label(kills.toString(), style)).right().height(ROW_HEIGHT)
        }
    }

    private fun createWindow(title: String): Window {
        val container: Table = createContainer()
        return Utils.createDefaultWindow("   $title", container).apply {
            titleTable.add(killCount).padRight(PAD_SIDES)
            getCell(container).grow()
        }
    }

    private fun createContainer(): Table {
        return Table().apply {
            background = Utils.createTopBorder()
            pad(PAD_TOP_BOTTOM, PAD_SIDES, PAD_TOP_BOTTOM, PAD_SIDES)
            add(typeList).growX().expandY().top().minHeight(MIN_TYPE_ROWS * ROW_HEIGHT).row()
            add(titleProgressTable.container).growX().padTop(PAD_TOP_BOTTOM)
        }
    }

}
