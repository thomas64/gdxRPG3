package nl.t64.cot.screens.world.map

import com.badlogic.gdx.maps.tiled.TiledMap
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer
import nl.t64.cot.components.condition.areAllTrue
import nl.t64.cot.screens.world.atmosphere.LitSchedule


/**
 * A pair of tile layers, like under_lit and under_unlit, of which only one is ever rendered per lamp.
 * In Tiled they must come after the nine regular tile layers, because those are rendered by index.
 * Every lamp switches on its own moment, so what is rendered is a mix of both layers.
 */
class GameMapLampLayer(tiledMap: TiledMap,
                       layerPrefix: String,
                       private val lamps: GameMapLampContainer,
                       defaultLitFrom: String
) {

    private val litLayer: TiledMapTileLayer? = tiledMap.layers.get("${layerPrefix}_lit") as TiledMapTileLayer?
    private val unlitLayer: TiledMapTileLayer? = tiledMap.layers.get("${layerPrefix}_unlit") as TiledMapTileLayer?
    private val mixedLayer: TiledMapTileLayer? = litLayer?.let { createMixedLayer(it) }
    // The unlit layer follows the litFrom and unlitFrom times of the lit layer.
    private val litSchedules: List<LitSchedule> = litLayer
        ?.let { layer -> lamps.lampIds.map { LitSchedule(layer.properties, lamps.getOffsetSeconds(it), defaultLitFrom) } }
        ?: emptyList()
    private val shownLitStates: Array<Boolean?> = arrayOfNulls(litSchedules.size)

    init {
        update()
    }

    fun getCurrentLayer(): TiledMapTileLayer? {
        return mixedLayer ?: unlitLayer
    }

    fun update() {
        if (mixedLayer == null) return

        litSchedules.indices.forEach { lampId ->
            val isLit: Boolean = isLampLit(lampId)
            if (shownLitStates[lampId] != isLit) {
                showLamp(lampId, isLit, mixedLayer)
            }
        }
    }

    private fun isLampLit(lampId: Int): Boolean {
        return litSchedules[lampId].isLit() && lamps.getConditions(lampId).areAllTrue()
    }

    private fun showLamp(lampId: Int, isLit: Boolean, mixedLayer: TiledMapTileLayer) {
        shownLitStates[lampId] = isLit
        val sourceLayer: TiledMapTileLayer? = if (isLit) litLayer else unlitLayer
        lamps.getCells(lampId).forEach {
            mixedLayer.setCell(it.x, it.y, sourceLayer?.getCell(it.x, it.y))
        }
    }

    private fun createMixedLayer(source: TiledMapTileLayer): TiledMapTileLayer {
        return TiledMapTileLayer(source.width, source.height, source.tileWidth, source.tileHeight).apply {
            name = "${source.name}_mixed"
            opacity = source.opacity
            offsetX = source.offsetX
            offsetY = source.offsetY
            parallaxX = source.parallaxX
            parallaxY = source.parallaxY
            properties.putAll(source.properties)
        }
    }

}
