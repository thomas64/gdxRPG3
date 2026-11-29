package nl.t64.cot.screens.world.mapobjects

import com.badlogic.gdx.maps.objects.RectangleMapObject
import ktx.tiled.type


private const val SPRITE_ID_PREFIX = "chest_"
private const val DEFAULT_CHEST_TYPE = "red"

class GameMapChest(rectObject: RectangleMapObject) : GameMapObject(rectObject.rectangle) {

    val name: String = rectObject.name
    val spriteId: String = SPRITE_ID_PREFIX + (rectObject.type ?: DEFAULT_CHEST_TYPE)

}
