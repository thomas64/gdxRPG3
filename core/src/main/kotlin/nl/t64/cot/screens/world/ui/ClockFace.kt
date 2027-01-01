package nl.t64.cot.screens.world.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.Texture.TextureFilter
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.scenes.scene2d.Group
import com.badlogic.gdx.scenes.scene2d.ui.Image
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle
import com.badlogic.gdx.utils.Align
import nl.t64.cot.disposeAndClear
import nl.t64.cot.screens.FontProvider
import java.time.LocalTime


private const val UNSCALED_SIZE = 260f

private const val RING_RADIUS = 122f
private const val RING_WIDTH = 2f
private const val HOUR_MARK_LENGTH = 9f
private const val HIGHLIGHTED_MARK_LENGTH = 40f
private const val MARK_WIDTH = 2f
private const val NUMBER_RADIUS = 96f

private const val HOUR_HAND_LENGTH = 80f
private const val MINUTE_HAND_LENGTH = 120f
private const val HAND_TAIL_LENGTH = 16f
private const val HAND_IMAGE_WIDTH = 8f

private const val HOURS_ON_CLOCK = 12
private const val MINUTES_IN_HOUR = 60
private const val DEGREES_PER_HOUR = 30f
private const val DEGREES_PER_MINUTE = 6f

private const val TEXTURE_SCALE = 4

private val HIGHLIGHT_COLOR: Color = Color.RED

private val HOUR_HAND_SHAPE: List<HandSection> = listOf(HandSection(1f, 4f),
                                                        HandSection(73f, 4f),
                                                        HandSection(79f, 0f))
private val MINUTE_HAND_SHAPE: List<HandSection> = listOf(HandSection(1f, 3f),
                                                          HandSection(113f, 2f),
                                                          HandSection(119f, 0f))

private class HandSection(
    val distanceFromTail: Float,
    val width: Float
)

