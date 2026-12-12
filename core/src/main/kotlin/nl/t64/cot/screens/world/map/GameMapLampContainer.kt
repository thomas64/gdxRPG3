package nl.t64.cot.screens.world.map

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.maps.tiled.TiledMap
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer
import com.badlogic.gdx.math.GridPoint2
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import ktx.tiled.height
import ktx.tiled.tileHeight
import ktx.tiled.tileWidth
import ktx.tiled.width
import nl.t64.cot.screens.world.mapobjects.readConditions
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min


// Each lamp goes on (and out) between its time - spread and its time + spread. One game minute takes 2 real seconds,
// so 90 game seconds each way makes all lamps of a map go on (or out) within about 6 real seconds.
private const val LIT_SPREAD_SECONDS = 90
// A light smaller than this, in both width and height, is a window. A light in a door belongs to that door.
// All other lights, like 24x24 house lamps and 36x30 street lamps, are outdoor lights.
private const val WINDOW_LIGHT_MAX_SIZE = 24f
// Windows and doors that overlap vertically and are at most this many tiles apart, form one floor of a house.
private const val FLOOR_MAX_GAP_IN_TILES = 7
private val LAMP_LAYER_NAMES = listOf("under_lit", "under_unlit", "over_lit", "over_unlit")
private const val LIT_LAYER_SUFFIX = "_lit"
private const val NO_LAMP = -1
// Spreads x over the seed, so lamps in one row or column don't get seeds that follow each other.
private const val SEED_X_FACTOR = 92821
// The multipliers of Murmur3's finalizer.
private const val SCRAMBLE_MULTIPLIER_1 = -0x7a143595
private const val SCRAMBLE_MULTIPLIER_2 = -0x3d4d51cb

/**
 * Splits the tiles of all lamp layers into lamps: tiles that touch each other, also diagonally and across
 * the under and over layers, form one lamp. Each lamp gets its own fixed offset to the times it goes on and out.
 *
 * Windows and doors of one floor of a house share one offset, so they all go on at the same moment.
 * Outdoor lamps each keep an offset of their own.
 * Lights, torches and doors take over the offset of the lamp on their spot, so tiles, glow and flame go on together.
 * A light with a condition puts that condition on the lamp it lies on, so its tiles and its glow switch together.
 */
