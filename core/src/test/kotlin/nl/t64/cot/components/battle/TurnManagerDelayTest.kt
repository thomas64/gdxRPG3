package nl.t64.cot.components.battle

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.backends.headless.HeadlessFiles
import nl.t64.cot.components.party.HeroItem
import nl.t64.cot.components.party.stats.StatContainer
import nl.t64.cot.components.party.stats.StatItemId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test


internal class TurnManagerDelayTest {

    private fun stats(speed: Int): StatContainer {
        val ranks: Map<String, Int> = StatItemId.entries.associate { it.name to 10 } + (StatItemId.SPEED.name to speed)
        return StatContainer(ranks)
    }

    private fun createTurnManager(): TurnManager {
        Gdx.files = HeadlessFiles()
        val heroes = listOf(HeroItem(id = "a", name = "A", stats = stats(30)),
                            HeroItem(id = "b", name = "B", stats = stats(12)))
        val enemies = listOf(EnemyItem(id = "x", name = "X", ap = 6, stats = stats(20)),
                             EnemyItem(id = "y", name = "Y", ap = 6, stats = stats(25)))
        return TurnManager(heroes, enemies).apply { startFirstTurn() }
    }

    private fun TurnManager.currentName(): String = currentParticipant.character.name

    @Test
    fun `when delaying, should resume right after the next one in line`() {
        val turnManager = createTurnManager()
        val delayer: String = turnManager.currentName()
        turnManager.delayTurn()
        val next: String = turnManager.currentName()
        assertThat(next).isNotEqualTo(delayer)

        turnManager.setNextTurn()
        assertThat(turnManager.currentName()).isEqualTo(delayer)
    }

    @Test
    fun `when delaying, forecast should match the real order`() {
        val turnManager = createTurnManager()
        turnManager.delayTurn()
        val forecast: List<String> = turnManager.simulateForecast(8).map { it.character.name }

        val real: MutableList<String> = mutableListOf(turnManager.currentName())
        repeat(7) {
            turnManager.setNextTurn()
            real.add(turnManager.currentName())
        }
        assertThat(real).isEqualTo(forecast)
    }

    @Test
    fun `when delaying, should only lose the tick cost and never gain tempo`() {
        val withDelay = createTurnManager()
        val without = createTurnManager()
        val delayer: Participant = withDelay.currentParticipant
        val same: Participant = without.currentParticipant

        withDelay.delayTurn()
        withDelay.setNextTurn()     // the next one in line acts
        withDelay.setNextTurn()     // the delayer resumes and ends its turn
        without.setNextTurn()       // ends its turn right away
        without.setNextTurn()       // the next one in line acts

        val counterDifference: Int = without.turnCounterOf(same) - withDelay.turnCounterOf(delayer)
        val ticksLost: Int = counterDifference / delayer.turnCounterGain
        assertThat(ticksLost).isEqualTo(DELAY_TICK_COST)
    }

    @Test
    fun `when two heroes delay back and forth, should never gain tempo`() {
        val turnManager = createTurnManager()
        val first: Participant = turnManager.currentParticipant
        val counterBefore: Int = turnManager.turnCounterOf(first)
        repeat(10) { turnManager.delayTurn() }

        assertThat(turnManager.participants.all { turnManager.turnCounterOf(it) <= counterBefore }).isTrue()
    }

}