internal class ClockFace(
    private val size: Float,
    private val lineColor: Color,
    hasNumbers: Boolean = false,
    private val highlightedTime: LocalTime? = null
) : Group() {

    private val lengthScale: Float = size / UNSCALED_SIZE
    private val ringRadius: Float = RING_RADIUS * lengthScale
    private val center: Float = size / 2f
    private val transparentLineColor = Color(lineColor.r, lineColor.g, lineColor.b, 0f)
    private val texturesToDispose: MutableSet<Texture> = mutableSetOf()
    private val hourHand: Image = createHand(HOUR_HAND_LENGTH, HOUR_HAND_SHAPE)
    private val minuteHand: Image = createHand(MINUTE_HAND_LENGTH, MINUTE_HAND_SHAPE)

    init {
        super.setSize(size, size)
        super.addActor(createDial())
        if (hasNumbers) {
            (1..HOURS_ON_CLOCK).forEach { super.addActor(createNumber(it)) }
        }
        super.addActor(hourHand)
        super.addActor(minuteHand)
    }

    fun dispose() {
        texturesToDispose.disposeAndClear()
    }

    fun showTime(time: LocalTime) {
        hourHand.rotation = -time.toHourHandDegrees()
        minuteHand.rotation = -time.minute * DEGREES_PER_MINUTE
    }

    fun tint(color: Color) {
        super.getChildren().forEach { it.color = color }
    }

    private fun createDial(): Image {
        val pixmap: Pixmap = createPixmap(size, size)
        pixmap.drawRing()
        repeat(HOURS_ON_CLOCK) { pixmap.drawMark(it * DEGREES_PER_HOUR, HOUR_MARK_LENGTH, lineColor) }
        highlightedTime?.let { pixmap.drawMark(it.toHourHandDegrees(), HIGHLIGHTED_MARK_LENGTH, HIGHLIGHT_COLOR) }
        return pixmap.toImage(size, size)
    }

    private fun Pixmap.drawRing() {
        this.fillCircleInCenter(ringRadius, lineColor)
        this.fillCircleInCenter(ringRadius - RING_WIDTH, transparentLineColor)
    }

    private fun Pixmap.drawMark(degrees: Float, length: Float, color: Color) {
        val direction = Vector2(MathUtils.sinDeg(degrees), -MathUtils.cosDeg(degrees))
        val halfWidth: Vector2 = Vector2(-direction.y, direction.x).scl(MARK_WIDTH / 2f)
        val start: Vector2 = Vector2(center, center).mulAdd(direction, ringRadius - length * lengthScale)
        val end: Vector2 = Vector2(center, center).mulAdd(direction, ringRadius - RING_WIDTH / 2f)
        this.fillQuad(Vector2(start).sub(halfWidth),
                      Vector2(start).add(halfWidth),
                      Vector2(end).add(halfWidth),
                      Vector2(end).sub(halfWidth),
                      color)
    }

    private fun createNumber(hour: Int): Label {
        val degrees: Float = hour * DEGREES_PER_HOUR
        return Label(hour.toString(), LabelStyle(FontProvider.spectralExtraBold20, lineColor)).apply {
            setPosition(center + NUMBER_RADIUS * lengthScale * MathUtils.sinDeg(degrees),
                        center + NUMBER_RADIUS * lengthScale * MathUtils.cosDeg(degrees),
                        Align.center)
        }
    }

    private fun createHand(unscaledLength: Float, shape: List<HandSection>): Image {
        val handLength: Float = unscaledLength * lengthScale
        val pixmap: Pixmap = createPixmap(HAND_IMAGE_WIDTH, handLength)
        shape.zipWithNext { from, to -> pixmap.drawHandPart(handLength, from, to) }
        return pixmap.toImage(HAND_IMAGE_WIDTH, handLength).apply {
            setOrigin(HAND_IMAGE_WIDTH / 2f, HAND_TAIL_LENGTH * lengthScale)
            setPosition(center - originX, center - originY)
        }
    }

    private fun Pixmap.drawHandPart(handLength: Float, from: HandSection, to: HandSection) {
        val middle: Float = HAND_IMAGE_WIDTH / 2f
        val fromY: Float = handLength - from.distanceFromTail * lengthScale
        val toY: Float = handLength - to.distanceFromTail * lengthScale
        this.fillQuad(Vector2(middle - from.width / 2f, fromY),
                      Vector2(middle + from.width / 2f, fromY),
                      Vector2(middle + to.width / 2f, toY),
                      Vector2(middle - to.width / 2f, toY),
                      lineColor)
    }

    private fun createPixmap(width: Float, height: Float): Pixmap {
        return Pixmap(width.toPixels(), height.toPixels(), Pixmap.Format.RGBA8888).apply {
            blending = Pixmap.Blending.None
            setColor(transparentLineColor)
            fill()
        }
    }

    private fun Pixmap.fillCircleInCenter(radius: Float, color: Color) {
        this.setColor(color)
        this.fillCircle(center.toPixels(), center.toPixels(), radius.toPixels())
    }

    private fun Pixmap.fillQuad(corner1: Vector2, corner2: Vector2, corner3: Vector2, corner4: Vector2, color: Color) {
        this.setColor(color)
        this.fillTriangleBetween(corner1, corner2, corner3)
        this.fillTriangleBetween(corner1, corner3, corner4)
    }

    private fun Pixmap.fillTriangleBetween(corner1: Vector2, corner2: Vector2, corner3: Vector2) {
        this.fillTriangle(corner1.x.toPixels(), corner1.y.toPixels(),
                          corner2.x.toPixels(), corner2.y.toPixels(),
                          corner3.x.toPixels(), corner3.y.toPixels())
    }

    private fun LocalTime.toHourHandDegrees(): Float {
        val hoursPassed: Float = this.hour % HOURS_ON_CLOCK + this.minute / MINUTES_IN_HOUR.toFloat()
        return hoursPassed * DEGREES_PER_HOUR
    }

    private fun Float.toPixels(): Int {
        return MathUtils.round(this * TEXTURE_SCALE)
    }

    private fun Pixmap.toImage(width: Float, height: Float): Image {
        val texture = Texture(this, true)
        texture.setFilter(TextureFilter.MipMapLinearLinear, TextureFilter.Linear)
        texturesToDispose.add(texture)
        this.dispose()
        return Image(texture).apply { setSize(width, height) }
    }

}
