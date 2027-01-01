package nl.t64.cot.screens.battle

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureRegion
import nl.t64.cot.components.battle.WeaponAdvantage


private const val ICON_WIDTH: Int = 44
private const val ICON_HEIGHT: Int = 40
private const val SYMBOL_LEFT: Int = 10
private const val SYMBOL_RIGHT: Int = 34
private const val SYMBOL_TOP: Int = 10
private const val SYMBOL_BOTTOM: Int = 29
private const val DASH_THICKNESS: Int = 6

private val ADVANTAGE_COLOR = Color(0.09f, 0.44f, 0.11f, 1f)
private val DISADVANTAGE_COLOR = Color(0.66f, 0.11f, 0.11f, 1f)
private val NEUTRAL_COLOR = Color(0.27f, 0.27f, 0.27f, 1f)

fun createAdvantageIconAtlas(): TextureAtlas {
    return TextureAtlas().apply {
        WeaponAdvantage.entries.forEach { addRegion(it.title, TextureRegion(it.createIconTexture())) }
    }
}

fun WeaponAdvantage.toColor(): Color {
    return when (this) {
        WeaponAdvantage.ADVANTAGE -> ADVANTAGE_COLOR
        WeaponAdvantage.DISADVANTAGE -> DISADVANTAGE_COLOR
        WeaponAdvantage.NEUTRAL -> NEUTRAL_COLOR
    }
}

private fun WeaponAdvantage.createIconTexture(): Texture {
    val pixmap = Pixmap(ICON_WIDTH, ICON_HEIGHT, Pixmap.Format.RGBA8888)
    pixmap.setColor(this.toColor())
    pixmap.fill()
    pixmap.setColor(Color.WHITE)
    when (this) {
        WeaponAdvantage.ADVANTAGE -> pixmap.fillArrow(tipY = SYMBOL_TOP, baseY = SYMBOL_BOTTOM)
        WeaponAdvantage.DISADVANTAGE -> pixmap.fillArrow(tipY = SYMBOL_BOTTOM, baseY = SYMBOL_TOP)
        WeaponAdvantage.NEUTRAL -> pixmap.fillDash()
    }
    return Texture(pixmap)
        .apply { setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear) }
        .also { pixmap.dispose() }
}

private fun Pixmap.fillArrow(tipY: Int, baseY: Int) {
    this.fillTriangle(ICON_WIDTH / 2, tipY, SYMBOL_LEFT, baseY, SYMBOL_RIGHT, baseY)
}

private fun Pixmap.fillDash() {
    this.fillRectangle(SYMBOL_LEFT, (ICON_HEIGHT - DASH_THICKNESS) / 2, SYMBOL_RIGHT - SYMBOL_LEFT, DASH_THICKNESS)
}
