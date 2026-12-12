package nl.t64.cot.screens.world.mapobjects

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2


abstract class GameMapObject(val rectangle: Rectangle) {

    protected fun RectangleMapObject.getCenter(): Vector2 {
        return rectangle.getCenter(Vector2(rectangle.x, rectangle.y))
    }

}
