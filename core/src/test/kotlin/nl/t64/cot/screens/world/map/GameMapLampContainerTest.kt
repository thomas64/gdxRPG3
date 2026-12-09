package nl.t64.cot.screens.world.map

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.backends.headless.HeadlessApplication
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.maps.tiled.TiledMap
import com.badlogic.gdx.maps.tiled.TmxMapLoader
import com.badlogic.gdx.math.Vector2
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock


private const val TILE = 24f

/** Checks the floors and lamps on the real village maps. Positions are like in Tiled: in tiles, rows counted from the top. */
internal class GameMapLampContainerTest {

    companion object {
        @JvmStatic
        @BeforeAll
        fun startHeadless() {
            HeadlessApplication(object : ApplicationAdapter() {}, HeadlessApplicationConfiguration())
            // The map loader creates textures for the tilesets, which need a GL, even though these tests don't draw.
            Gdx.gl = mock<GL20>()
            Gdx.gl20 = Gdx.gl
        }
    }

    @Test
    fun `when windows and door are on one floor in lastdenn, should go on together`() {
        val lamps = Lamps("lastdenn")
        // The large house at the top: ground floor windows left and right of its door.
        assertThat(lamps.offsetAtCell(45, 21)).isEqualTo(lamps.doorOffset("door_wooden_ring_left"))
        assertThat(lamps.offsetAtCell(58, 21)).isEqualTo(lamps.doorOffset("door_wooden_ring_left"))
        // The bar window has a 24x24 light, but the same tiles as other windows.
        assertThat(lamps.offsetAtCell(18, 43)).isEqualTo(lamps.doorOffset("door_lastdenn_bar"))
        // The inn: ground floor windows with the door.
        assertThat(lamps.offsetAtCell(14, 91)).isEqualTo(lamps.doorOffset("door_luxurious_left"))
        assertThat(lamps.offsetAtCell(18, 91)).isEqualTo(lamps.doorOffset("door_luxurious_left"))
        // Garrin: window lights without window tiles still go with his door.
        assertThat(lamps.offsetAtPoint(15.08f, 59.75f)).isEqualTo(lamps.doorOffset("door_lastdenn_garrin"))
        // The item shop: its window goes with its door.
        assertThat(lamps.offsetAtCell(18, 71)).isEqualTo(lamps.doorOffset("door_lastdenn_item_shop"))
    }

    @Test
    fun `when windows are on an upper floor in lastdenn, should go on apart from the ground floor`() {
        val lamps = Lamps("lastdenn")
        val upperLeft: Long = lamps.offsetAtCell(50, 17)
        val upperRight: Long = lamps.offsetAtCell(58, 17)
        assertThat(upperLeft).isEqualTo(upperRight)
        assertThat(upperLeft).isNotEqualTo(lamps.doorOffset("door_wooden_ring_left"))
        // The inn's upper floor.
        assertThat(lamps.offsetAtCell(14, 87)).isEqualTo(lamps.offsetAtCell(26, 87))
        assertThat(lamps.offsetAtCell(14, 87)).isNotEqualTo(lamps.doorOffset("door_luxurious_left"))
    }

    @Test
    fun `when lamps are outdoors in lastdenn, should each keep their own moment`() {
        val lamps = Lamps("lastdenn")
        val streetLamps: List<Long> = listOf(32 to 21, 48 to 33, 30 to 51, 38 to 51)
            .map { (x, y) -> lamps.offsetAtCell(x, y) }
        assertThat(streetLamps.toSet().size).isGreaterThan(1)
        assertThat(streetLamps).allMatch { it in -90L..90L }
    }

    @Test
    fun `when neighbouring houses in honeywood have only doors, should stay apart`() {
        val lamps = Lamps("honeywood")
        assertThat(lamps.doorOffset("door_simple_left3")).isNotEqualTo(lamps.doorOffset("door_honeywood_smith"))
        assertThat(lamps.offsetAtCell(15, 33)).isEqualTo(lamps.doorOffset("door_honeywood_jaron"))
        assertThat(lamps.offsetAtCell(48, 33)).isEqualTo(lamps.doorOffset("door_honeywood_elder"))
        assertThat(lamps.offsetAtCell(17, 55)).isEqualTo(lamps.doorOffset("door_honeywood_inn"))
        assertThat(lamps.offsetAtCell(19, 49)).isNotEqualTo(lamps.doorOffset("door_honeywood_inn"))
    }

    private class Lamps(mapName: String) {
        private val tiledMap: TiledMap = TmxMapLoader().load("../assets/maps/$mapName.tmx")
        private val mapHeight: Float = tiledMap.properties.get("height", Int::class.java) * TILE
        private val doors: List<RectangleMapObject> = tiledMap.layers.get("rest").objects
            .map { it as RectangleMapObject }
            .filter { it.name?.startsWith("door") == true }
        private val lights: List<RectangleMapObject> = tiledMap.layers.get("lights").objects
            .map { it as RectangleMapObject }
        private val lamps = GameMapLampContainer(tiledMap, doors, lights)

        /** The center of a tile, by its column and its row counted from the top, like in Tiled. */
        fun offsetAtCell(column: Int, row: Int): Long {
            return offsetAtPoint(column + 0.5f, row + 0.5f)
        }

        fun offsetAtPoint(xInTiles: Float, yInTilesFromTop: Float): Long {
            return lamps.getOffsetSecondsAt(Vector2(xInTiles * TILE, mapHeight - yInTilesFromTop * TILE))
        }

        fun doorOffset(name: String): Long {
            val door: RectangleMapObject = doors.single { it.name == name }
            return lamps.getOffsetSecondsAt(door.rectangle.getCenter(Vector2()))
        }
    }

}
