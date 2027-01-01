package nl.t64.cot.screens.battle.hud

import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.ui.Image
import com.badlogic.gdx.scenes.scene2d.ui.Table
import nl.t64.cot.components.battle.*
import nl.t64.cot.components.party.HeroItem
import nl.t64.cot.screens.battle.*


class BattleHud(
    private val stage: Stage,
    private val hudBuilder: BattleHudBuilder,
    private val currentParticipant: () -> Participant,
    private val battleState: BattleState,
    private val targetSelection: TargetSelection,
    private val delaySelection: DelaySelection,
    private val highlightedCost: HighlightedCost,
    private val expectedRecovery: ExpectedRecovery
) {
    private val battleFieldBuilder = BattleFieldTableBuilder(targetSelection)

    var heroTable: Table = Table(); private set
    private var enemyTable: Table = Table()
    private var turnTable: Table = Table()
    private var turnOutOfSightImage: Image = Image()
    var battleFieldTable: Table = Table()


    fun updateHeroTable(
        heroes: List<HeroItem>,
        battleField: BattleField,
        getDisplayedAp: (Character) -> Int,
        hasFled: (Character) -> Boolean
    ) {
        heroTable.remove()
        heroTable = hudBuilder.createHeroTable(heroes,
                                               getDisplayedAp,
                                               ::getExpectedChangesOf,
                                               hasFled,
                                               targetSelection::isSelected,
                                               { battleField.isHeroInTargetRange(it) },
                                               currentParticipant.invoke().character.name)
        stage.addActor(heroTable)
    }

    fun updateEnemyTable(enemies: List<EnemyItem>, battleField: BattleField, getDisplayedAp: (Character) -> Int) {
        enemyTable.remove()
        enemyTable = hudBuilder.createEnemyTable(enemies,
                                                 getDisplayedAp,
                                                 targetSelection::getExpectedHpChangeOf,
                                                 targetSelection::isSelected,
                                                 { battleField.isEnemyInTargetRange(it) },
                                                 currentParticipant.invoke().character.name)
        stage.addActor(enemyTable)
    }

    fun updateTurnTable(turnManager: TurnManager, visionSlots: Int) {
        turnTable.remove()
        val forecastWithoutDelay: List<Participant> = turnManager.simulateForecast(visionSlots)
        val forecast: List<Participant> = turnManager.simulateForecast(visionSlots, delaySelection.turnsToWait)
        val enemyCountMap: Map<String, Int> = turnManager.getOnlyEnemies()
            .groupingBy { it.character.id }
            .eachCount()
        turnTable = hudBuilder.createTurnTable(forecast, delaySelection.turnsToWait, enemyCountMap)
        stage.addActor(turnTable)
        updateTurnOutOfSight(forecastWithoutDelay, forecast)
    }

    fun updateBattleField(battleField: BattleField) {
        battleFieldTable.remove()
        battleField.removeDeadParticipants()
        battleFieldTable = battleFieldBuilder.createBattleFieldTable(battleField, currentParticipant.invoke(), battleState.phase)
        stage.addActor(battleFieldTable)
    }

    private fun getExpectedChangesOf(hero: Character): ExpectedChanges {
        return ExpectedChanges(
            hpChange = targetSelection.getExpectedHpChangeOf(hero) + expectedRecovery.getHpOf(hero),
            spCost = if (hero.isActing()) highlightedCost.spCost else 0,
            spGain = expectedRecovery.getSpOf(hero),
            apCost = if (hero.isActing()) highlightedCost.apCost else highlightedCost.getSwapCostOf(hero),
            apGain = expectedRecovery.getApOf(hero)
        )
    }

    private fun Character.isActing(): Boolean {
        return this == currentParticipant.invoke().character
    }

    private fun updateTurnOutOfSight(forecastWithoutDelay: List<Participant>, forecast: List<Participant>) {
        turnOutOfSightImage.remove()
        if (forecastWithoutDelay.hasNextTurnOfCurrent() && !forecast.hasNextTurnOfCurrent()) {
            turnOutOfSightImage = hudBuilder.createTurnOutOfSightImage(currentParticipant.invoke(), delaySelection.turnsToWait, turnTable)
            stage.addActor(turnOutOfSightImage)
        }
    }

    private fun List<Participant>.hasNextTurnOfCurrent(): Boolean {
        return this.count { it == currentParticipant.invoke() } > 1
    }

    private fun BattleField.isHeroInTargetRange(hero: Character): Boolean {
        val heroSpace: Int = this.heroSpaces.indexOfFirst { it?.character == hero }
        return heroSpace in targetSelection.heroSpacesInRange
    }

    private fun BattleField.isEnemyInTargetRange(enemy: Character): Boolean {
        val enemySpace: Int = this.enemySpaces.indexOfFirst { it?.character == enemy }
        return enemySpace in targetSelection.enemySpacesInRange.orEmpty()
    }

}
