package nl.t64.cot.components.battle

import nl.t64.cot.components.party.HeroItem


class TurnManager(
    heroes: List<HeroItem>,
    enemies: List<EnemyItem>
) {
    private val turnOrder: TurnOrder = TurnOrder(createParticipants(heroes, enemies))
    val participants: List<Participant> = turnOrder.participants
    val fledParticipants: MutableList<Participant> = mutableListOf()
    val currentParticipant: Participant get() = turnOrder.current
    val troubadourEffects = TroubadourEffectHandler(participants)
    var amountOfTurns: Int = 0; private set
    private var isBattleStarted: Boolean = false

    init {
        determineTurnOrder()
    }

    fun getOnlyAllies(): List<Participant> {
        return getOnlyHeroes().filterNot { it == currentParticipant }
    }

    fun getOnlyHeroes(): List<Participant> {
        return participants.filter { it.isHero }
    }

    fun getOnlyEnemies(): List<Participant> {
        return participants.filterNot { it.isHero }
    }

    fun getParticipantsToWaitFor(visibleTurns: Int): List<Participant> {
        val turnsBeforeOwnNextTurn: Int = simulateForecast(visibleTurns).drop(1).takeWhile { it != currentParticipant }.size
        return turnOrder.forecastParticipantsToWaitFor(turnsBeforeOwnNextTurn)
    }

    // Plays the real turn order rules out on a copy, so the forecast always matches the real order.
    fun simulateForecast(count: Int): List<Participant> {
        val simulation: TurnOrder = turnOrder.copy()
        if (!isBattleStarted) {
            simulation.determineStartingOrder()
        }

        val forecast: MutableList<Participant> = mutableListOf(simulation.current)
        repeat(count - 1) {
            simulation.finishTurnOfCurrent()
            simulation.startNextTurn()
            forecast.add(simulation.current)
        }
        return forecast
    }

    internal fun turnCounterOf(participant: Participant): Int {
        return turnOrder.counterOf(participant)
    }

    fun startFirstTurn() {
        isBattleStarted = true
        currentParticipant.refreshActionPoints()
    }

    fun determineTurnOrder() {
        turnOrder.determineStartingOrder()
    }

    fun setNextTurn() {
        currentParticipant.finishTurn()
        turnOrder.finishTurnOfCurrent()
        removeKilledParticipants()
        if (participants.size == 1) return
        startTurnOfNextParticipant()
    }

    fun removeKilledParticipants() {
        val deadEnemies: List<Participant> = getOnlyEnemies().filter { it.character.isDead }
        val deadHeroes: List<Participant> = getOnlyHeroes().filter { it.character.isDead }
        deadEnemies.forEach { turnOrder.remove(it) }
        deadHeroes.forEach { it.removeFromBattle() }
    }

    fun fleeHero(): Participant {
        val heroToFlee: Participant = currentParticipant
        heroToFlee.fleeFromBattle()
        if (getOnlyHeroes().isNotEmpty()) {
            startTurnOfNextParticipant()
        }
        return heroToFlee
    }

    fun hasFled(character: Character): Boolean {
        return fledParticipants.any { it.character == character }
    }

    fun getHeroesStillFighting(): List<HeroItem> {
        return getOnlyHeroes().map { it.character as HeroItem }
    }

    fun delayTurn(turnsToWait: Int) {
        currentParticipant.markAsDelaying()
        turnOrder.letCurrentWaitFor(turnsToWait)
        beginTurnOfCurrent()
    }

    fun stagger(target: Participant) {
        target.staggerChance /= 2f
        target.loseCarryOverAp()
        turnOrder.pushBack(target)
    }

    fun getParticipant(name: String): Participant {
        return participants.first { it.character.name == name }
    }

    fun getDisplayedApOf(character: Character): Int {
        val participant: Participant = participants.firstOrNull { it.character == character } ?: return 0
        return if (isBattleStarted && participant == currentParticipant) participant.currentAP else participant.projectedAP
    }

    fun resetTemporaryBonusesAfterBattle() {
        getOnlyHeroes().forEach { it.resetAllTemporaryBattleEffects() }
    }

    private fun startTurnOfNextParticipant() {
        turnOrder.startNextTurn()
        beginTurnOfCurrent()
    }

    // Recalculating the troubadour effects is a safety net: a hit value may have changed since the last turn.
    private fun beginTurnOfCurrent() {
        amountOfTurns++
        currentParticipant.refreshActionPoints()
        troubadourEffects.possibleApply()
    }

    private fun Participant.fleeFromBattle() {
        this.removeFromBattle()
        fledParticipants.add(this)
    }

    private fun Participant.removeFromBattle() {
        turnOrder.remove(this)
        if (this.isPerforming) {
            troubadourEffects.removeFromAllParticipants()
        }
        this.resetAllTemporaryBattleEffects()
    }

    private fun createParticipants(heroes: List<HeroItem>, enemies: List<EnemyItem>): List<Participant> {
        val heroParticipants: List<Participant> = heroes.map { Participant(it) }
        val enemyParticipants: List<Participant> = enemies.map { Participant(it) }
        return heroParticipants + enemyParticipants
    }

}
