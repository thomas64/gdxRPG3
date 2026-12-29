package nl.t64.cot.screens

import com.badlogic.gdx.Graphics
import nl.t64.cot.constants.Constant
import kotlin.math.min


private const val MAX_SECONDS_PER_FRAME: Float = 0.1f

class VirtualGraphics(
    private val realGraphics: Graphics
) : Graphics by realGraphics {

    val realWidth: Int get() = realGraphics.backBufferWidth
    val realHeight: Int get() = realGraphics.backBufferHeight

    override fun getWidth(): Int = Constant.SCREEN_WIDTH
    override fun getHeight(): Int = Constant.SCREEN_HEIGHT
    override fun getBackBufferWidth(): Int = Constant.SCREEN_WIDTH
    override fun getBackBufferHeight(): Int = Constant.SCREEN_HEIGHT
    override fun getDeltaTime(): Float = min(realGraphics.deltaTime, MAX_SECONDS_PER_FRAME)

}
