package nl.t64.cot.components.battle

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.backends.headless.HeadlessFiles
import nl.t64.cot.components.party.HeroItem
import nl.t64.cot.components.party.abilities.AbilityItemId
import nl.t64.cot.components.party.abilities.calculateDrowsyChance
import nl.t64.cot.components.party.skills.SkillContainer
import nl.t64.cot.components.party.skills.SkillItemId
import nl.t64.cot.components.party.stats.StatContainer
import nl.t64.cot.components.party.stats.StatItemId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test


private const val ENEMY_AP: Int = 6
private const val LOWEST_AP: Int = 2
private const val RANK_WITH_CERTAIN_EFFECT: Int = 11

internal class LullabyTest {

    private lateinit var turnManager: TurnManager
    private lateinit var enemy: Participant

    @BeforeEach
    fun setup() {
        Gdx.files = HeadlessFiles()
        createBattle()
    }

    @Test
    fun `when rank gets higher, should raise the chance from 50 to 100 percent`() {
        assertThat(calculateDrowsyChance(1)).isEqualTo(50)
        assertThat(calculateDrowsyChance(4)).isEqualTo(65)
        assertThat(calculateDrowsyChance(10)).isEqualTo(95)
        assertThat(calculateDrowsyChance(11)).isEqualTo(100)
        assertThat(calculateDrowsyChance(16)).isEqualTo(100)
    }

    @Test
    fun `when lullaby starts, should already show the enemy as drowsy with 1 ap less before its turn`() {
        turnManager.startLullaby()

        assertThat(enemy.isDrowsy).isTrue()
        assertThat(turnManager.getDisplayedApOf(enemy.character)).isEqualTo(ENEMY_AP - 1)
    }

    @Test
    fun `when a drowsy enemy starts its turn, should have 1 ap less`() {
        turnManager.startLullaby()

        turnManager.setNextTurn()

        assertThat(turnManager.currentParticipant).isEqualTo(enemy)
        assertThat(enemy.currentAP).isEqualTo(ENEMY_AP - 1)
    }

    @Test
    fun `when an enemy has the lowest ap, should not become drowsy`() {
        createBattle(enemyAp = LOWEST_AP)
        turnManager.startLullaby()

        assertThat(enemy.isDrowsy).isFalse()
        assertThat(turnManager.getDisplayedApOf(enemy.character)).isEqualTo(LOWEST_AP)
    }

    @Test
    fun `when lullaby stops, should wake the enemy up with full ap`() {
        turnManager.startLullaby()
        turnManager.stopLullaby()

        assertThat(enemy.isDrowsy).isFalse()
        assertThat(turnManager.getDisplayedApOf(enemy.character)).isEqualTo(ENEMY_AP)
    }

    @Test
    fun `when lullaby is stopped and started again in the same turn, should not give a new chance`() {
        repeat(20) {
            createBattle(troubadourRank = 1)
            turnManager.startLullaby()
            val wasDrowsy: Boolean = enemy.isDrowsy

            turnManager.stopLullaby()
            turnManager.startLullaby()

            assertThat(enemy.isDrowsy).isEqualTo(wasDrowsy)
        }
    }

    private fun TurnManager.startLullaby() {
        this.currentParticipant.startPerforming(AbilityItemId.LULLABY)
        this.troubadourEffects.possibleApply()
    }

    private fun TurnManager.stopLullaby() {
        this.currentParticipant.stopPerforming()
        this.troubadourEffects.removeFromAllParticipants()
    }

    private fun createBattle(enemyAp: Int = ENEMY_AP, troubadourRank: Int = RANK_WITH_CERTAIN_EFFECT) {
        val skills = SkillContainer(mapOf(SkillItemId.TROUBADOUR.name to troubadourRank))
        val hero = HeroItem(id = "a", name = "A", stats = createStats(speed = 30), skills = skills)
        val enemyItem = EnemyItem(id = "x", name = "X", ap = enemyAp, stats = createStats(speed = 25))
        turnManager = TurnManager(listOf(hero), listOf(enemyItem)).apply { startFirstTurn() }
        enemy = turnManager.getOnlyEnemies().single()
    }

    private fun createStats(speed: Int): StatContainer {
        val ranks: Map<String, Int> = StatItemId.entries.associate { it.name to 10 } + (StatItemId.SPEED.name to speed)
        return StatContainer(ranks)
    }

}
