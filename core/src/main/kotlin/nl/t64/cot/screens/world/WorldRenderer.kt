package nl.t64.cot.screens.world

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.Sprite
import com.badlogic.gdx.graphics.glutils.FrameBuffer
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.math.Vector3
import com.badlogic.gdx.scenes.scene2d.utils.ScissorStack
import com.badlogic.gdx.utils.ScreenUtils
import nl.t64.cot.Utils.mapManager
import nl.t64.cot.constants.Constant
import nl.t64.cot.screens.world.lighting.LightmapBlend


private val BOTTOM_LAYERS = intArrayOf(0, 1, 2, 3)
private val UNDER_LAYERS = intArrayOf(4, 5)
private val OVER_LAYERS = intArrayOf(6, 7, 8)

private val sharedLightBuffer: FrameBuffer by lazy {
    FrameBuffer(Pixmap.Format.RGBA8888, Constant.SCREEN_WIDTH, Constant.SCREEN_HEIGHT, false)
}

class WorldRenderer(
    private val camera: Camera
) : OrthogonalTiledMapRenderer(null) {

    fun updateCamera() {
        setView(camera)
    }

    fun renderMapWithoutEntities() {
        renderWithoutLighting(renderEntities = {}, renderWeather = {})
    }

    fun renderAll(playerPosition: Vector2, renderEntities: (Batch) -> Unit) {
        if (hasLighting()) {
            renderWithLighting(playerPosition, renderEntities)
        } else {
            renderWithoutLighting(renderEntities) { renderRain() }
        }
    }

    private fun hasLighting(): Boolean {
        return mapManager.getLightmapPlayer() != null
            || mapManager.getAmbientLightColor() != null
    }

    private fun renderWithLighting(playerPosition: Vector2,
                                   renderEntities: (Batch) -> Unit) {
        sharedLightBuffer.begin()
        ScreenUtils.clear(getAmbientLightColor())
        renderLights(playerPosition)
        sharedLightBuffer.end()
        renderMapLayers(renderEntities) { renderRain() }
        renderLightBuffer()
    }

    private fun renderWithoutLighting(renderEntities: (Batch) -> Unit, renderWeather: () -> Unit) {
        ScreenUtils.clear(Color.BLACK)
        renderMapLayers(renderEntities, renderWeather)
    }

    private fun getAmbientLightColor(): Color {
        return mapManager.getAmbientLightColor() ?: Color.BLACK
    }

    private fun renderLightBuffer() {
        LightmapBlend.MULTIPLY.applyTo(batch)
        batch.projectionMatrix = batch.projectionMatrix.idt()

        batch.begin()
        batch.draw(sharedLightBuffer.colorBufferTexture, -1f, 1f, 2f, -2f)
        batch.end()
    }

    private fun renderLights(playerPosition: Vector2) {
        LightmapBlend.ADDITIVE.applyTo(batch)

        batch.begin()
        mapManager.getLightmapPlayer()?.let { renderLightmapPlayer(playerPosition, it) }
        mapManager.getGameMapLights().forEach { it.render(batch) }
        batch.end()
    }

    private fun renderLightmapPlayer(playerPosition: Vector2, lightmapPlayer: Sprite) {
        val x = playerPosition.x + Constant.HALF_TILE_SIZE - lightmapPlayer.width / 2f
        val y = playerPosition.y + Constant.HALF_TILE_SIZE - lightmapPlayer.height / 2f
        lightmapPlayer.setPosition(x, y)
        lightmapPlayer.draw(batch)
    }

    private fun renderMapLayers(renderEntities: (Batch) -> Unit, renderWeather: () -> Unit) {
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        renderPossibleBackground()

        camera.setPositionRoundedForPixelPerfectRendering()

        batch.projectionMatrix = camera.combined
        render(BOTTOM_LAYERS)
        renderLowerTextures()
        render(UNDER_LAYERS)
        renderLampLayer(mapManager.getCurrentUnderLampLayer())
        renderDynamicMapEntities(renderEntities)
        render(OVER_LAYERS)
        renderLampLayer(mapManager.getCurrentOverLampLayer())
        renderTorches()
        renderWeather.invoke()
        renderLightmap()

        camera.restoreOriginalPositionForSmoothMovement()
    }

    private fun renderPossibleBackground() {
        mapManager.getParallaxBackground()?.let {

            val bottomLeft = Vector3(0f, 0f, 0f)
            val topRight = Vector3(mapManager.currentMap.pixelWidth, mapManager.currentMap.pixelHeight, 0f)
            camera.project(bottomLeft)
            camera.project(topRight)

            val scissors = Rectangle(0f, 0f, topRight.x, topRight.y)
            if (ScissorStack.pushScissors(scissors)) {

                batch.begin()
                batch.projectionMatrix = camera.projection
                it.render(batch, camera)
                batch.end()

                ScissorStack.popScissors()
            }
        }
    }

    private fun renderLowerTextures() {
        batch.begin()
        mapManager.getLowerConditionTextures().forEach { it.render(batch) }
        batch.end()
    }

    private fun renderDynamicMapEntities(renderEntities: (Batch) -> Unit) {
        batch.begin()
        renderEntities.invoke(batch)
        mapManager.getUpperConditionTextures().forEach { it.render(batch) }
        batch.end()
    }

    private fun renderLampLayer(lampLayer: TiledMapTileLayer?) {
        lampLayer?.let {
            beginRender()
            renderTileLayer(it)
            endRender()
        }
    }

    private fun renderTorches() {
        batch.begin()
        mapManager.getTorches().forEach { it.render(batch) }
        batch.end()
    }

    private fun renderRain() {
        mapManager.getRain()?.let {
            batch.begin()
            it.render(batch, camera)
            batch.end()
        }
    }

    private fun renderLightmap() {
        batch.begin()
        renderLightmapCamera()
        renderLightmapMap()
        batch.end()
    }

    private fun renderLightmapCamera() {
        mapManager.getLightmapCamera()?.let {
            batch.projectionMatrix = camera.projection
            it.render(batch, camera)
        }
    }

    private fun renderLightmapMap() {
        mapManager.getLightmapMap()?.let {
            batch.projectionMatrix = camera.combined
            it.render(batch, camera)
        }
    }

}
