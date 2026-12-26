package nl.t64.cot.components.battle


private const val TURN_THRESHOLD: Int = 200
internal const val DELAY_TICKS_PER_TURN: Int = 2

/**
 * The rules of who acts when: every participant's turn counter, the order of the participants and the ones that wait
 * to resume after a delay. Nothing else (AP, effects) lives here, so the forecast can play the very same rules out
 * on a copy without touching the real battle.
 */
internal class TurnOrder(participants: List<Participant>) {

    private val order: MutableList<Participant> = participants.toMutableList()
    private val counters: MutableMap<Participant, Int> = mutableMapOf()
    private val waitingParticipants: MutableList<WaitingParticipant> = mutableListOf()
    private var hasCurrentFinishedTurn: Boolean = false

    val participants: List<Participant> = order
    val current: Participant get() = order.first()

    fun counterOf(participant: Participant): Int {
        return counters.getValue(participant)
    }

    fun determineStartingOrder() {
        order.forEach { counters[it] = 0 }
        tickUntilOneIsReady(order)
        sortByTurnOrder()
    }

    fun letCurrentWaitFor(turnsToWait: Int) {
        val delayingParticipant: Participant = current
        val delayTicks: Int = DELAY_TICKS_PER_TURN * turnsToWait
        lowerCounterOf(delayingParticipant, delayingParticipant.turnCounterGain * delayTicks)
        moveUpWaitingParticipantsWithin(turnsToWait)
        waitingParticipants.add(WaitingParticipant(delayingParticipant, turnsToWait))
        startNextTurn()
    }

    fun forecastParticipantsToWaitFor(count: Int): List<Participant> {
        val simulation: TurnOrder = copy()
        simulation.passTurnOfCurrent()
        simulation.letWaitForever(current)

        val participantsToWaitFor: MutableList<Participant> = mutableListOf()
        repeat(count) {
            simulation.startNextTurn()
            participantsToWaitFor.add(simulation.current)
            simulation.finishTurnOfCurrent()
        }
        return participantsToWaitFor
    }

    fun copy(): TurnOrder {
        return TurnOrder(order).also {
            it.counters.putAll(counters)
            it.waitingParticipants.addAll(waitingParticipants.map { waitingParticipant -> waitingParticipant.copy() })
            it.hasCurrentFinishedTurn = hasCurrentFinishedTurn
        }
    }

    fun finishTurnOfCurrent() {
        lowerCounterOf(current, TURN_THRESHOLD)
        passTurnOfCurrent()
        hasCurrentFinishedTurn = true
    }

    fun startNextTurn() {
        hasCurrentFinishedTurn = false
        val resumingParticipant: WaitingParticipant? = waitingParticipants.lastOrNull { it.isReady }
        if (resumingParticipant != null) {
            waitingParticipants.remove(resumingParticipant)
            moveToFront(resumingParticipant.participant)
        } else {
            moveToFront(findNextInLineThatIsNotWaiting())
        }
    }

    fun pushBack(participant: Participant) {
        lowerCounterOf(participant, TURN_THRESHOLD)
    }

    fun remove(participant: Participant) {
        moveUpWaitingParticipantsPastTurnsOf(participant)
        order.remove(participant)
        counters.remove(participant)
        waitingParticipants.removeAll { it.participant == participant }
    }

    private fun passTurnOfCurrent() {
        waitingParticipants
            .filterNot { it.isReady }
            .forEach { it.turnsLeftToWait-- }
    }

    private fun moveUpWaitingParticipantsWithin(turnsToWait: Int) {
        waitingParticipants
            .filterNot { it.isReady }
            .filter { it.turnsLeftToWait <= turnsToWait }
            .forEach { it.turnsLeftToWait-- }
    }

    private fun moveUpWaitingParticipantsPastTurnsOf(removed: Participant) {
        val longestWait: Int = waitingParticipants.maxOfOrNull { it.turnsLeftToWait } ?: return
        val turnsBeforeLongestWait: List<Participant> = forecastTurnsToFinish(longestWait)
        waitingParticipants.forEach { waitingParticipant ->
            val turnsOfRemovedBeforeWaiting: Int =
                turnsBeforeLongestWait.take(waitingParticipant.turnsLeftToWait).count { it == removed }
            waitingParticipant.turnsLeftToWait -= turnsOfRemovedBeforeWaiting
        }
    }

    private fun forecastTurnsToFinish(count: Int): List<Participant> {
        val simulation: TurnOrder = copy()
        val turnsToFinish: MutableList<Participant> = mutableListOf()
        if (!simulation.hasCurrentFinishedTurn) {
            turnsToFinish.add(simulation.current)
            simulation.finishTurnOfCurrent()
        }
        while (turnsToFinish.size < count) {
            simulation.startNextTurn()
            turnsToFinish.add(simulation.current)
            simulation.finishTurnOfCurrent()
        }
        return turnsToFinish
    }

    // A wait that never ends, so it never resumes. Only meant for a simulation.
    private fun letWaitForever(participant: Participant) {
        waitingParticipants.add(WaitingParticipant(participant, Int.MAX_VALUE))
    }

    private fun findNextInLineThatIsNotWaiting(): Participant {
        val notWaiting: List<Participant> = order.filterNot { it.isWaiting() }
        tickUntilOneIsReady(notWaiting)
        sortByTurnOrder()
        return order.first { !it.isWaiting() }
    }

    private fun Participant.isWaiting(): Boolean {
        return waitingParticipants.any { it.participant == this }
    }

    // The waiting ones do not tick: the time they wait is lost.
    private fun tickUntilOneIsReady(candidates: List<Participant>) {
        while (candidates.none { counterOf(it) >= TURN_THRESHOLD }) {
            order.filterNot { it.isWaiting() }
                .forEach { counters[it] = counterOf(it) + it.turnCounterGain }
        }
    }

    private fun sortByTurnOrder() {
        order.sortWith(compareByDescending<Participant> { counterOf(it) }
                           .thenByDescending { it.isHero }
                           .thenBy { it.character.name })
    }

    private fun lowerCounterOf(participant: Participant, amount: Int) {
        counters[participant] = counterOf(participant) - amount
    }

    private fun moveToFront(participant: Participant) {
        order.remove(participant)
        order.add(0, participant)
    }

    private data class WaitingParticipant(
        val participant: Participant,
        var turnsLeftToWait: Int
    ) {
        val isReady: Boolean get() = turnsLeftToWait == 0
    }

}
