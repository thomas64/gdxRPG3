package nl.t64.cot.components.battle

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.backends.headless.HeadlessFiles
import nl.t64.cot.components.party.HeroItem
import nl.t64.cot.components.party.stats.StatContainer
import nl.t64.cot.components.party.stats.StatItemId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test


private const val VISIBLE_TURNS: Int = 8

internal class TurnManagerDelayTest {

    @Test
    fun `when delaying after the first in line, should resume right after it`() {
        val turnManager: TurnManager = createTurnManager()
        val delayer: String = turnManager.currentName()
        val first: String = turnManager.namesToWaitFor()[0]
        turnManager.delayTurn(1)

        assertThat(turnManager.realOrder(2)).containsExactly(first, delayer)
    }

    @Test
    fun `when delaying after the second in line, should resume right after it`() {
        val turnManager: TurnManager = createTurnManager()
        val delayer: String = turnManager.currentName()
        val (first: String, second: String) = turnManager.namesToWaitFor()
        turnManager.delayTurn(2)

        assertThat(turnManager.realOrder(3)).containsExactly(first, second, delayer)
    }

    @Test
    fun `when delaying, forecast should match the real order`() {
        val turnManager: TurnManager = createTurnManager()
        turnManager.delayTurn(2)
        val forecast: List<String> = turnManager.simulateForecast(VISIBLE_TURNS).map { it.character.name }

        assertThat(turnManager.realOrder(VISIBLE_TURNS)).isEqualTo(forecast)
    }

    @Test
    fun `when delaying, should stand still while waiting and pay the tick cost on top`() {
        val turnManager: TurnManager = createTurnManager()
        val delayer: Participant = turnManager.currentParticipant
        val firstInLine: Participant = turnManager.getParticipantsToWaitFor(VISIBLE_TURNS)[0]
        val bystander: Participant = turnManager.participants.first { it != delayer && it != firstInLine }
        val delayerCounterBefore: Int = turnManager.turnCounterOf(delayer)
        val bystanderCounterBefore: Int = turnManager.turnCounterOf(bystander)

        turnManager.delayTurn(1)
        turnManager.setNextTurn()

        assertThat(turnManager.turnCounterOf(bystander)).isGreaterThan(bystanderCounterBefore)
        val ticksLost: Int = (delayerCounterBefore - turnManager.turnCounterOf(delayer)) / delayer.turnCounterGain
        assertThat(ticksLost).isEqualTo(DELAY_TICKS_PER_TURN)
    }

    @Test
    fun `when the turn right before a waiting participant is delayed, should let the waiting one move up`() {
        val turnManager: TurnManager = createTurnManager()
        val firstDelayer: String = turnManager.currentName()
        turnManager.delayTurn(1)
        val secondDelayer: String = turnManager.currentName()
        val (first: String, second: String) = turnManager.namesToWaitFor()
        assertThat(first).isEqualTo(firstDelayer)
        turnManager.delayTurn(2)

        assertThat(turnManager.realOrder(3)).containsExactly(firstDelayer, second, secondDelayer)
    }

    @Test
    fun `when delaying to a place before a waiting participant, should let the waiting one stay behind the same turn`() {
        val turnManager: TurnManager = createTurnManager()
        val firstDelayer: String = turnManager.currentName()
        turnManager.delayTurn(3)
        val secondDelayer: String = turnManager.currentName()
        val (first: String, second: String, third: String) = turnManager.namesToWaitFor()
        assertThat(third).isEqualTo(firstDelayer)
        turnManager.delayTurn(1)

        assertThat(turnManager.realOrder(4)).containsExactly(first, secondDelayer, second, firstDelayer)
    }

    @Test
    fun `when delaying to the same place as a waiting participant, should go directly after the chosen turn`() {
        val turnManager: TurnManager = createTurnManager()
        val firstDelayer: String = turnManager.currentName()
        turnManager.delayTurn(2)
        val secondDelayer: String = turnManager.currentName()
        val (first: String, second: String) = turnManager.namesToWaitFor()
        assertThat(second).isEqualTo(firstDelayer)
        turnManager.delayTurn(1)

        assertThat(turnManager.realOrder(3)).containsExactly(first, secondDelayer, firstDelayer)
    }

    @Test
    fun `when two delay, forecast should match the real order`() {
        val turnManager: TurnManager = createTurnManager()
        turnManager.delayTurn(2)
        turnManager.delayTurn(1)
        val forecast: List<String> = turnManager.simulateForecast(VISIBLE_TURNS).map { it.character.name }

        assertThat(turnManager.realOrder(VISIBLE_TURNS)).isEqualTo(forecast)
    }

    @Test
    fun `when delaying, should follow the order that was forecasted before the delay`() {
        for (turnsToWait: Int in 1..createTurnManager().namesToWaitFor().size) {
            val turnManager: TurnManager = createTurnManager()
            val delayer: String = turnManager.currentName()
            val forecast: List<String> = turnManager.simulateForecast(VISIBLE_TURNS, turnsToWait).map { it.character.name }
            turnManager.delayTurn(turnsToWait)

            assertThat(forecast[turnsToWait]).isEqualTo(delayer)
            assertThat(turnManager.realOrder(VISIBLE_TURNS)).isEqualTo(forecast)
        }
    }

    private fun createTurnManager(): TurnManager {
        Gdx.files = HeadlessFiles()
        val heroes = listOf(HeroItem(id = "a", name = "A", stats = stats(30)),
                            HeroItem(id = "b", name = "B", stats = stats(12)))
        val enemies = listOf(EnemyItem(id = "x", name = "X", ap = 6, stats = stats(20)),
                             EnemyItem(id = "y", name = "Y", ap = 6, stats = stats(25)))
        return TurnManager(heroes, enemies).apply { startFirstTurn() }
    }

    private fun stats(speed: Int): StatContainer {
        val ranks: Map<String, Int> = StatItemId.entries.associate { it.name to 10 } + (StatItemId.SPEED.name to speed)
        return StatContainer(ranks)
    }

    private fun TurnManager.namesToWaitFor(): List<String> {
        return getParticipantsToWaitFor(VISIBLE_TURNS).map { it.character.name }
    }

    private fun TurnManager.realOrder(count: Int): List<String> {
        val real: MutableList<String> = mutableListOf(currentName())
        repeat(count - 1) {
            setNextTurn()
            real.add(currentName())
        }
        return real
    }

    private fun TurnManager.currentName(): String = currentParticipant.character.name

}
