package nl.t64.cot.components.battle

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.backends.headless.HeadlessFiles
import nl.t64.cot.components.party.HeroItem
import nl.t64.cot.components.party.stats.StatContainer
import nl.t64.cot.components.party.stats.StatItemId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import kotlin.random.Random


private const val BATTLES: Int = 300
private const val ACTIONS_PER_BATTLE: Int = 150
private const val TURNS_PER_PARTICIPANT_TO_PROVE_NOBODY_WAITS_FOREVER: Int = 20
private const val MAX_SPEED_BONUS: Int = 20
private const val TURNS_TO_FIND_PLACES: Int = 30

/**
 * Plays many random battles with random delays, turns, kills, staggers, flees and speed changes, and checks after
 * every action that the delay rules hold. That way combinations nobody thought of are covered too. A failure names its
 * seed and step, so the very same battle can be replayed.
 */
internal class TurnManagerDelayRulesTest {

    @Test
    // A separate thread, because a participant that waits forever can loop endlessly and would never be interrupted.
    @Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    fun `when playing random battles, delay rules should always hold`() {
        repeat(BATTLES) { seed -> RandomBattle(seed).play() }
    }

    private class RandomBattle(private val seed: Int) {
        private val random = Random(seed)
        private val turnManager: TurnManager = createRandomTurnManager(random)
        private val visibleTurns: Int = turnManager.getOnlyHeroes().size + 2 + random.nextInt(3)
        private val waitingDelayers: MutableSet<Participant> = mutableSetOf()
        private var context: String = ""

        fun play() {
            repeat(ACTIONS_PER_BATTLE) { step ->
                if (isBattleOver()) return
                context = "seed $seed, step $step"
                assertListShowsVisibleTurnsBeforeOwnNextTurn()
                when (random.nextInt(11)) {
                    in 0..3 -> endTurn()
                    in 4..6 -> delayToRandomTurn()
                    7 -> killSomeoneElse()
                    8 -> staggerAnEnemy()
                    9 -> fleeWhenHero()
                    10 -> changeSpeedOfSomeone()
                }
                forgetOnesThatResumedOrAreGone()
            }
            if (!isBattleOver()) {
                assertNobodyWaitsForever()
            }
        }

        private fun assertListShowsVisibleTurnsBeforeOwnNextTurn() {
            val current: Participant = turnManager.currentParticipant
            val visibleBeforeOwnNextTurn: List<Participant> =
                turnManager.simulateForecast(visibleTurns).drop(1).takeWhile { it != current }

            assertThat(turnManager.getParticipantsToWaitFor(visibleTurns).names())
                .describedAs(context)
                .isEqualTo(visibleBeforeOwnNextTurn.names())
        }

        private fun endTurn() {
            val forecastedNext: Participant = turnManager.simulateForecast(2)[1]
            turnManager.setNextTurn()

            assertThat(turnManager.currentParticipant.character.name)
                .describedAs(context)
                .isEqualTo(forecastedNext.character.name)
        }

        private fun delayToRandomTurn() {
            val participantsToWaitFor: List<Participant> = turnManager.getParticipantsToWaitFor(visibleTurns)
            if (participantsToWaitFor.isEmpty()) return
            val turnsToWait: Int = random.nextInt(participantsToWaitFor.size) + 1
            val delayer: Participant = turnManager.currentParticipant
            turnManager.delayTurn(turnsToWait)
            waitingDelayers.add(delayer)

            val expectedOrder: List<Participant> = participantsToWaitFor.take(turnsToWait) + delayer
            assertThat(turnManager.simulateForecast(turnsToWait + 1).names())
                .describedAs(context)
                .isEqualTo(expectedOrder.names())
        }

        private fun killSomeoneElse() {
            val victim: Participant = (turnManager.participants - turnManager.currentParticipant).random(random)
            assertWaitingMoveUpPastTurnsOf(victim) {
                victim.character.takeDamage(victim.character.maximumHp)
                turnManager.removeKilledParticipants()
            }
        }

