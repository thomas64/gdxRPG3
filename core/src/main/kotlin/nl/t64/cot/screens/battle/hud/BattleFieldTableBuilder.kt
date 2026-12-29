package nl.t64.cot.screens.battle.hud

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.ui.*
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle
import com.badlogic.gdx.scenes.scene2d.utils.Drawable
import com.badlogic.gdx.utils.Scaling
import nl.t64.cot.Utils
import nl.t64.cot.components.battle.BattleField
import nl.t64.cot.components.battle.Participant
import nl.t64.cot.components.battle.SWAP_AP
import nl.t64.cot.components.party.abilities.AbilityItemId
import nl.t64.cot.constants.Constant
import nl.t64.cot.screens.FontProvider
import nl.t64.cot.screens.battle.BattlePhase
import nl.t64.cot.screens.battle.TargetSelection
import nl.t64.cot.toDrawable
import kotlin.math.abs


private const val ACTING_BACKGROUND_ALPHA: Float = 0.2f

class BattleFieldTableBuilder(
    private val targetSelection: TargetSelection
) {

    private val transparent: Drawable = Utils.createTransparency()
    private val border: Drawable = Utils.createFullBorderWhite()
    private val combined: Drawable = Utils.createCombinedDrawable(transparent, border)
    private val actingBackground: Drawable = Constant.GRAY.toDrawable()
    private val enemyTargetBackground: Drawable = Constant.TARGET_RED.toDrawable()
    private val heroTargetBackground: Drawable = Constant.TARGET_GREEN.toDrawable()
    private lateinit var battleField: BattleField

    fun createBattleFieldTable(battleField: BattleField, currentParticipant: Participant, phase: BattlePhase): Table {
        this.battleField = battleField

        val enemyTable: Table = if (currentParticipant.isHero) {
            createEnemyRowWithHeroRangeFields()
        } else {
            createEnemyRowWithActingEnemy(currentParticipant)
        }
        val heroTable: Table = if (currentParticipant.isHero) {
            createHeroRowWithWalkingFields(currentParticipant, phase)
        } else {
            createHeroRowWithEnemyRangeFields()
        }

        return Table().apply {
            setPosition(320f, 20f)
            add(enemyTable).padLeft(60f)
            row()
            add(heroTable).padTop(4f)
            padLeft(-5f)
            padRight(25f)
            padBottom(25f)
            padTop(25f)
            background = combined
            pack()
        }
    }

    private fun createEnemyRowWithActingEnemy(currentParticipant: Participant): Table {
        return Table().apply {
            defaults().width(60f).height(60f).center()
            battleField.enemySpaces.forEach {
                when (it) {
                    null -> addWhiteCell()
                    currentParticipant -> addGoldParticipantCell(it)
                    else -> addWhiteParticipantCell(it)
                }
            }
        }
    }

    private fun createEnemyRowWithHeroRangeFields(): Table {
        val ranges: List<Int> = targetSelection.enemySpacesInRange ?: battleField.getWeaponRangeOfActingHero()

        return Table().apply {
            defaults().width(60f).height(60f).center()
            battleField.enemySpaces.forEachIndexed { index, enemyAtSpace ->

                when {
                    enemyAtSpace == null && index in ranges -> addRedCell()
                    enemyAtSpace == null -> addWhiteCell()
                    index in ranges -> addRedParticipantCell(enemyAtSpace)
                    else -> addWhiteParticipantCell(enemyAtSpace)
                }
            }
        }
    }

    private fun createHeroRowWithEnemyRangeFields(): Table {
        val ranges: List<Int> = battleField.getWeaponRangeOfActingEnemy()

        return Table().apply {
            defaults().width(60f).height(60f).center()
            battleField.heroSpaces.forEachIndexed { index, heroAtSpace ->

                when {
                    heroAtSpace == null && index in ranges -> addRedCell()
                    heroAtSpace == null -> addWhiteCell()
                    index in ranges -> addRedParticipantCell(heroAtSpace)
                    else -> addWhiteParticipantCell(heroAtSpace)
                }
            }
        }
    }

    private fun createHeroRowWithWalkingFields(currentParticipant: Participant, phase: BattlePhase): Table {
        val walkingFields: WalkingFields = when (phase) {
            BattlePhase.STEALTH_MOVEMENT -> createStealthWalkingFields()
            else -> createBattleWalkingFields(currentParticipant)
        }

        return Table().apply {
            defaults().width(60f).height(60f).center()
            battleField.heroSpaces.forEachIndexed { index, heroAtSpace ->
                addHeroFieldCell(index, heroAtSpace, currentParticipant, walkingFields)
            }
        }
    }

    private fun createBattleWalkingFields(currentParticipant: Participant): WalkingFields {
        val penaltyAp: Int = battleField.getPenaltyApForHero()
        return WalkingFields(startingSpace = battleField.startingSpace,
                             currentSpace = battleField.getSpaceIndexOfCurrentParticipant(),
                             range = currentParticipant.currentAP - penaltyAp,
                             budget = currentParticipant.currentAP,
                             extraCost = penaltyAp,
                             swappableSpaces = battleField.swappableSpaces,
                             costSuffix = " AP",
                             cellColor = Color.CHARTREUSE)
    }

    private fun createStealthWalkingFields(): WalkingFields {
        val stealthSteps: Int = battleField.getFreeStealthStepsForHero()
        return WalkingFields(startingSpace = battleField.startingSpace,
                             currentSpace = battleField.getSpaceIndexOfCurrentParticipant(),
                             range = stealthSteps,
                             budget = stealthSteps,
                             extraCost = 0,
                             swappableSpaces = emptyList(),
                             costSuffix = "",
                             cellColor = Color.PURPLE)
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    private fun Table.addHeroFieldCell(
        index: Int,
        heroAtSpace: Participant?,
        currentParticipant: Participant,
        walkingFields: WalkingFields,
    ) {
        val startingSpace: Int = walkingFields.startingSpace
        val costLabel: String? = walkingFields.createCostLabelFor(index)

        val isInRange: Boolean = walkingFields.isInRange(index)
        val isStartingSpace: Boolean = index == startingSpace
        val isCurrentSpace: Boolean = index == walkingFields.currentSpace

        when {
            startingSpace == -1 && heroAtSpace == currentParticipant -> addGoldParticipantCell(heroAtSpace)
            startingSpace == -1 && index in targetSelection.heroSpacesInRange -> addGreenCell(heroAtSpace)
            startingSpace == -1 && heroAtSpace != null -> addWhiteParticipantCell(heroAtSpace)
            startingSpace == -1 && heroAtSpace == null -> addWhiteCell()

            heroAtSpace in battleField.getShiftedAllies() -> addShiftedAllyCell(heroAtSpace!!, isStartingSpace)
            isStartingSpace && !isCurrentSpace -> addGoldCell()
            isInRange && heroAtSpace == null -> addReachableCell(costLabel, walkingFields.cellColor)
            isStartingSpace && isCurrentSpace -> addGoldParticipantCell(heroAtSpace!!)
            !isStartingSpace && isCurrentSpace -> addReachableParticipantCell(heroAtSpace!!, costLabel, walkingFields.cellColor, isActing = true)
            isInRange && index in walkingFields.swappableSpaces -> addReachableParticipantCell(heroAtSpace!!, costLabel, walkingFields.cellColor)
            heroAtSpace != null -> addWhiteParticipantCell(heroAtSpace)
            else -> addWhiteCell()
        }
    }

    private fun Table.addGreenCell(ally: Participant?) {
        if (ally == null) {
            addReachableCell(costLabel = null, Color.CHARTREUSE)
        } else {
            addParticipantCell(ally, Color.CHARTREUSE)
        }
    }

    private fun Table.addWhiteParticipantCell(participant: Participant) {
        addParticipantCell(participant, Color.WHITE)
    }

    private fun Table.addRedParticipantCell(participant: Participant) {
        addParticipantCell(participant, Color.RED)
    }

    private fun Table.addGoldParticipantCell(participant: Participant) {
        addParticipantCell(participant, Color.ORANGE, isActing = true)
    }

    private fun Table.addParticipantCell(participant: Participant, borderColor: Color, isActing: Boolean = false) {
        add(Stack().apply {
            if (isActing) addActingBackground()
            addPossibleTargetBackground(participant)
            addBorder(borderColor)
            add(Container(createImageOf(participant)))
            addPossibleCount(participant)
            addPossibleBattleLock(participant)
            addPossiblePerformance(participant)
            addPossibleGuard(participant)
            addPossibleDrowsiness(participant)
        }).padRight(1f)
    }

    private fun Table.addShiftedAllyCell(ally: Participant, isStartingSpace: Boolean) {
        val borderColor: Color = if (isStartingSpace) Color.ORANGE else Color.WHITE
        addReachableParticipantCell(ally, "$SWAP_AP AP", borderColor, costColor = Color.ORANGE)
    }

    private fun Table.addReachableParticipantCell(
        participant: Participant,
        costLabel: String?,
        cellColor: Color,
        costColor: Color = Color.WHITE,
        isActing: Boolean = false
    ) {
        add(Stack().apply {
            if (isActing) addActingBackground()
            addBorder(cellColor)
            possibleAddCostLabel(costLabel, costColor)
            add(Container(createImageOf(participant)))
            addPossibleBattleLock(participant)
            addPossiblePerformance(participant)
            addPossibleGuard(participant)
        }).padRight(1f)
    }

    private fun Table.addWhiteCell() {
        add(Image(Utils.createFullBorderWhite())).padRight(1f)
    }

    private fun Table.addGoldCell() {
        add(Image(Utils.createFullBorderWhite()).apply { color = Color.ORANGE }).padRight(1f)
    }

    private fun Table.addReachableCell(costLabel: String?, cellColor: Color) {
        add(Stack().apply {
            addBorder(cellColor)
            possibleAddCostLabel(costLabel)
        }).padRight(1f)
    }

    private fun Table.addRedCell() {
        add(Image(Utils.createFullBorderWhite()).apply { color = Color.RED }).padRight(1f)
    }

    private fun createImageOf(participant: Participant): Image {
        return Image(Utils.getCharImage(participant.character.id)[0][1])
            .apply {
                setScaling(Scaling.none)
                name = participant.character.name
            }
    }

    private fun Stack.addActingBackground() {
        add(Image(actingBackground).apply { color.a = ACTING_BACKGROUND_ALPHA })
    }

    private fun Stack.addPossibleTargetBackground(participant: Participant) {
        if (targetSelection.isSelected(participant.character)) {
            val background: Drawable = if (participant.isHero) heroTargetBackground else enemyTargetBackground
            add(Image(background))
        }
    }

    private fun Stack.addBorder(borderColor: Color) {
        add(Image(Utils.createFullBorderWhite()).apply { color = borderColor })
    }

    private fun Stack.addPossibleCount(participant: Participant) {
        val enemyCountMap: Map<String, Int> = battleField.createEnemyCountMap()
        if ((enemyCountMap[participant.character.id] ?: 0) > 1) {
            val style = LabelStyle(FontProvider.default, Color.WHITE)
            add(Container(Label(participant.character.name.last().toString(), style)).top().right().padRight(2f))
        }
    }

    private fun Stack.addPossibleBattleLock(participant: Participant) {
        if (battleField.isParticipantNextToOpponent(participant)) {
            val style = LabelStyle(FontProvider.default, Color.YELLOW)
            add(Container(Label("!", style)).top().left().padLeft(4f))
        }
    }

    private fun Stack.addPossiblePerformance(participant: Participant) {
        if (participant.isPerforming) {
            val style = LabelStyle(FontProvider.default, Color.VIOLET)
            when (participant.performingType) {
                AbilityItemId.PERFORM_BEAUTY -> add(Container(Label("+++", style)).top().right().padRight(4f))
                AbilityItemId.PERFORM_CHAOS -> add(Container(Label("---", style)).top().right().padRight(4f))
                AbilityItemId.LULLABY -> add(Container(Label("~~~", style)).top().right().padRight(4f))
                else -> throw IllegalStateException("Unknown performing AbilityItemId: ${participant.performingType}")
            }
        }
    }

    private fun Stack.addPossibleGuard(participant: Participant) {
        if (participant.isGuarding) {
            val style = LabelStyle(FontProvider.default, Color.YELLOW)
            add(Container(Label("+", style)).top().right().padRight(4f))
        }
    }

    private fun Stack.addPossibleDrowsiness(participant: Participant) {
        if (participant.isDrowsy) {
            val style = LabelStyle(FontProvider.default, Color.VIOLET)
            add(Container(Label("Zzz", style)).bottom().right().padRight(4f))
        }
    }

    private fun Stack.possibleAddCostLabel(costLabel: String?, costColor: Color = Color.WHITE) {
        costLabel?.let {
            val style = LabelStyle(FontProvider.default, costColor)
            add(Container(Label(it, style)).bottom().padBottom(-20f))
        }
    }

    private class WalkingFields(
        val startingSpace: Int,
        val currentSpace: Int,
        private val range: Int,
        private val budget: Int,
        private val extraCost: Int,
        val swappableSpaces: List<Int>,
        private val costSuffix: String,
        val cellColor: Color
    ) {

        fun isInRange(index: Int): Boolean {
            return index in startingSpace - range..startingSpace + range
        }

        fun createCostLabelFor(index: Int): String? {
            val amountOfSteps: Int = abs(index - startingSpace)
            if (amountOfSteps == 0) return null
            val cost: Int = amountOfSteps + extraCost
            return if (cost <= budget) "$cost$costSuffix" else null
        }

    }

}
