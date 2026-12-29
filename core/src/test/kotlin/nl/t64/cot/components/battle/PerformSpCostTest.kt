package nl.t64.cot.components.battle

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.backends.headless.HeadlessFiles
import nl.t64.cot.components.party.HeroItem
import nl.t64.cot.components.party.abilities.AbilityContainer
import nl.t64.cot.components.party.abilities.AbilityItemId
import nl.t64.cot.components.party.abilities.calculatePerformSp
import nl.t64.cot.components.party.stats.StatContainer
import nl.t64.cot.components.party.stats.StatItemId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test


internal class PerformSpCostTest {

    @BeforeEach
    fun setup() {
        Gdx.files = HeadlessFiles()
    }

    @Test
    fun `when speed gets higher, should lower the sp cost per turn`() {
        assertThat(calculatePerformSp(5, speed = 5)).isEqualTo(8)
        assertThat(calculatePerformSp(5, speed = 10)).isEqualTo(6)
        assertThat(calculatePerformSp(5, speed = 15)).isEqualTo(5)
        assertThat(calculatePerformSp(5, speed = 30)).isEqualTo(3)
        assertThat(calculatePerformSp(8, speed = 30)).isEqualTo(5)
    }

    @Test
    fun `when hero is fast, should only make performances cheaper`() {
        val normalHero: HeroItem = createHero(speed = 15)
        val fastHero: HeroItem = createHero(speed = 30)

        assertThat(fastHero.getSpCostOf(AbilityItemId.LULLABY)).isLessThan(normalHero.getSpCostOf(AbilityItemId.LULLABY))
        assertThat(fastHero.getSpCostOf(AbilityItemId.STRIKE_4)).isEqualTo(normalHero.getSpCostOf(AbilityItemId.STRIKE_4))
    }

    private fun createHero(speed: Int): HeroItem {
        val stats = StatContainer(StatItemId.entries.associate { it.name to 10 } + (StatItemId.SPEED.name to speed))
        val abilities = AbilityContainer(listOf(AbilityItemId.STRIKE_4.name, AbilityItemId.LULLABY.name))
        return HeroItem(id = "a", name = "A", stats = stats, abilities = abilities)
    }

    private fun HeroItem.getSpCostOf(abilityItemId: AbilityItemId): Int {
        return getAllAbilities().first { it.id == abilityItemId }.sp
    }

}