        private fun staggerAnEnemy() {
            if (!turnManager.currentParticipant.isHero) return
            val enemy: Participant = turnManager.getOnlyEnemies().random(random)
            assertPlacesOfWaitingStayTheSame {
                turnManager.stagger(enemy)
            }
        }

        private fun fleeWhenHero() {
            val current: Participant = turnManager.currentParticipant
            if (!current.isHero) return
            assertWaitingMoveUpPastTurnsOf(current) {
                turnManager.fleeHero()
            }
        }

        private fun changeSpeedOfSomeone() {
            val participant: Participant = turnManager.participants.random(random)
            assertPlacesOfWaitingStayTheSame {
                participant.character.bonus.speedFromPotion = random.nextInt(0, MAX_SPEED_BONUS + 1)
            }
        }

        private fun forgetOnesThatResumedOrAreGone() {
            waitingDelayers.remove(turnManager.currentParticipant)
            waitingDelayers.retainAll(turnManager.participants.toSet())
        }

        private fun assertNobodyWaitsForever() {
            val notActedYet: MutableSet<Participant> = turnManager.participants.toMutableSet()
            repeat(turnManager.participants.size * TURNS_PER_PARTICIPANT_TO_PROVE_NOBODY_WAITS_FOREVER) {
                turnManager.setNextTurn()
                notActedYet.remove(turnManager.currentParticipant)
            }

            assertThat(notActedYet.toList().names()).describedAs("seed $seed").isEmpty()
        }

        private fun assertPlacesOfWaitingStayTheSame(change: () -> Unit) {
            val placesBefore: Map<String, Int> = placesOfWaiting()
            change.invoke()

            assertThat(placesOfWaiting()).describedAs(context).isEqualTo(placesBefore)
        }

        private fun assertWaitingMoveUpPastTurnsOf(leaving: Participant, leave: () -> Unit) {
            val turnsBefore: List<Participant> = turnManager.simulateForecast(TURNS_TO_FIND_PLACES)
            val expectedPlaces: Map<String, Int> = (waitingDelayers - leaving).associate { waitingOne ->
                val place: Int = turnsBefore.indexOf(waitingOne)
                val turnsOfLeavingBeforePlace: Int = turnsBefore.take(place).count { it == leaving }
                waitingOne.character.name to place - turnsOfLeavingBeforePlace
            }
            leave.invoke()
            waitingDelayers.remove(leaving)
            if (isBattleOver()) return

            assertThat(placesOfWaiting()).describedAs(context).isEqualTo(expectedPlaces)
        }

        private fun placesOfWaiting(): Map<String, Int> {
            val forecast: List<Participant> = turnManager.simulateForecast(TURNS_TO_FIND_PLACES)
            return waitingDelayers.associate { it.character.name to forecast.indexOf(it) }
        }

        private fun isBattleOver(): Boolean {
            return turnManager.getOnlyHeroes().isEmpty() || turnManager.getOnlyEnemies().isEmpty()
        }

        private fun List<Participant>.names(): List<String> = this.map { it.character.name }

        private fun createRandomTurnManager(random: Random): TurnManager {
            Gdx.files = HeadlessFiles()
            val heroes: List<HeroItem> = (1..random.nextInt(1, 5)).map {
                HeroItem(id = "h$it", name = "H$it", stats = stats(random.nextInt(1, 41)))
            }
            val enemies: List<EnemyItem> = (1..random.nextInt(1, 5)).map {
                EnemyItem(id = "e$it", name = "E$it", ap = 6, stats = stats(random.nextInt(1, 41)))
            }
            return TurnManager(heroes, enemies).apply { startFirstTurn() }
        }

        private fun stats(speed: Int): StatContainer {
            val ranks: Map<String, Int> = StatItemId.entries.associate { it.name to 10 } + (StatItemId.SPEED.name to speed)
            return StatContainer(ranks)
        }

    }

}