class GameMapLampContainer(tiledMap: TiledMap,
                           private val doors: List<RectangleMapObject>,
                           lights: List<RectangleMapObject>
) {

    private val layers: List<TiledMapTileLayer> = LAMP_LAYER_NAMES.mapNotNull { tiledMap.layers.get(it) as TiledMapTileLayer? }
    private val litLayers: List<TiledMapTileLayer> = layers.filter { it.name.endsWith(LIT_LAYER_SUFFIX) }
    private val width: Int = tiledMap.width
    private val height: Int = tiledMap.height
    private val tileWidth: Float = tiledMap.tileWidth.toFloat()
    private val tileHeight: Float = tiledMap.tileHeight.toFloat()
    private val lampIdPerCell: IntArray = IntArray(width * height) { NO_LAMP }
    private val cellsPerLamp: List<IntArray> = splitIntoLamps()
    val lampIds: IntRange = cellsPerLamp.indices
    private val conditionsPerLamp: Map<Int, List<String>> = findConditionsPerLamp(lights)
    private val windowLights: List<Rectangle> = findWindowLights(lights)
    private val windowLampIds: Set<Int> = findWindowLampIds()
    private val tilelessWindowLights: List<Rectangle> = windowLights.filter { findLampAt(it.getCenter(Vector2())) == null }
    private val lampOffsets: LongArray = LongArray(cellsPerLamp.size) { toOffsetSeconds(cellsPerLamp[it].first()) }
    private val tilelessWindowOffsets: LongArray = LongArray(tilelessWindowLights.size)
    private val doorOffsets: LongArray = LongArray(doors.size)

    init {
        shareOffsetPerFloor()
    }

    fun getOffsetSeconds(lampId: Int): Long {
        return lampOffsets[lampId]
    }

    fun getCells(lampId: Int): List<GridPoint2> {
        return cellsPerLamp[lampId].map { GridPoint2(cellX(it), cellY(it)) }
    }

    fun getConditions(lampId: Int): List<String> {
        return conditionsPerLamp[lampId] ?: emptyList()
    }

    /**
     * The offset of the door at the position, or else of the lamp at or right next to the position,
     * or else an offset of its own for that position.
     */
    fun getOffsetSecondsAt(position: Vector2): Long {
        val doorIndex: Int = doors.indexOfFirst { it.rectangle.contains(position) }
        if (doorIndex >= 0) return doorOffsets[doorIndex]

        val lampId: Int? = findLampAt(position)
        if (lampId != null) return lampOffsets[lampId]

        val tilelessWindowIndex: Int = tilelessWindowLights.indexOfFirst { it.contains(position) }
        if (tilelessWindowIndex >= 0) return tilelessWindowOffsets[tilelessWindowIndex]

        return toOffsetSecondsAt(toTileX(position.x), toTileY(position.y))
    }

    private fun splitIntoLamps(): List<IntArray> {
        val cellsPerLamp: MutableList<IntArray> = ArrayList()
        for (index in lampIdPerCell.indices) {
            if (isLampCellWithoutLampId(index)) {
                cellsPerLamp.add(collectLampCells(index, cellsPerLamp.size))
            }
        }
        return cellsPerLamp
    }

    /** All lamp cells that touch the start cell, directly or through other lamp cells. */
    private fun collectLampCells(startIndex: Int, lampId: Int): IntArray {
        val cells: MutableList<Int> = ArrayList()
        val cellsToVisit = ArrayDeque<Int>()
        lampIdPerCell[startIndex] = lampId
        cellsToVisit.addLast(startIndex)
        while (cellsToVisit.isNotEmpty()) {
            val index: Int = cellsToVisit.removeLast()
            cells.add(index)
            getCellsAround(cellX(index), cellY(index))
                .filter { isLampCellWithoutLampId(it) }
                .forEach {
                    lampIdPerCell[it] = lampId
                    cellsToVisit.addLast(it)
                }
        }
        return cells.toIntArray()
    }

    private fun isLampCellWithoutLampId(index: Int): Boolean {
        return lampIdPerCell[index] == NO_LAMP && hasLampTile(index)
    }

    private fun hasLampTile(index: Int): Boolean {
        return layers.any { it.getCell(cellX(index), cellY(index))?.tile != null }
    }

    private fun findConditionsPerLamp(lights: List<RectangleMapObject>): Map<Int, List<String>> {
        return lights
            .mapNotNull { light -> findLampAt(light.rectangle.getCenter(Vector2()))?.let { lampId -> lampId to light.readConditions() } }
            .filter { (_, conditions) -> conditions.isNotEmpty() }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, conditionsOfLights) -> conditionsOfLights.flatten() }
    }

    private fun findWindowLights(lights: List<RectangleMapObject>): List<Rectangle> {
        return lights
            .map { it.rectangle }
            .filter { it.width < WINDOW_LIGHT_MAX_SIZE && it.height < WINDOW_LIGHT_MAX_SIZE }
            .filter { light -> doors.none { it.rectangle.contains(light.getCenter(Vector2())) } }
    }

    /**
     * A lamp with a window light on it is a window. So is a lamp with exactly the same tiles as such a window,
     * because a window light is sometimes placed elsewhere, or made bigger, for the shadows on the map.
     */
    private fun findWindowLampIds(): Set<Int> {
        val lampIdsWithWindowLight: Set<Int> = windowLights.mapNotNull { findLampAt(it.getCenter(Vector2())) }.toSet()
        val windowTilePatterns: Set<List<String>> = lampIdsWithWindowLight.map { getTilePattern(cellsPerLamp[it]) }.toSet()
        return lampIds.filter { it in lampIdsWithWindowLight || getTilePattern(cellsPerLamp[it]) in windowTilePatterns }.toSet()
    }

    /** The tiles of a lamp, relative to its lower left corner, so equal lamps on different spots are equal. */
    private fun getTilePattern(cells: IntArray): List<String> {
        val minX: Int = cells.minOf { cellX(it) }
        val minY: Int = cells.minOf { cellY(it) }
        return cells.map { index ->
            val tileIds: String = litLayers.joinToString("/") { it.getCell(cellX(index), cellY(index))?.tile?.id?.toString() ?: "-" }
            "${cellX(index) - minX},${cellY(index) - minY}:$tileIds"
        }.sorted()
    }

    private fun findLampAt(position: Vector2): Int? {
        val x: Int = toTileX(position.x)
        val y: Int = toTileY(position.y)
        return getLampId(x, y) ?: findLampNextTo(x, y)
    }

    private fun getLampId(x: Int, y: Int): Int? {
        if (!isWithinMap(x, y)) return null
        return getLampIdOfCell(toCellIndex(x, y))
    }

    private fun findLampNextTo(x: Int, y: Int): Int? {
        return getCellsAround(x, y).firstNotNullOfOrNull { getLampIdOfCell(it) }
    }

    private fun getLampIdOfCell(index: Int): Int? {
        return lampIdPerCell[index].takeIf { it != NO_LAMP }
    }

    /** The cell itself and its eight neighbours, as far as they lie within the map. */
    private fun getCellsAround(x: Int, y: Int): List<Int> {
        return (-1..1).flatMap { dy -> (-1..1).map { dx -> GridPoint2(x + dx, y + dy) } }
            .filter { isWithinMap(it.x, it.y) }
            .map { toCellIndex(it.x, it.y) }
    }

    /**
     * Windows and doors are joined into floors. Every floor gets the offset of one of its members.
     * Two doors are never joined directly, only through windows, so the doors of two houses side by side stay apart.
     */
    private fun shareOffsetPerFloor() {
        val windowLampIdsInOrder: List<Int> = windowLampIds.sorted()
        val windowBounds: List<Rectangle> = windowLampIdsInOrder.map { getBounds(cellsPerLamp[it]) } + tilelessWindowLights
        val floorMembers: List<Rectangle> = windowBounds + doors.map { it.rectangle }
        val floors: Floors = joinIntoFloors(floorMembers, windowBounds.size)
        val memberOffsets: List<Long> = floorMembers.indices.map { toFloorOffset(floorMembers[floors.getFloor(it)]) }

        windowLampIdsInOrder.forEachIndexed { i, lampId -> lampOffsets[lampId] = memberOffsets[i] }
        tilelessWindowLights.indices.forEach { tilelessWindowOffsets[it] = memberOffsets[windowLampIdsInOrder.size + it] }
        doors.indices.forEach { doorOffsets[it] = memberOffsets[windowBounds.size + it] }
    }

    private fun joinIntoFloors(floorMembers: List<Rectangle>, firstDoorIndex: Int): Floors {
        val floors = Floors(floorMembers.size)
        for (a in floorMembers.indices) {
            for (b in a + 1 until floorMembers.size) {
                val areBothDoors: Boolean = a >= firstDoorIndex && b >= firstDoorIndex
                if (!areBothDoors && isSameFloor(floorMembers[a], floorMembers[b])) {
                    floors.putOnSameFloor(a, b)
                }
            }
        }
        return floors
    }

    private fun isSameFloor(a: Rectangle, b: Rectangle): Boolean {
        val verticalOverlap: Float = min(a.y + a.height, b.y + b.height) - max(a.y, b.y)
        val horizontalGap: Float = max(a.x, b.x) - min(a.x + a.width, b.x + b.width)
        return verticalOverlap > 0f && horizontalGap <= FLOOR_MAX_GAP_IN_TILES * tileWidth
    }

    private fun getBounds(cells: IntArray): Rectangle {
        val minX: Int = cells.minOf { cellX(it) }
        val maxX: Int = cells.maxOf { cellX(it) }
        val minY: Int = cells.minOf { cellY(it) }
        val maxY: Int = cells.maxOf { cellY(it) }
        return Rectangle(minX * tileWidth, minY * tileHeight, (maxX - minX + 1) * tileWidth, (maxY - minY + 1) * tileHeight)
    }

    private fun toFloorOffset(floorMember: Rectangle): Long {
        return toOffsetSecondsAt(toTileX(floorMember.x), toTileY(floorMember.y))
    }

    private fun toOffsetSecondsAt(x: Int, y: Int): Long {
        return toOffsetSeconds(x * SEED_X_FACTOR + y)
    }

    /** Pseudo-random, but always the same for the same seed, so a lamp goes on at the same time every cycle. */
    private fun toOffsetSeconds(seed: Int): Long {
        val spreadRange: Int = LIT_SPREAD_SECONDS * 2 + 1
        return (Math.floorMod(scramble(seed), spreadRange) - LIT_SPREAD_SECONDS).toLong()
    }

    /** Murmur3's finalizer: seeds that are close together give results that are far apart. */
    private fun scramble(seed: Int): Int {
        var hash: Int = seed
        hash = hash xor (hash ushr 16)
        hash *= SCRAMBLE_MULTIPLIER_1
        hash = hash xor (hash ushr 13)
        hash *= SCRAMBLE_MULTIPLIER_2
        hash = hash xor (hash ushr 16)
        return hash
    }

    private fun toTileX(x: Float): Int = floor(x / tileWidth).toInt()
    private fun toTileY(y: Float): Int = floor(y / tileHeight).toInt()
    private fun toCellIndex(x: Int, y: Int): Int = x + y * width
    private fun cellX(index: Int): Int = index % width
    private fun cellY(index: Int): Int = index / width
    private fun isWithinMap(x: Int, y: Int): Boolean = x in 0 until width && y in 0 until height

}

/** Which windows and doors, by their index, lie on the same floor. */
private class Floors(size: Int) {

    private val floorPerMember: IntArray = IntArray(size) { it }

    fun putOnSameFloor(a: Int, b: Int) {
        floorPerMember[getFloor(b)] = getFloor(a)
    }

    /** The floor is identified by one of its members. */
    fun getFloor(member: Int): Int {
        var floor: Int = member
        while (floorPerMember[floor] != floor) {
            floor = floorPerMember[floor]
        }
        floorPerMember[member] = floor
        return floor
    }

}
