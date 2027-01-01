package nl.t64.cot.screens.battle.hud

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.ui.*
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle
import com.badlogic.gdx.scenes.scene2d.utils.Drawable
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.Scaling
import ktx.assets.disposeSafely
import nl.t64.cot.Utils
import nl.t64.cot.Utils.gameData
import nl.t64.cot.Utils.resourceManager
import nl.t64.cot.components.battle.Character
import nl.t64.cot.components.battle.EnemyItem
import nl.t64.cot.components.battle.Participant
import nl.t64.cot.components.party.HeroItem
import nl.t64.cot.components.party.inventory.InventoryGroup
import nl.t64.cot.components.party.inventory.InventoryItem
import nl.t64.cot.components.party.stats.StatItemId
import nl.t64.cot.constants.Constant
import nl.t64.cot.disposeAndClear
import nl.t64.cot.screens.FontProvider
import nl.t64.cot.toTexture
import kotlin.math.abs
import kotlin.math.pow


private const val TITLE_TEXT = "Battle...!"
private const val BAR_WIDTH = 145f
private const val BAR_HEIGHT = 18f
private const val FLED_FACE_ALPHA = 0.4f
private const val OUT_OF_SIGHT_GAP: Float = 20f
private const val OUT_OF_SIGHT_MAXIMUM_ALPHA: Float = 0.5f
private const val OUT_OF_SIGHT_MINIMUM_ALPHA: Float = 0.15f
private const val OUT_OF_SIGHT_ALPHA_FACTOR_PER_STEP: Float = 0.65f

private val COST_COLOR: Color = Color.ORANGE
private val UNAFFORDABLE_COST_COLOR: Color = Color.RED
private val HP_LOSS_COLOR: Color = Color.PURPLE
private val HP_GAIN_COLOR: Color = Color.LIME
private val SP_GAIN_COLOR: Color = Color.CYAN

class BattleHudBuilder {

    private val colorTextureCache: MutableMap<Color, Texture> = mutableMapOf()
    private val tableSkin: Skin = createSkin()
    private val smallFontStyle = LabelStyle(FontProvider.default, Color.WHITE)
    private val transparent: Drawable = Utils.createTransparency()
    private val combined: Drawable = Utils.createCombinedDrawable(transparent, Utils.createFullBorderWhite())

    fun createBattleTitle(): Label {
        val style = LabelStyle(FontProvider.spectralRegular24, Color.WHITE)
        return Label(TITLE_TEXT, style).apply {
            setPosition((Gdx.graphics.width / 2f) - (width / 2f), (Gdx.graphics.height / 2f) - (height / 2f))
            isVisible = false
        }
    }

