package nl.t64.cot.components.battle


private const val TURN_THRESHOLD: Int = 200
internal const val DELAY_TICK_COST: Int = 2

/**
 * The rules of who acts when: every participant's turn counter, the order of the participants and the one that
 * resumes after a delay. Nothing else (AP, effects) lives here, so the forecast can play the very same rules out
 * on a copy without touching the real battle.
 */
internal class TurnOrder private constructor(
    private val order: MutableList<Participant>,
    private val counters: MutableMap<Participant, Int>,
    // A participant that delayed and resumes its turn right after the one that is acting now.
    private var waitingParticipant: Participant?
) {
    constructor(participants: List<Participant>) : this(participants.toMutableList(), mutableMapOf(), null)

    val participants: List<Participant> = order
    val current: Participant get() = order.first()

    fun copy(): TurnOrder {
        return TurnOrder(order.toMutableList(), counters.toMutableMap(), waitingParticipant)
    }

    fun counterOf(participant: Participant): Int {
        return counters.getValue(participant)
    }

    fun determineStartingOrder() {
        order.forEach { counters[it] = 0 }
        tickUntilOneIsReady(order)
        sortByTurnOrder()
    }

    fun finishTurnOfCurrent() {
        lowerCounterOf(current, TURN_THRESHOLD)
    }

    fun startNextTurn() {
        val waiting: Participant? = waitingParticipant
        if (waiting != null) {
            waitingParticipant = null
            moveToFront(waiting)
        } else {
            tickUntilOneIsReady(order)
            sortByTurnOrder()
        }
    }

    // The delaying participant lets the next one in line go first and resumes its turn right after it. The tick cost
    // only pushes back its next real turn. Time passes for everyone alike (the delayer keeps ticking too) and nobody's
    // counter is raised artificially, so delaying never gains tempo.
    fun delayCurrent() {
        val delayingParticipant: Participant = current
        lowerCounterOf(delayingParticipant, delayingParticipant.turnCounterGain * DELAY_TICK_COST)
        val nextParticipant: Participant = waitingParticipant ?: findNextInLineExcept(delayingParticipant)
        waitingParticipant = delayingParticipant
        moveToFront(nextParticipant)
    }

    fun pushBack(participant: Participant) {
        lowerCounterOf(participant, TURN_THRESHOLD)
    }

    fun remove(participant: Participant) {
        order.remove(participant)
        counters.remove(participant)
        if (waitingParticipant == participant) waitingParticipant = null
    }

    private fun findNextInLineExcept(delayingParticipant: Participant): Participant {
        val others: List<Participant> = order.filterNot { it == delayingParticipant }
        tickUntilOneIsReady(others)
        sortByTurnOrder()
        return order.first { it != delayingParticipant }
    }

    // Everybody ticks, but only the given candidates count as the ones to wait for.
    private fun tickUntilOneIsReady(candidates: List<Participant>) {
        while (candidates.none { counterOf(it) >= TURN_THRESHOLD }) {
            order.forEach { counters[it] = counterOf(it) + it.turnCounterGain }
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

}
