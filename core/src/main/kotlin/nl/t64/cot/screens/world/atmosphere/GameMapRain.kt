package nl.t64.cot.screens.world.atmosphere

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.ParticleEffect
import com.badlogic.gdx.graphics.g2d.ParticleEmitter
import com.badlogic.gdx.math.Vector2
import nl.t64.cot.Utils.resourceManager
import nl.t64.cot.screens.world.Camera
import kotlin.math.abs
import kotlin.math.min


private const val RAIN_PARTICLE = "rain"
private const val MILLIS_PER_SECOND = 1000f
private const val MAX_RAIN_DELTA = 1f / 30f

class GameMapRain(
    private val mapPixelWidth: Float,
    private val mapPixelHeight: Float
) {
    private val particle: ParticleEffect = resourceManager.getParticleAsset(RAIN_PARTICLE)
    private val emitter: ParticleEmitter = particle.emitters.first()
    private val maxEmission: Float = emitter.emission.highMax
    private val fallDistance: Vector2 = calculateLongestFallDistance()

    fun update(dt: Float) {
        val rainStrength: Float = RainCycle.getRainStrength()
        emitter.emission.setHigh(maxEmission * rainStrength)
        if (rainStrength == 0f) {
            discardEmissionBacklog()
        }
        particle.update(min(dt, MAX_RAIN_DELTA))
    }

    fun render(batch: Batch, camera: Camera) {
        followCamera(camera)
        fitSpawnAreaToScreen(camera)
        particle.draw(batch)
    }

    fun dispose() {
        particle.dispose()
    }

    /**
     * While the emission is zero, libGDX keeps adding the elapsed time to its emission backlog,
     * which would release a burst of drops the moment it starts raining again.
     * Only once the last drops have landed, so no falling drop disappears.
     */
    private fun discardEmissionBacklog() {
        if (emitter.activeCount == 0) {
            emitter.reset(false)
        }
    }

    /** rain.p is attached: falling drops move along with the camera, so on screen they always fall at the same slant. */
    private fun followCamera(camera: Camera) {
        particle.setPosition(camera.position.x - fallDistance.x / 2f, camera.position.y - fallDistance.y / 2f)
    }

    private fun fitSpawnAreaToScreen(camera: Camera) {
        val screenWidth: Float = min(camera.viewportWidth * camera.zoom, mapPixelWidth)
        val screenHeight: Float = min(camera.viewportHeight * camera.zoom, mapPixelHeight)
        emitter.spawnWidth.setHigh(screenWidth + abs(fallDistance.x))
        emitter.spawnHeight.setHigh(screenHeight + abs(fallDistance.y))
    }

    private fun calculateLongestFallDistance(): Vector2 {
        val distance: Float = emitter.velocity.highMax * emitter.life.highMax / MILLIS_PER_SECOND
        return Vector2(distance, 0f).setAngleDeg(emitter.angle.highMax)
    }

}
