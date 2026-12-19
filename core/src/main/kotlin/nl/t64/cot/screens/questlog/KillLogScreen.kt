package nl.t64.cot.screens.questlog

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.scenes.scene2d.ui.*
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle
import com.badlogic.gdx.scenes.scene2d.utils.Drawable
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable
import nl.t64.cot.Utils
import nl.t64.cot.Utils.gameData
import nl.t64.cot.Utils.preferenceManager
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.components.battle.EnemyDatabase
import nl.t64.cot.components.battle.EnemyFamily
import nl.t64.cot.constants.ScreenType
import nl.t64.cot.screens.FontProvider
import nl.t64.cot.screens.ParchmentScreen
import nl.t64.cot.screens.inventory.InventoryScreen
import nl.t64.cot.toTexture


private const val CARDS_PADDING_LEFT = 63f
private const val CARDS_PADDING_RIGHT = 62f
private const val CARDS_PADDING_BOTTOM = 50f
private const val CARDS_PADDING_TOP = 50f
private const val CARD_SPACING = 26f
private const val CARD_COLUMNS = 3
private const val SCROLL_STEP = 96f
private const val LABEL_PADDING_LEFT = 300f
private const val LABEL_PADDING_BOTTOM = 36f
private const val PROGRESS_FILL_ALPHA = 0.4f
private const val CHEAT_KILLS_ADDED = 10
private const val CHEAT_KILLS_REMOVED = 5

class KillLogScreen : ParchmentScreen() {

    private val progressFillTexture: Texture = createProgressFillTexture()
    private val progressFill: Drawable = TextureRegionDrawable(progressFillTexture)
    private val cards: List<KillCardTable> = createCards()
    private val cardGrid: Table = Table().apply {
        top()
        defaults().space(CARD_SPACING)
    }
    private val cardScrollPane: ScrollPane = createCardScrollPane()
    private val buttonLabel: Label = Label("", LabelStyle(FontProvider.default, Color.BLACK))

    override fun show() {
        setInputProcessors(stage)
        fillStage()
        stage.scrollFocus = cardScrollPane
        populateCards()
        setPositions()
        cardScrollPane.scrollY = 0f
        cardScrollPane.updateVisualScroll()
    }

    override fun render(dt: Float) {
        renderStage(dt)
    }

    override fun dispose() {
        super.dispose()
        progressFillTexture.dispose()
    }

    private fun populateCards() {
        val unlockedCards: List<KillCardTable> = cards.filter { it.isUnlocked() }
        rebuildCardGrid(unlockedCards)
        unlockedCards.forEach { it.populate() }
    }

    private fun createProgressFillTexture(): Texture {
        val progressFillColor: Color = Color(TITLE_PROGRESS_COLOR).apply { a = PROGRESS_FILL_ALPHA }
        return progressFillColor.toTexture()
    }

    private fun createCards(): List<KillCardTable> {
        val familyCards: List<KillCardTable> = EnemyFamily.entries
            .filter { it != EnemyFamily.BOSSES }
            .filter { EnemyDatabase.getAllTypesOf(it).isNotEmpty() }
            .map { KillCardTable.createFor(it, progressFill) }
        return listOf(KillCardTable.createOverall(progressFill)) + familyCards
    }

    private fun createCardScrollPane(): ScrollPane {
        return ScrollPane(cardGrid).apply {
            setOverscroll(false, false)
            fadeScrollBars = false
            setScrollingDisabled(true, false)
            setForceScroll(false, false)
        }
    }

    private fun rebuildCardGrid(unlockedCards: List<KillCardTable>) {
        cardGrid.clearChildren()
        unlockedCards.map { it.window }.chunked(CARD_COLUMNS).forEach { windowsOnOneRow ->
            windowsOnOneRow.forEach { cardGrid.add(it).uniform().growX().fillY() }
            repeat(CARD_COLUMNS - windowsOnOneRow.size) { cardGrid.add().uniform().growX() }
            cardGrid.row()
        }
    }

    private fun fillStage() {
        stage.addActor(cardScrollPane)
        buttonLabel.setText(createText())
        stage.addActor(buttonLabel)
        stage.addListener(KillLogScreenListener({ closeScreen() },
                                                { openInventoryScreen() },
                                                { switchToScreenOnSameParchment(ScreenType.QUEST_LOG) },
                                                { cardScrollPane.scrollY -= SCROLL_STEP },
                                                { cardScrollPane.scrollY += SCROLL_STEP },
                                                { cheatChangeKills(CHEAT_KILLS_ADDED) },
                                                { cheatChangeKills(-CHEAT_KILLS_REMOVED) }))
    }

    private fun openInventoryScreen() {
        val (screenshot: Image, parchment: Image) = getBackground()
        InventoryScreen.loadFromKillLog(screenshot, parchment)
    }

    private fun createText(): String {
        return if (Utils.isGamepadConnected()) {
            "[X] Quests      [B] Close"
        } else {
            "[K] Quests      [L] Close"
        }
    }

    private fun setPositions() {
        val cardsWidth: Float = Gdx.graphics.width - CARDS_PADDING_LEFT - CARDS_PADDING_RIGHT
        val cardsHeight: Float = Gdx.graphics.height - CARDS_PADDING_BOTTOM - CARDS_PADDING_TOP
        cardScrollPane.setBounds(CARDS_PADDING_LEFT, CARDS_PADDING_BOTTOM, cardsWidth, cardsHeight)
        buttonLabel.setPosition(LABEL_PADDING_LEFT, LABEL_PADDING_BOTTOM)
    }

    private fun cheatChangeKills(difference: Int) {
        if (preferenceManager.isDebugModeOn) {
            playSe(AudioEvent.SE_MENU_ERROR)
            gameData.kills.changeKillsOfEveryType(difference)
            populateCards()
        }
    }

}
