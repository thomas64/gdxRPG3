package nl.t64.cot.screens.world.entity

import com.badlogic.gdx.graphics.g2d.Animation
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Vector2
import ktx.collections.GdxArray
import ktx.collections.gdxArrayOf
import nl.t64.cot.Utils
import nl.t64.cot.constants.Constant


abstract class GraphicsComponent : Component {

    protected var frameTime = 0f
    protected var frameDuration = 0f
    protected lateinit var currentFrame: TextureRegion
    protected lateinit var state: EntityState
    protected lateinit var position: Vector2
    protected lateinit var direction: Direction
    protected lateinit var walkNorthAnimation: Animation<TextureRegion>
    protected lateinit var walkSouthAnimation: Animation<TextureRegion>
    protected lateinit var walkWestAnimation: Animation<TextureRegion>
    protected lateinit var walkEastAnimation: Animation<TextureRegion>

    abstract fun update(dt: Float)
    abstract fun render(batch: Batch)
    abstract fun renderOnMiniMap(entity: Entity, batch: Batch, shapeRenderer: ShapeRenderer)

    override fun dispose() {
        // empty
    }

    /** Recomputes [currentFrame] right away (e.g. after a direction change while the world is frozen). */
    protected fun refreshCurrentFrame() {
        if (::state.isInitialized && ::direction.isInitialized) setFrame(0f)
    }

    open fun setFrame(dt: Float) {
        when (state) {
            EntityState.INVISIBLE -> return
            EntityState.IDLE,
            EntityState.ALIGNING,
            EntityState.STANDING,
            EntityState.GUARDING,
            EntityState.NO_BUMP,
            EntityState.FIXED -> {
                setCurrentFrame(Constant.NO_FRAMES)
                // the next line sets player always just 1 dt moment before the end of normal stance when standing still.
                frameTime = frameDuration - dt
            }
            EntityState.WALKING,
            EntityState.FLYING,
            EntityState.PLAYING,
            EntityState.RUNNING,
            EntityState.CRAWLING,
            EntityState.IDLE_ANIMATING -> {
                frameTime = (frameTime + dt) % 12 // dividable by 0.15, 0.25 and 0.5, these are player speed frames.
                if (frameDuration == Constant.NO_FRAMES) { // no player animation when high speed moving.
                    setCurrentFrame(Constant.NO_FRAMES)
                } else {
                    setCurrentFrame(frameTime)
                }
            }
            else -> throw IllegalArgumentException("EntityState '$state' not usable.")
        }
    }

    private fun setCurrentFrame(newFrameTime: Float) {
        val frameTime1 = newFrameTime.takeIf { it >= 0 } ?: Constant.NO_FRAMES

        currentFrame = when (direction) {
            Direction.NORTH -> walkNorthAnimation.getKeyFrame(frameTime1)
            Direction.SOUTH -> walkSouthAnimation.getKeyFrame(frameTime1)
            Direction.WEST, Direction.NORTH_WEST, Direction.SOUTH_WEST -> walkWestAnimation.getKeyFrame(frameTime1)
            Direction.EAST, Direction.NORTH_EAST, Direction.SOUTH_EAST -> walkEastAnimation.getKeyFrame(frameTime1)
            Direction.NONE -> throw IllegalArgumentException("Direction 'NONE' is not usable.")
        }
    }

    fun setNewFrameDuration(moveSpeed: Float) {
        frameDuration = getFrameDuration(moveSpeed)
        walkNorthAnimation.frameDuration = frameDuration
        walkSouthAnimation.frameDuration = frameDuration
        walkWestAnimation.frameDuration = frameDuration
        walkEastAnimation.frameDuration = frameDuration
    }

    fun loadWalkingAnimation(spriteId: String) {
        val textureFrames: Array<Array<TextureRegion>> = Utils.getCharImage(spriteId)

        val walkSouthFrames: GdxArray<TextureRegion> = gdxArrayOf(textureFrames[0][1], textureFrames[0][0], textureFrames[0][1], textureFrames[0][2])
        val walkWestFrames: GdxArray<TextureRegion> = gdxArrayOf(textureFrames[1][1], textureFrames[1][0], textureFrames[1][1], textureFrames[1][2])
        val walkEastFrames: GdxArray<TextureRegion> = gdxArrayOf(textureFrames[2][1], textureFrames[2][0], textureFrames[2][1], textureFrames[2][2])
        val walkNorthFrames: GdxArray<TextureRegion> = gdxArrayOf(textureFrames[3][1], textureFrames[3][0], textureFrames[3][1], textureFrames[3][2])

        walkSouthAnimation = Animation(frameDuration, walkSouthFrames, Animation.PlayMode.LOOP)
        walkWestAnimation = Animation(frameDuration, walkWestFrames, Animation.PlayMode.LOOP)
        walkEastAnimation = Animation(frameDuration, walkEastFrames, Animation.PlayMode.LOOP)
        walkNorthAnimation = Animation(frameDuration, walkNorthFrames, Animation.PlayMode.LOOP)
    }

    open fun getFrameDuration(moveSpeed: Float): Float {
        return when (moveSpeed) {
            Constant.MOVE_SPEED_1 -> Constant.NORMAL_FRAMES
            Constant.MOVE_SPEED_2 -> Constant.NORMAL_FRAMES
            Constant.MOVE_SPEED_3 -> Constant.FAST_FRAMES
            Constant.MOVE_SPEED_4 -> Constant.NO_FRAMES
            else -> frameDuration
        }
    }

    open fun getAnimation(): Animation<TextureRegion> {
        throw IllegalStateException("Implement this method in child if necessary.")
    }

}
