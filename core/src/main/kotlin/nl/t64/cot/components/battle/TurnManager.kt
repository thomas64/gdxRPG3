package nl.t64.cot.components.battle

import nl.t64.cot.components.party.HeroItem


class TurnManager(
    private val heroes: List<HeroItem>,
    private val enemies: List<EnemyItem>
) {
    val participants: MutableList<Participant> = createParticipants()
    val fledParticipants: MutableList<Participant> = mutableListOf()
    val currentParticipant: Participant get() = participants.first()
    val troubadourEffects = TroubadourEffectHandler(participants)
    var amountOfTurns: Int = 0; private set
    private var isBattleStarted: Boolean = false

    // A participant that delayed and resumes its turn right after the one that is acting now.
    private var waitingParticipant: Participant? = null

    init {
        determineTurnOrder()
    }

    private class Sim(
        val participant: Participant,
        var counter: Int,
        val gain: Int
    )

    fun getOnlyAllies(): List<Participant> {
        return getOnlyHeroes().filterNot { it == currentParticipant }
    }

    fun getOnlyHeroes(): List<Participant> {
        return participants.filter { it.isHero }
    }

    fun getOnlyEnemies(): List<Participant> {
        return participants.filterNot { it.isHero }
    }

    fun simulateForecast(count: Int): List<Participant> {
        val sim: MutableList<Sim> = participants
            .map { Sim(it, it.turnCounter, it.turnCounterGain) }
            .toMutableList()
        val forecast: MutableList<Participant> = mutableListOf()

        if (!isBattleStarted) {
            sim.determineSimOrder()
        }

        var waitingSim: Sim? = sim.firstOrNull { it.participant == waitingParticipant && it != sim.first() }
        forecast.add(sim.first().participant)
        repeat(count - 1) {
            val waiting: Sim? = waitingSim
            if (waiting != null && sim.size > 1) {
                sim[0].counter -= TURN_THRESHOLD
                sim.remove(waiting)
                sim.add(0, waiting)
                waitingSim = null
            } else {
                advanceSim(sim)
            }
            forecast.add(sim.first().participant)
        }
        return forecast
    }

    // Mirrors the turn-order logic of startTurnOfNextInLine (increase counters, sort) on throwaway copies.
    // Keep in sync with startTurnOfNextInLine, otherwise the forecast no longer matches the real order.
    private fun advanceSim(sim: MutableList<Sim>) {
        if (sim.size == 1) return

        sim[0].counter -= TURN_THRESHOLD
        sim.increaseCountersAndSort()
    }

    private fun MutableList<Sim>.determineSimOrder() {
        this.forEach { it.counter = 0 }
        this.increaseCountersAndSort()
    }

    private fun MutableList<Sim>.increaseCountersAndSort() {
        while (this.none { it.counter >= TURN_THRESHOLD }) {
            this.forEach { it.counter += it.gain }
        }
        this.sortWith(turnOrderComparator({ it.counter },
                                          { it.participant.isHero },
                                          { it.participant.character.name }))
    }

    fun startFirstTurn() {
        isBattleStarted = true
        currentParticipant.refreshActionPoints()
    }

    fun determineTurnOrder() {
        participants.forEach { it.turnCounter = 0 }
        participants.increaseTurnCounters()
        participants.sort()
    }

    fun setNextTurn() {
        val actedParticipant: Participant = currentParticipant
        removeKilledParticipants()
        if (participants.size == 1) return
        actedParticipant.resetTurnCounter()
        startTurnOfNextParticipant()
    }

    fun removeKilledParticipants() {
        val deadHeroes = getOnlyHeroes().filter { it.character.isDead }
        if (deadHeroes.any { it.isPerforming }) troubadourEffects.removeFromAllParticipants()
        deadHeroes.forEach { it.resetAllTemporaryBattleEffects() }
        participants.removeIf { it.character.isDead }
        if (waitingParticipant !in participants) waitingParticipant = null
    }

    fun fleeHero(): Participant {
        val heroToFlee: Participant = currentParticipant
        heroToFlee.remove()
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

    // The delaying participant lets the next one in line go first and resumes its turn right after it. The tick cost
    // (a few ticks off its turn counter) only pushes back its next real turn. Time passes for everyone alike (the
    // delayer keeps ticking too) and nobody's counter is raised artificially, so delaying never gains tempo.
    fun delayTurn() {
        val delayingParticipant: Participant = currentParticipant
        delayingParticipant.delayTurn()
        val nextParticipant: Participant = waitingParticipant ?: findNextInLineExcept(delayingParticipant)
        waitingParticipant = delayingParticipant
        participants.moveToFront(nextParticipant)
        beginTurnOfCurrent()
    }

    fun stagger(target: Participant) {
        target.staggerChance /= 2f
        target.stagger()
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
        val waiting: Participant? = waitingParticipant
        if (waiting != null) {
            resumeDelayedTurnOf(waiting)
        } else {
            startTurnOfNextInLine()
        }
    }

    private fun resumeDelayedTurnOf(waiting: Participant) {
        waitingParticipant = null
        participants.moveToFront(waiting)
        beginTurnOfCurrent()
    }

    // Increase-counters-and-sort logic is mirrored by advanceSim for the forecast. Keep both in sync.
    private fun startTurnOfNextInLine() {
        participants.increaseTurnCounters()
        participants.sort()
        beginTurnOfCurrent()
    }

    private fun findNextInLineExcept(delayingParticipant: Participant): Participant {
        val others: List<Participant> = participants.filterNot { it == delayingParticipant }
        while (others.none { it.isTurnCounterAtMax() }) {
            participants.forEach { it.updateTurnCounter() }
        }
        participants.sort()
        return participants.first { it != delayingParticipant }
    }

    // Recalculating the troubadour effects is a safety net: a hit value may have changed since the last turn.
    private fun beginTurnOfCurrent() {
        amountOfTurns++
        currentParticipant.refreshActionPoints()
        troubadourEffects.possibleApply()
    }

    private fun Participant.remove() {
        if (this.isPerforming) {
            troubadourEffects.removeFromAllParticipants()
        }
        this.resetAllTemporaryBattleEffects()
        participants.remove(this)
        fledParticipants.add(this)
    }

    private fun List<Participant>.increaseTurnCounters() {
        while (this.none { it.isTurnCounterAtMax() }) {
            this.forEach { it.updateTurnCounter() }
        }
    }

    private fun MutableList<Participant>.sort() {
        this.sortWith(turnOrderComparator({ it.turnCounter },
                                          { it.isHero },
                                          { it.character.name }))
    }

    // Single source of truth for the turn-order tie-break rule, shared by the engine sort and the forecast sort.
    private fun <T> turnOrderComparator(counterOf: (T) -> Int,
                                        isHeroOf: (T) -> Boolean,
                                        nameOf: (T) -> String
    ): Comparator<T> {
        return compareByDescending(counterOf)
            .thenByDescending(isHeroOf)
            .thenBy(nameOf)
    }

    private fun createParticipants(): MutableList<Participant> {
        val heroParticipants = heroes.map { Participant(it) }
        val enemyParticipants = enemies.map { Participant(it) }
        return (heroParticipants + enemyParticipants).toMutableList()
    }

    private fun MutableList<Participant>.moveToFront(participant: Participant) {
        this.remove(participant)
        this.add(0, participant)
    }

}
