package nl.t64.cot.screens.world.mapobjects

import com.badlogic.gdx.maps.MapObject
import ktx.tiled.property
import ktx.tiled.propertyOrNull


private const val CONDITION_PROPERTY = "condition"
private const val CONDITION_SEPARATOR = ","

fun MapObject.readConditions(): List<String> {
    return this.propertyOrNull<String>(CONDITION_PROPERTY)?.splitConditions() ?: emptyList()
}

fun MapObject.readCertainConditions(): List<String> {
    return this.property<String>(CONDITION_PROPERTY).splitConditions()
}

private fun String.splitConditions(): List<String> {
    return this.split(CONDITION_SEPARATOR).map { it.trim() }
}
