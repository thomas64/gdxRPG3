package nl.t64.cot.screens.questlog

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.NinePatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.ui.*
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle
import com.badlogic.gdx.scenes.scene2d.utils.Drawable
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable
import com.badlogic.gdx.utils.Align
import nl.t64.cot.Utils
import nl.t64.cot.Utils.gameData
import nl.t64.cot.Utils.resourceManager
import nl.t64.cot.components.battle.EnemyFamily
import nl.t64.cot.components.kill.KillTitle
import nl.t64.cot.constants.Constant
import nl.t64.cot.screens.FontProvider


private const val CURRENT_TITLE_HEIGHT = 40f
private const val PROGRESS_BAR_HEIGHT = 30f
private const val PROGRESS_BAR_PAD_TOP = 8f
private const val TITLE_BOX_SIZE = 22f
private const val TITLE_BOX_SPACING = 6f
private const val TITLE_BOXES_PAD_RIGHT = 12f
private const val PREVIOUS_TITLES_SEPARATOR = "    "
private const val NON_BREAKING_SPACE = '\u00A0'
private const val PREVIOUS_TITLE_ALPHA = 0.7f
private const val OPAQUE_EDGE_OF_TIER_FRAME = 1
private const val TIER_GLOW_WIDTH = 8
private const val TIER_GLOW_SCALE = 0.375f
private const val TIER_GLOW_ALPHA = 0.3f
private const val NO_TITLE_YET = "No title yet"
private const val EVERY_TITLE_EARNED = "Mastered"
internal val TITLE_PROGRESS_COLOR = Color(0.45f, 0.3f, 0.15f, 1f)
private val PREVIOUS_TITLE_COLOR = Color(TITLE_PROGRESS_COLOR).apply { a = PREVIOUS_TITLE_ALPHA }
private val TIER_OF_EACH_TITLE: List<String> =
    listOf(Constant.FINE, Constant.SPECIALIST, Constant.MASTERWORK, Constant.EPIC, Constant.LEGENDARY)

internal class TitleProgressTable(
    private val killTitles: List<KillTitle>,
    private val familyWithCritBonus: EnemyFamily?,
    private val progressFill: Drawable
) {

    val container: Table = Table()

    fun populate() {
        val currentTitle: KillTitle? = gameData.kills.getCurrentTitleOutOf(killTitles)
        container.clearChildren()
        container.addCurrentTitle(currentTitle)
        container.addPreviousTitles(currentTitle)
        container.addCritBonus()
        container.addProgressBar()
    }

    private fun Table.addCurrentTitle(currentTitle: KillTitle?) {
        this.add(createCurrentTitleLabel(currentTitle)).height(CURRENT_TITLE_HEIGHT).row()
    }

    private fun createCurrentTitleLabel(currentTitle: KillTitle?): Label {
        return if (currentTitle == null) {
            Label(NO_TITLE_YET, LabelStyle(FontProvider.spectralExtraBold20, Color.GRAY))
        } else {
            Label(currentTitle.title, LabelStyle(FontProvider.spectralExtraBold28, Constant.DARK_RED))
        }
    }

    private fun Table.addPreviousTitles(currentTitle: KillTitle?) {
        val previousTitles: List<KillTitle> = killTitles.filter { gameData.kills.hasEarned(it) && it != currentTitle }
        val text: String = previousTitles
            .map { it.title.replace(' ', NON_BREAKING_SPACE) }
            .joinToString(PREVIOUS_TITLES_SEPARATOR)
        val font: BitmapFont = FontProvider.spectralRegular17
        val label = Label(text, LabelStyle(font, PREVIOUS_TITLE_COLOR)).apply {
            setAlignment(Align.center)
            wrap = true
        }
        this.add(label).growX().minHeight(font.lineHeight).row()
    }

    private fun Table.addCritBonus() {
        val font: BitmapFont = FontProvider.spectralRegular17
        val label = Label(createCritBonusText(), LabelStyle(font, Constant.DARK_RED))
        this.add(label).minHeight(font.lineHeight).row()
    }

    private fun createCritBonusText(): String {
        val family: EnemyFamily = familyWithCritBonus ?: return ""
        val critBonus: Int = gameData.kills.getCritBonusAgainst(family)
        return if (critBonus > 0) "+$critBonus% Critical hit vs ${family.title}" else ""
    }

    private fun Table.addProgressBar() {
        val titleBoxesWithProgressBar: Table = Table().apply {
            add(createTitleBoxes()).padRight(TITLE_BOXES_PAD_RIGHT)
            add(createProgressBar()).growX().height(PROGRESS_BAR_HEIGHT)
        }
        this.add(titleBoxesWithProgressBar).growX().padTop(PROGRESS_BAR_PAD_TOP).row()
    }

    private fun createTitleBoxes(): Table {
        return Table().apply {
            defaults().size(TITLE_BOX_SIZE).space(TITLE_BOX_SPACING)
            killTitles.forEachIndexed { index, killTitle -> add(createTitleBox(killTitle, TIER_OF_EACH_TITLE[index])) }
        }
    }

    private fun createTitleBox(killTitle: KillTitle, tier: String): Actor {
        return if (gameData.kills.hasEarned(killTitle)) {
            Stack(createTierColor(tier), Image(Utils.createFullBorderBlack()))
        } else {
            createTierGlow(tier)
        }
    }

    private fun createTierGlow(tier: String): Image {
        val tierFrame: TextureRegion = resourceManager.getAtlasTexture(tier)
        val tierGlow = NinePatch(tierFrame, TIER_GLOW_WIDTH, TIER_GLOW_WIDTH, TIER_GLOW_WIDTH, TIER_GLOW_WIDTH)
        tierGlow.scale(TIER_GLOW_SCALE, TIER_GLOW_SCALE)
        return Image(NinePatchDrawable(tierGlow)).apply { color.a = TIER_GLOW_ALPHA }
    }

    private fun createTierColor(tier: String): Image {
        val tierFrame: TextureRegion = resourceManager.getAtlasTexture(tier)
        val tierPixel = TextureRegion(tierFrame, OPAQUE_EDGE_OF_TIER_FRAME, tierFrame.regionHeight / 2, 1, 1)
        return Image(tierPixel)
    }

    private fun createProgressBar(): Stack {
        val nextTitle: KillTitle? = killTitles.firstOrNull { !gameData.kills.hasEarned(it) }
        val titleOfProgressBar: KillTitle = nextTitle ?: killTitles.last()
        return Stack().apply {
            add(createFill(titleOfProgressBar.getProgressFraction(gameData.kills)))
            add(Image(Utils.createFullBorderBlack()))
            add(createCaption(titleOfProgressBar, isEveryTitleEarned = nextTitle == null))
        }
    }

    private fun createFill(fraction: Float): Table {
        return Table().apply {
            left()
            add(Image(progressFill)).width(Value.percentWidth(fraction, this)).growY()
        }
    }

    private fun createCaption(titleOfProgressBar: KillTitle, isEveryTitleEarned: Boolean): Label {
        val progress = "(${titleOfProgressBar.createProgressText(gameData.kills)})"
        val goal: String = if (isEveryTitleEarned) EVERY_TITLE_EARNED else titleOfProgressBar.requirement
        val caption = "$goal   $progress"
        return Label(caption, LabelStyle(FontProvider.spectralExtraBold20, Color.BLACK)).apply {
            setAlignment(Align.center)
        }
    }

}