    fun dispose() {
        colorTextureCache.disposeAndClear()
        tableSkin.disposeSafely()
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    fun createHeroTable(heroes: List<HeroItem>,
                        getDisplayedAp: (Character) -> Int,
                        getExpectedChanges: (Character) -> ExpectedChanges,
                        hasFled: (Character) -> Boolean,
                        isTarget: (Character) -> Boolean,
                        isInTargetRange: (Character) -> Boolean,
                        currentParticipantName: String
    ): Table {
        return Table(tableSkin).apply {
            defaults().height(Constant.FACE_SIZE).spaceBottom(4f)
            columnDefaults(0).width(Constant.FACE_SIZE)
            top().left()
            setPosition(20f, Gdx.graphics.height - 20f)
            heroes.forEach { addHero(it, getDisplayedAp, getExpectedChanges, hasFled, isTarget, isInTargetRange, currentParticipantName) }
        }
    }

    private fun Table.addHero(hero: HeroItem,
                              getDisplayedAp: (Character) -> Int,
                              getExpectedChanges: (Character) -> ExpectedChanges,
                              hasFled: (Character) -> Boolean,
                              isTarget: (Character) -> Boolean,
                              isInTargetRange: (Character) -> Boolean,
                              currentParticipantName: String
    ) {
        val statsStack = Stack()
        statsStack.add(createStatsTableFor(hero, getDisplayedAp.invoke(hero), getExpectedChanges.invoke(hero)))
        statsStack.add(createWeaponSlotFor(hero))
        statsStack.add(createShieldSlotFor(hero))
        statsStack.add(Image(Utils.createFullBorderWhite()))

        if (hasFled.invoke(hero)) {
            add(createFledFaceImage(hero))
        } else {
            add(createHeroFace(hero, isTarget.invoke(hero), isInTargetRange.invoke(hero), isActing = hero.name == currentParticipantName))
        }
        add(statsStack).row()
    }

    private fun createStatsTableFor(hero: HeroItem, displayedAp: Int, expectedChanges: ExpectedChanges): Table {
        val maximumAP: Int = hero.getCalculatedActionPoints()

        return Table(tableSkin).apply {
            defaults().left().height(30f)
            add(hero.name).width(185f).colspan(2).padLeft(10f).padRight(10f).row()
            add("HP:").width(40f).padLeft(10f)
            add(createHpBar(hero, expectedChanges.hpChange, showLabel = true)).width(BAR_WIDTH).height(BAR_HEIGHT).padRight(10f).row()
            add("SP:").width(40f).padLeft(10f)
            add(createSpBar(hero, expectedChanges.spCost, expectedChanges.spGain)).width(BAR_WIDTH).height(BAR_HEIGHT).padRight(10f).row()
            add("AP:").width(40f).padLeft(10f)
            add(createApDots(displayedAp, maximumAP, expectedChanges.apCost, expectedChanges.apGain)).width(BAR_WIDTH).height(BAR_HEIGHT).padRight(10f).row()
            background = transparent
        }
    }

    private fun createWeaponSlotFor(hero: HeroItem): Table {
        val weaponItem: InventoryItem? = hero.getInventoryItem(InventoryGroup.WEAPON)
        val weaponStack = Stack().apply {
            if (weaponItem != null) {
                val textureRegion = resourceManager.getAtlasTexture(weaponItem.id)
                val image = Image(textureRegion).apply { setScaling(Scaling.fit) }
                val container = Container(image).top().right().size(35f).padTop(5f).padRight(45f)
                add(container)
            }
            val image = Image(Utils.createFullBorderWhite())
            val container = Container(image).top().right().size(35f).padTop(5f).padRight(45f)
            add(container)
        }
        return Table(tableSkin).apply {
            add(weaponStack).width(205f).height(Constant.FACE_SIZE)
        }
    }

    private fun createShieldSlotFor(hero: HeroItem): Table {
        val shieldItem: InventoryItem? = hero.getInventoryItem(InventoryGroup.SHIELD)
        val shieldStack = Stack().apply {
            if (shieldItem != null) {
                val textureRegion = resourceManager.getAtlasTexture(shieldItem.id)
                val image = Image(textureRegion).apply { setScaling(Scaling.fit) }
                val container = Container(image).top().right().size(35f).padTop(5f).padRight(5f)
                add(container)
            }
            val image = Image(Utils.createFullBorderWhite())
            val container = Container(image).top().right().size(35f).padTop(5f).padRight(5f)
            add(container)
        }
        return Table(tableSkin).apply {
            add(shieldStack).width(205f).height(Constant.FACE_SIZE)
        }
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    fun createEnemyTable(enemies: List<EnemyItem>,
                         getDisplayedAp: (Character) -> Int,
                         getExpectedHpChange: (Character) -> Int,
                         isTarget: (Character) -> Boolean,
                         isInTargetRange: (Character) -> Boolean,
                         currentParticipantName: String
    ): Table {
        return Table(tableSkin).apply {
            defaults().height(Constant.FACE_SIZE).spaceBottom(4f)
            columnDefaults(1).width(Constant.FACE_SIZE)
            top().right()
            setPosition(Gdx.graphics.width - 20f, Gdx.graphics.height - 20f)
            enemies.forEach { addEnemy(it, getDisplayedAp, getExpectedHpChange, isTarget, isInTargetRange, currentParticipantName) }
        }
    }

    private fun Table.addEnemy(enemy: EnemyItem,
                               getDisplayedAp: (Character) -> Int,
                               getExpectedHpChange: (Character) -> Int,
                               isTarget: (Character) -> Boolean,
                               isInTargetRange: (Character) -> Boolean,
                               currentParticipantName: String
    ) {
        val isEnemyKnown: Boolean = gameData.inventory.containsBook(enemy.id)
        val statsStack = Stack()
        statsStack.add(createStatsTableFor(enemy, getDisplayedAp, getExpectedHpChange, isEnemyKnown))
        statsStack.add(createWeaponSlotFor(enemy))
        statsStack.add(createShieldSlotFor(enemy))
        statsStack.add(createWeaponStatLabelFor(enemy, isEnemyKnown))
        statsStack.add(Image(Utils.createFullBorderWhite()))

        val enemyFace: Actor = createEnemyFace(enemy,
                                               isTarget.invoke(enemy),
                                               isInTargetRange.invoke(enemy),
                                               isActing = enemy.name == currentParticipantName)

        add(statsStack)
        add(enemyFace).row()
    }

    private fun createStatsTableFor(enemy: EnemyItem,
                                    getDisplayedAp: (Character) -> Int,
                                    getExpectedHpChange: (Character) -> Int,
                                    isEnemyKnown: Boolean
    ): Table {
        val displayedAp: Int = getDisplayedAp.invoke(enemy)
        val maximumAP: Int = enemy.getCalculatedActionPoints()

        return Table(tableSkin).apply {
            defaults().left().height(30f)
            top().padTop(42f)
            add(enemy.name).width(185f).colspan(2).padLeft(10f).padRight(10f).row()
            add("HP:").width(40f).padLeft(10f)
            add(createHpBar(enemy, getExpectedHpChange.invoke(enemy), isEnemyKnown)).width(BAR_WIDTH).height(BAR_HEIGHT).padRight(10f).row()
            if (isEnemyKnown) {
                add("AP:").width(40f).padLeft(10f)
                add(createApDots(displayedAp, maximumAP, apCost = 0, expectedApGain = 0)).width(BAR_WIDTH).height(BAR_HEIGHT).padRight(10f).row()
            }
            background = transparent
        }
    }

    private fun createWeaponSlotFor(enemy: EnemyItem): Table {
        // todo, dit is een enorme tijdelijke regel, op deze manier aan de verwijderde bite skill komen, is niet heel flexibel.
        // idee om het op te lossen: attackName: String toevoegen aan EnemyItem, en alleen onderstaande in de json invullen.
        // neem attackName als deze gevuld is met bite of body_slam oid, en als deze leeg is pak het wapen.
        val skillName: String? = when {
            enemy.id.endsWith("_bat") -> "bite"
            enemy.id.endsWith("_slime") || enemy.id.endsWith("_slime_medicine") -> "body_slam"
            enemy.id.endsWith("_imp") -> "scratch"
            else -> enemy.getInventoryItem(InventoryGroup.WEAPON)?.id
        }

        val weaponStack = Stack().apply {
            if (skillName != null) {
                val textureRegion = resourceManager.getAtlasTexture(skillName)
                val image = Image(textureRegion).apply { setScaling(Scaling.fit) }
                val container = Container(image).top().left().size(35f).padTop(5f).padLeft(5f)
                add(container)
            }
            val image = Image(Utils.createFullBorderWhite())
            val container = Container(image).top().left().size(35f).padTop(5f).padLeft(5f)
            add(container)
        }
        return Table(tableSkin).apply {
            add(weaponStack).width(205f).height(Constant.FACE_SIZE)
        }
    }

    private fun createShieldSlotFor(enemy: EnemyItem): Table {
        val shieldItem = enemy.getInventoryItem(InventoryGroup.SHIELD)
        val shieldStack = Stack().apply {
            if (shieldItem != null) {
                val textureRegion = resourceManager.getAtlasTexture(shieldItem.id)
                val image = Image(textureRegion).apply { setScaling(Scaling.fit) }
                val container = Container(image).top().left().size(35f).padTop(5f).padLeft(45f)
                add(container)
            }
            val image = Image(Utils.createFullBorderWhite())
            val container = Container(image).top().left().size(35f).padTop(5f).padLeft(45f)
            add(container)
        }
        return Table(tableSkin).apply {
            add(shieldStack).width(205f).height(Constant.FACE_SIZE)
        }
    }

    private fun createWeaponStatLabelFor(enemy: EnemyItem, isEnemyKnown: Boolean): Container<Label> {
        val label = Label(createWeaponStatText(enemy, isEnemyKnown), smallFontStyle)
        return Container(label).top().left().height(35f).padTop(5f).padLeft(84f)
    }

    private fun createWeaponStatText(enemy: EnemyItem, isEnemyKnown: Boolean): String {
        val weaponStat: StatItemId = enemy.getMinimalOfCurrentWeapon()
        val statWithoutBonus: Int = enemy.getStatWithoutBonusOf(weaponStat)
        val effectiveBonus: Int = enemy.getCalculatedTotalStatOf(weaponStat) - statWithoutBonus
        val statText: String = if (isEnemyKnown) statWithoutBonus.toString() else "?"
        return "${weaponStat.title} $statText${createBonusText(effectiveBonus)}"
    }

    private fun createBonusText(bonus: Int): String {
        return when {
            bonus > 0 -> " + $bonus"
            bonus < 0 -> " - ${abs(bonus)}"
            else -> ""
        }
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    fun createTurnTable(participants: List<Participant>, turnsToWait: Int, enemyCountMap: Map<String, Int>): Table {
        val currentBorderColor: Color = if (turnsToWait == 0) Color.GOLD else Color.CHARTREUSE
        return Table(tableSkin).apply {
            defaults().size(60f).padRight(1f)
            pad(8f)
            participants.forEachIndexed { index, participant ->
                add(createForecastCell(participant, isCurrent = index == turnsToWait, currentBorderColor, enemyCountMap))
            }
            background = combined
            pack()
            setPosition((Gdx.graphics.width - width) / 2f, Gdx.graphics.height - height - 20f)
        }
    }

    fun createTurnOutOfSightImage(participant: Participant, turnsToWait: Int, turnTable: Table): Image {
        return Image(Utils.getCharImage(participant.character.id)[0][1]).apply {
            x = turnTable.x + turnTable.width + OUT_OF_SIGHT_GAP
            y = turnTable.y + (turnTable.height - height) / 2f
            color.a = (OUT_OF_SIGHT_MAXIMUM_ALPHA * OUT_OF_SIGHT_ALPHA_FACTOR_PER_STEP.pow(turnsToWait - 1))
                .coerceAtLeast(OUT_OF_SIGHT_MINIMUM_ALPHA)
        }
    }

    private fun createForecastCell(participant: Participant,
                                   isCurrent: Boolean,
                                   currentBorderColor: Color,
                                   enemyCountMap: Map<String, Int>
    ): Stack {
        return Stack().apply {
            if (isCurrent) {
                add(Constant.GRAY.toImage())
            }
            add(createImageOf(participant))
            add(Image(Utils.createFullBorderWhite()).apply { if (isCurrent) color = currentBorderColor })
            addPossibleForecastCount(participant, enemyCountMap)
            addSpeedOverlay(participant)
        }
    }

    private fun Stack.addSpeedOverlay(participant: Participant) {
        val speedText: String = if (participant.isHero || gameData.inventory.containsBook(participant.character.id)) {
            participant.character.getCalculatedTotalStatOf(StatItemId.SPEED).toString()
        } else {
            "?"
        }
        add(Container(Label(speedText, smallFontStyle)).bottom().right().padRight(2f))
    }

    private fun createImageOf(participant: Participant): Container<Image> {
        return Container(
            Image(Utils.getCharImage(participant.character.id)[0][1])
                .apply { setScaling(Scaling.none) }
        )
    }

    private fun Stack.addPossibleForecastCount(participant: Participant, enemyCountMap: Map<String, Int>) {
        if ((enemyCountMap[participant.character.id] ?: 0) > 1) {
            add(Container(Label(participant.character.name.last().toString(), smallFontStyle)).top().right().padRight(2f))
        }
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    private fun createFledFaceImage(hero: HeroItem): Image {
        return Utils.getFaceImage(hero.id, isFlipped = true)
            .apply { color.a = FLED_FACE_ALPHA }
    }

    private fun createHeroFace(hero: HeroItem, isTarget: Boolean, isInTargetRange: Boolean, isActing: Boolean): Actor {
        val faceImage: Image = createFaceImage(hero, isFlipped = true)
        return when {
            isTarget && isInTargetRange -> createMarkedFace(faceImage, Constant.TARGET_GREEN, Color.CHARTREUSE)
            isTarget -> createMarkedFace(faceImage, Constant.TARGET_GREEN, if (isActing) Color.GOLD else Color.WHITE)
            isActing -> createMarkedFace(faceImage, Constant.GRAY, Color.GOLD)
            else -> faceImage
        }
    }

    private fun createEnemyFace(enemy: EnemyItem, isTarget: Boolean, isInTargetRange: Boolean, isActing: Boolean): Actor {
        val faceImage: Image = createFaceImage(enemy, isFlipped = false)
        return when {
            isTarget -> createMarkedFace(faceImage, Constant.TARGET_RED, if (isInTargetRange) Color.RED else Color.WHITE)
            isActing -> createMarkedFace(faceImage, Constant.GRAY, Color.GOLD)
            else -> faceImage
        }
    }

    private fun createFaceImage(character: Character, isFlipped: Boolean): Image {
        return Utils.getFaceImage(character.id, isFlipped)
            .apply { if (character.isDead) color = Color.DARK_GRAY }
    }

    private fun createMarkedFace(faceImage: Image, backgroundColor: Color, borderColor: Color): Stack {
        return Stack().apply {
            add(backgroundColor.toImage())
            add(faceImage)
            add(Image(Utils.createFullBorderWhite()).apply { color = borderColor })
        }
    }

    private fun createHpBar(character: Character, expectedHpChange: Int, showLabel: Boolean): Stack {
        val hpColor: Color = Utils.getHpColor(character.currentHp, character.maximumHp)
        val changeColor: Color = if (expectedHpChange < 0) HP_LOSS_COLOR else HP_GAIN_COLOR
        val expectedHp: Int = (character.currentHp + expectedHpChange).coerceIn(0, character.maximumHp)
        return Stack().apply {
            add(createBarFill(changeColor, maxOf(character.currentHp, expectedHp), character.maximumHp))
            add(createBarFill(hpColor, minOf(character.currentHp, expectedHp), character.maximumHp))
            if (showLabel) {
                add(createStoneskinLabel(character))
                add(createHpLabel(character))
            }
            add(Image(Utils.createFullBorderWhite()))
        }
    }

    private fun createStoneskinLabel(character: Character): Label {
        val stoneskinHits: Int = character.bonus.stoneskinHits
        val stoneskinText: String = if (stoneskinHits > 0) " Stone x$stoneskinHits" else ""
        return Label(stoneskinText, smallFontStyle).apply { setAlignment(Align.left) }
    }

    private fun createHpLabel(character: Character): Label {
        val magicShieldHp: Int = character.bonus.magicShieldHp
        val shieldText: String = if (magicShieldHp > 0) "+$magicShieldHp " else ""
        return Label("${character.currentHp} $shieldText", smallFontStyle).apply { setAlignment(Align.right) }
    }

    private fun createSpBar(hero: HeroItem, spCost: Int, expectedSpGain: Int): Stack {
        val expectedSp: Int = (hero.currentSp + expectedSpGain).coerceAtMost(hero.maximumSp)
        return Stack().apply {
            add(createBarFill(SP_GAIN_COLOR, expectedSp, hero.maximumSp))
            if (spCost > hero.currentSp) {
                add(createBarFill(UNAFFORDABLE_COST_COLOR, spCost.coerceAtMost(hero.maximumSp), hero.maximumSp))
            } else {
                add(createBarFill(COST_COLOR, hero.currentSp, hero.maximumSp))
                add(createBarFill(Constant.SP_BLUE, hero.currentSp - spCost, hero.maximumSp))
            }
            add(createSpLabel(hero))
            add(Image(Utils.createFullBorderWhite()))
        }
    }

    private fun createBarFill(color: Color, value: Int, maximum: Int): Image {
        return color.toImage().apply {
            setScaling(Scaling.stretchY)
            align = Align.left
            drawable.minWidth = (BAR_WIDTH / maximum) * value
        }
    }

    private fun createSpLabel(hero: HeroItem): Label {
        return Label("${hero.currentSp} ", smallFontStyle).apply { setAlignment(Align.right) }
    }

    private fun createApDots(displayedAp: Int, maximumAP: Int, apCost: Int, expectedApGain: Int): Table {
        return Table().apply {
            left()
            repeat(maxOf(displayedAp + expectedApGain, maximumAP, apCost)) { index ->
                val dotColor: Color = getApDotColor(index, displayedAp, maximumAP, apCost, expectedApGain)
                add(dotColor.toImage()).size(10f, 12f).padRight(5f)
            }
        }
    }

    private fun getApDotColor(index: Int, displayedAp: Int, maximumAP: Int, apCost: Int, expectedApGain: Int): Color {
        val isUnaffordable: Boolean = apCost > displayedAp && index < apCost
        val isEmpty: Boolean = index >= displayedAp + expectedApGain
        val isGain: Boolean = index >= displayedAp
        val isCost: Boolean = index >= displayedAp - apCost
        val isBonus: Boolean = index >= maximumAP
        return when {
            isUnaffordable -> UNAFFORDABLE_COST_COLOR
            isEmpty -> Color.GRAY
            isGain -> Constant.AP_GAIN_GREEN
            isCost -> COST_COLOR
            isBonus -> Color.CYAN
            else -> Color.LIME
        }
    }

    private fun Color.toImage(): Image {
        val texture = colorTextureCache.getOrPut(this) { this.toTexture() }
        return Image(texture)
    }

    private fun createSkin(): Skin {
        val style = LabelStyle(FontProvider.inconsolata24, Color.WHITE)
        return Skin().apply { add("default", style) }
    }

}
