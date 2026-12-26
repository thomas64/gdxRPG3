package nl.t64.cot.components.battle

import com.badlogic.gdx.Application
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.backends.headless.HeadlessFiles
import nl.t64.cot.CrystalOfTime
import nl.t64.cot.audio.AudioManager
import nl.t64.cot.components.party.HeroItem
import nl.t64.cot.components.party.stats.StatContainer
import nl.t64.cot.components.party.stats.StatItemId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock


private const val HERO_AP: Int = 4
private const val STARTING_SPACE: Int = 5
private const val FAR_AWAY: Int = 19

internal class BattleFieldSwapTest {

    private lateinit var mover: Participant
    private lateinit var firstAlly: Participant
    private lateinit var secondAlly: Participant
    private lateinit var enemy: Participant

    @BeforeEach
    fun setup() {
        Gdx.files = HeadlessFiles()
        muteSound()
        mover = createHero("mover")
        firstAlly = createHero("firstAlly")
        secondAlly = createHero("secondAlly")
        enemy = Participant(EnemyItem(id = "enemy", name = "enemy", ap = 6, stats = createStats()))
    }

    @Test
    fun `when moving to the space of an ally, should shift all allies on the way one space towards the start`() {
        val battleField: BattleField = createBattleField(mapOf(7 to firstAlly, 8 to secondAlly))
        repeat(3) { battleField.moveHeroRight() }

        assertThat(battleField.heroSpaces.subList(5, 10)).containsExactly(null, firstAlly, secondAlly, mover, null)
    }

    @Test
    fun `when moving left to the space of an ally, should shift the ally to the right`() {
        val battleField: BattleField = createBattleField(mapOf(3 to firstAlly))
        repeat(2) { battleField.moveHeroLeft() }

        assertThat(battleField.heroSpaces.subList(3, 6)).containsExactly(mover, firstAlly, null)
    }

    @Test
    fun `when confirming a swap, should let every shifted ally pay`() {
        val battleField: BattleField = createBattleField(mapOf(7 to firstAlly, 8 to secondAlly))
        repeat(3) { battleField.moveHeroRight() }
        MoveAction(battleField, mover).handle()

        assertThat(mover.currentAP).isEqualTo(HERO_AP - 3)
        assertThat(firstAlly.projectedAP).isEqualTo(HERO_AP - SWAP_AP)
        assertThat(secondAlly.projectedAP).isEqualTo(HERO_AP - SWAP_AP)
    }

    @Test
    fun `when moving past allies, should leave them in place and let them pay nothing`() {
        val battleField: BattleField = createBattleField(mapOf(7 to firstAlly, 8 to secondAlly))
        repeat(4) { battleField.moveHeroRight() }
        MoveAction(battleField, mover).handle()

        assertThat(battleField.heroSpaces.subList(5, 10)).containsExactly(null, null, firstAlly, secondAlly, mover)
        assertThat(firstAlly.projectedAP).isEqualTo(HERO_AP)
        assertThat(secondAlly.projectedAP).isEqualTo(HERO_AP)
    }

    @Test
    fun `when cancelling a swap, should put everyone back`() {
        val battleField: BattleField = createBattleField(mapOf(7 to firstAlly, 8 to secondAlly))
        repeat(3) { battleField.moveHeroRight() }
        battleField.cancelMovement()

        assertThat(battleField.heroSpaces.subList(5, 10)).containsExactly(mover, null, firstAlly, secondAlly, null)
        assertThat(battleField.getShiftedAllies()).isEmpty()
    }

    @Test
    fun `when ally is locked in battle, should skip the space of that ally`() {
        val battleField: BattleField = createBattleField(mapOf(7 to firstAlly), enemySpace = 7)
        repeat(2) { battleField.moveHeroRight() }

        assertThat(battleField.heroSpaces.subList(5, 9)).containsExactly(null, null, firstAlly, mover)
    }

    @Test
    fun `when hero is locked in battle, should skip the space of the ally next to it`() {
        mover.currentAP = AP_CAP
        val battleField: BattleField = createBattleField(mapOf(6 to firstAlly), enemySpace = 4)
        battleField.moveHeroRight()

        assertThat(battleField.heroSpaces.subList(5, 8)).containsExactly(null, firstAlly, mover)
    }

    @Test
    fun `when ally has no ap left to pay with, should skip the space of that ally`() {
        firstAlly.payApLater(HERO_AP)
        val battleField: BattleField = createBattleField(mapOf(7 to firstAlly))
        repeat(2) { battleField.moveHeroRight() }

        assertThat(battleField.heroSpaces.subList(5, 9)).containsExactly(null, null, firstAlly, mover)
    }

    private fun muteSound() {
        val silentAudioManager: AudioManager = mock()
        val game: CrystalOfTime = mock { on { audioManager } doReturn silentAudioManager }
        Gdx.app = mock<Application> { on { applicationListener } doReturn game }
    }

    private fun createBattleField(allies: Map<Int, Participant>, enemySpace: Int = FAR_AWAY): BattleField {
        val participants: List<Participant> = allies.values + mover + enemy
        return BattleField(participants) { mover }.apply {
            heroSpaces.fill(null)
            enemySpaces.fill(null)
            heroSpaces[STARTING_SPACE] = mover
            allies.forEach { (space, ally) -> heroSpaces[space] = ally }
            enemySpaces[enemySpace] = enemy
            setStartingSpace()
        }
    }

    private fun createHero(name: String): Participant {
        return Participant(HeroItem(id = name, name = name, stats = createStats()))
    }

    private fun createStats(): StatContainer {
        return StatContainer(StatItemId.entries.associate { it.name to 10 })
    }

}
