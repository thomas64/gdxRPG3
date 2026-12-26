package nl.t64.cot.components.battle

import com.badlogic.gdx.Application
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.backends.headless.HeadlessFiles
import nl.t64.cot.CrystalOfTime
import nl.t64.cot.components.party.inventory.BattlePotionItem
import nl.t64.cot.components.party.inventory.InventoryGroup
import nl.t64.cot.components.party.inventory.InventoryItem
import nl.t64.cot.components.party.inventory.PartyInventoryContainer
import nl.t64.cot.gamestate.GameData
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock


private const val HERO_AP: Int = 4
private const val ADRENALINE_AP: Int = 6
private const val ADRENALINE_DEBT: Int = 3

internal class AdrenalineTest {

    private lateinit var hero: Participant

    @BeforeEach
    fun setup() {
        Gdx.files = HeadlessFiles()
        mockInventory()
        hero = createTargetHero()
    }

    @Test
    fun `when drinking, should gain ap and show what is left after the cost of drinking`() {
        val statChanges: List<StatChange> = createAdrenalineAction().handle()

        assertThat(hero.currentAP).isEqualTo(HERO_AP - POTION_AP + ADRENALINE_AP)
        assertThat(statChanges.single().amount).isEqualTo("+3")
    }

    @Test
    fun `when starting the next turn, should pay the ap back only once`() {
        createAdrenalineAction().handle()

        finishAndStartTurn()
        assertThat(hero.currentAP).isEqualTo(HERO_AP - ADRENALINE_DEBT)

        finishAndStartTurn()
        assertThat(hero.currentAP).isEqualTo(HERO_AP)
    }

    @Test
    fun `when delaying the turn after drinking, should still pay back in the turn after that`() {
        createAdrenalineAction().handle()

        hero.markAsDelaying()
        hero.startTurn()
        assertThat(hero.currentAP).isEqualTo(HERO_AP - POTION_AP + ADRENALINE_AP)

        finishAndStartTurn()
        assertThat(hero.currentAP).isEqualTo(HERO_AP - ADRENALINE_DEBT)
    }

    @Test
    fun `when reaching the maximum ap, should show only the ap that is really gained`() {
        hero.currentAP = AP_CAP - 1

        val statChanges: List<StatChange> = createAdrenalineAction().handle()

        assertThat(hero.currentAP).isEqualTo(AP_CAP)
        assertThat(statChanges.single().amount).isEqualTo("+1")
    }

    @Test
    fun `when already drunk this turn, should not be able to drink again until it is paid back`() {
        createAdrenalineAction().handle()
        assertThat(createAdrenalineAction().isAble().first).isFalse()

        finishAndStartTurn()
        hero.currentAP = POTION_AP
        assertThat(createAdrenalineAction().isAble().first).isTrue()
    }

    @Test
    fun `when already at maximum ap, should not be able to drink`() {
        hero.currentAP = AP_CAP

        assertThat(createAdrenalineAction().isAble().first).isFalse()
    }

    @Test
    fun `when battle is not started yet, should not be able to drink`() {
        assertThat(createAdrenalineAction(potionAp = 0).isAble().first).isFalse()
        assertThat(hero.character.canUsePotion(createAdrenalinePotion())).isFalse()
    }

    private fun finishAndStartTurn() {
        hero.currentAP = 0
        hero.finishTurn()
        hero.startTurn()
    }

    private fun createAdrenalineAction(potionAp: Int = POTION_AP): PotionAction {
        return PotionAction(hero, BattlePotionItem(createAdrenalinePotion()), potionAp)
    }

    private fun createAdrenalinePotion(): InventoryItem {
        return InventoryItem(group = InventoryGroup.POTION, actionPoints = ADRENALINE_AP, apDebt = ADRENALINE_DEBT)
    }

    private fun mockInventory() {
        val partyInventory: PartyInventoryContainer = mock()
        val mockedGameData: GameData = mock { on { inventory } doReturn partyInventory }
        val game: CrystalOfTime = mock { on { gameData } doReturn mockedGameData }
        Gdx.app = mock<Application> { on { applicationListener } doReturn game }
    }

}
