package nl.t64.cot.screens.dialog

import com.badlogic.gdx.graphics.Color
import com.github.tommyettinger.textra.Styles
import com.github.tommyettinger.textra.TypingLabel
import nl.t64.cot.screens.FontProvider


/**
 * A TypingLabel that shows its text at once, so it only adds support for text effects like {GRADIENT}.
 * Don't use it for text with key hints like `[A]`, because a TypingLabel swallows unknown `[tags]`.
 */
fun createLabelWithTextEffects(text: String, alignment: Int): TypingLabel {
    val style = Styles.LabelStyle(FontProvider.typingInconsolata24, Color.BLACK)
    return TypingLabel("[BLACK]$text", style).apply {
        setAlignment(alignment)
        skipToTheEnd()
    }
}
