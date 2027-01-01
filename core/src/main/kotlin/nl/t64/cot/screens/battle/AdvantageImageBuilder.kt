package nl.t64.cot.screens.battle

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.scenes.scene2d.ui.*
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle
import com.badlogic.gdx.utils.Scaling
import ktx.assets.disposeSafely
import nl.t64.cot.Utils
import nl.t64.cot.components.battle.WeaponAdvantage
import nl.t64.cot.screens.FontProvider
import nl.t64.cot.toDrawable


private const val ARROW_TEXTURE_WIDTH: Int = 40
private const val ARROW_TEXTURE_HEIGHT: Int = 32

private const val ENEMY_CELL_WIDTH: Float = 48f
private const val ENEMY_CELL_SPRITE_HEIGHT: Float = 50f
private const val ENEMY_CELL_SYMBOL_HEIGHT: Float = 22f
private const val ARROW_WIDTH: Float = 20f
private const val ARROW_HEIGHT: Float = 16f
private const val DASH_WIDTH: Float = 18f
private const val DASH_HEIGHT: Float = 4f

private const val LEGEND_ICON_WIDTH: Float = 22f
private const val LEGEND_ICON_HEIGHT: Float = 20f
private const val LEGEND_SPACING: Float = 4f

private val DARK_ADVANTAGE_COLOR = Color(0.03f, 0.13f, 0.03f, 1f)
private val DARK_DISADVANTAGE_COLOR = Color(0.19f, 0.03f, 0.03f, 1f)
private val DARK_NEUTRAL_COLOR = Color(0.08f, 0.08f, 0.08f, 1f)

class AdvantageImageBuilder {

    private val iconAtlas: TextureAtlas = createAdvantageIconAtlas()
    private val arrowTexture: Texture = createArrowTexture()
    private val arrowUp = TextureRegion(arrowTexture)
    private val arrowDown = TextureRegion(arrowTexture).apply { flip(false, true) }

    fun dispose() {
        iconAtlas.disposeSafely()
        arrowTexture.disposeSafely()
    }

    fun createEnemyCell(enemyId: String, enemyNumber: String, advantage: WeaponAdvantage): Container<Stack> {
        val cellTable: Table = Table().apply {
            add(createEnemyPart(enemyId, enemyNumber, advantage)).size(ENEMY_CELL_WIDTH, ENEMY_CELL_SPRITE_HEIGHT).row()
            add(createSymbolPart(advantage)).size(ENEMY_CELL_WIDTH, ENEMY_CELL_SYMBOL_HEIGHT)
        }
        val cell: Stack = Stack().apply {
            add(cellTable)
            add(Image(Utils.createFullBorderWhite()))
        }
        return Container(cell).size(ENEMY_CELL_WIDTH, ENEMY_CELL_SPRITE_HEIGHT + ENEMY_CELL_SYMBOL_HEIGHT)
    }

    fun createLegendEntry(advantage: WeaponAdvantage): Table {
        return Table().apply {
            add(Image(iconAtlas.findRegion(advantage.title))).size(LEGEND_ICON_WIDTH, LEGEND_ICON_HEIGHT).padRight(LEGEND_SPACING)
            add(Label(advantage.title, LabelStyle(FontProvider.default, Color.WHITE)))
        }
    }

    private fun createEnemyPart(enemyId: String, enemyNumber: String, advantage: WeaponAdvantage): Stack {
        val numberLabel = Label(enemyNumber, LabelStyle(FontProvider.default, Color.WHITE))
        return Stack().apply {
            add(Image(advantage.toDarkColor().toDrawable()))
            add(Container(createSprite(enemyId)))
            add(Container(numberLabel).top().right().padRight(2f))
        }
    }

    private fun createSprite(characterId: String): Image {
        return Image(Utils.getCharImage(characterId)[0][1]).apply { setScaling(Scaling.none) }
    }

    private fun createSymbolPart(advantage: WeaponAdvantage): Stack {
        return Stack().apply {
            add(Image(advantage.toColor().toDrawable()))
            add(createSymbol(advantage))
        }
    }

    private fun createSymbol(advantage: WeaponAdvantage): Container<Image> {
        return when (advantage) {
            WeaponAdvantage.ADVANTAGE -> createArrow(arrowUp)
            WeaponAdvantage.DISADVANTAGE -> createArrow(arrowDown)
            WeaponAdvantage.NEUTRAL -> createDash()
        }
    }

    private fun createArrow(arrow: TextureRegion): Container<Image> {
        return Container(Image(arrow)).size(ARROW_WIDTH, ARROW_HEIGHT)
    }

    private fun createDash(): Container<Image> {
        return Container(Image(Color.WHITE.toDrawable())).size(DASH_WIDTH, DASH_HEIGHT)
    }

    private fun WeaponAdvantage.toDarkColor(): Color {
        return when (this) {
            WeaponAdvantage.ADVANTAGE -> DARK_ADVANTAGE_COLOR
            WeaponAdvantage.DISADVANTAGE -> DARK_DISADVANTAGE_COLOR
            WeaponAdvantage.NEUTRAL -> DARK_NEUTRAL_COLOR
        }
    }

    private fun createArrowTexture(): Texture {
        val pixmap = Pixmap(ARROW_TEXTURE_WIDTH, ARROW_TEXTURE_HEIGHT, Pixmap.Format.RGBA8888)
        pixmap.setColor(Color.WHITE)
        pixmap.fillTriangle(ARROW_TEXTURE_WIDTH / 2, 0,
                            0, ARROW_TEXTURE_HEIGHT - 1,
                            ARROW_TEXTURE_WIDTH - 1, ARROW_TEXTURE_HEIGHT - 1)
        return Texture(pixmap)
            .apply { setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear) }
            .also { pixmap.dispose() }
    }

}
