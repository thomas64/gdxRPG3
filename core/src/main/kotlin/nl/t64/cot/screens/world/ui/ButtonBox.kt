package nl.t64.cot.screens.world.ui

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle
import com.badlogic.gdx.scenes.scene2d.ui.Table
import nl.t64.cot.Utils
import nl.t64.cot.screens.FontProvider


private const val TABLE_POSITION = 30f
private const val TABLE_WIDTH = 90f
private const val SECOND_COLUMN_WIDTH = 50f
private const val GAMEPAD_EXTRA_MARGIN = 30f
private const val PAD_LEFT = 25f
private const val PAD = 15f

internal class ButtonBox {

    val top: Float get() = table.y + table.height

    private val table: Table = createTable()
    private val stage: Stage = Stage().apply { addActor(table) }
    private val shapeRenderer: ShapeRenderer = ShapeRenderer()
    private val whiteFontStyle = LabelStyle(FontProvider.default, Color.WHITE)
    private val grayFontStyle = LabelStyle(FontProvider.default, Color.GRAY)

    fun dispose() {
        stage.dispose()
        shapeRenderer.dispose()
    }

    fun update(isMinimapPossible: Boolean, isWaitPossible: Boolean, dt: Float) {
        table.clear()

        val extraMargin: Float
        val actions = if (Utils.isGamepadConnected()) {
            listOf(
                "Action" to "[ A ]",
                "Inventory" to "[ Y ]",
                "Quest log" to "[ X ]",
                "Map" to "[ Select ]",
                "Wait" to "[ B ]",
                "Party" to "[ R-Stick ]",
                "Tutorial" to "[ L-Stick ]"
            ).also { extraMargin = GAMEPAD_EXTRA_MARGIN }
        } else {
            listOf(
                "Action" to "[ A ]",
                "Inventory" to "[ I ]",
                "Quest log" to "[ L ]",
                "Map" to "[ M ]",
                "Wait" to "[ W ]",
                "Party" to "[ P ]",
                "Tutorial" to "[ T ]"
            ).also { extraMargin = 0f }
        }

        actions.forEach { (action, button) ->
            val labelStyle = getLabelStyle(action, isMinimapPossible, isWaitPossible)
            table.add(Label(action, labelStyle))
            table.add(Label(button, labelStyle)).row()
        }

        table.width = TABLE_WIDTH + extraMargin
        table.columnDefaults(1).width(SECOND_COLUMN_WIDTH + extraMargin)

        table.pack()
        table.setPosition(Gdx.graphics.width - table.width - TABLE_POSITION, TABLE_POSITION)

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line)
        shapeRenderer.color = Color.WHITE
        shapeRenderer.rect(table.x, table.y, table.width + 1, table.height + 1)
        shapeRenderer.end()

        stage.act(dt)
        stage.draw()
    }

    private fun getLabelStyle(action: String, isMinimapPossible: Boolean, isWaitPossible: Boolean): LabelStyle {
        return when {
            action == "Map" && !isMinimapPossible -> grayFontStyle
            action == "Wait" && !isWaitPossible -> grayFontStyle
            else -> whiteFontStyle
        }
    }

    private fun createTable(): Table {
        return Table().apply {
            defaults().width(TABLE_WIDTH)
            columnDefaults(1).width(SECOND_COLUMN_WIDTH)
            padLeft(PAD_LEFT).padTop(PAD).padBottom(PAD)
            background = Utils.createTransparency()
        }
    }

}
