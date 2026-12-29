package nl.t64.cot.screens

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.FrameBuffer
import com.badlogic.gdx.utils.ScreenUtils
import com.badlogic.gdx.utils.viewport.FitViewport
import com.badlogic.gdx.utils.viewport.Viewport
import nl.t64.cot.constants.Constant


private const val REAL_SCREEN_HANDLE: Int = 0
private const val VIRTUAL_WIDTH: Float = Constant.SCREEN_WIDTH.toFloat()
private const val VIRTUAL_HEIGHT: Float = Constant.SCREEN_HEIGHT.toFloat()

class VirtualScreen : FrameBuffer(
    Pixmap.Format.RGBA8888, Constant.SCREEN_WIDTH, Constant.SCREEN_HEIGHT, false
) {

    private val viewport: Viewport = FitViewport(VIRTUAL_WIDTH, VIRTUAL_HEIGHT)
    private val batch: SpriteBatch = SpriteBatch().apply { disableBlending() }

    init {
        makeOtherFrameBuffersReturnToThisOne()
    }

    fun render(renderGame: () -> Unit) {
        installVirtualGraphics()
        begin()
        renderGame.invoke()
        drawOnRealScreen()
        switchBackToVirtualScreen()
    }

    fun installVirtualGraphics() {
        if (Gdx.graphics !is VirtualGraphics) {
            Gdx.graphics = VirtualGraphics(Gdx.graphics)
        }
    }

    override fun dispose() {
        batch.dispose()
        super.dispose()
    }

    private fun makeOtherFrameBuffersReturnToThisOne() {
        defaultFramebufferHandle = framebufferHandle
    }

    private fun drawOnRealScreen() {
        val graphics: VirtualGraphics = Gdx.graphics as VirtualGraphics
        Gdx.gl.glBindFramebuffer(GL20.GL_FRAMEBUFFER, REAL_SCREEN_HANDLE)
        ScreenUtils.clear(Color.BLACK)
        viewport.update(graphics.realWidth, graphics.realHeight, true)
        batch.projectionMatrix = viewport.camera.combined
        batch.begin()
        batch.draw(colorBufferTexture, 0f, 0f, VIRTUAL_WIDTH, VIRTUAL_HEIGHT, 0f, 0f, 1f, 1f)
        batch.end()
    }

    private fun switchBackToVirtualScreen() {
        begin()
    }

}
