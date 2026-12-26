package nl.t64.cot.components.battle

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.backends.headless.HeadlessFiles
import nl.t64.cot.components.party.abilities.AbilityItem
import nl.t64.cot.components.party.abilities.ElementalAttack
import nl.t64.cot.components.party.abilities.ShieldBash
import nl.t64.cot.components.party.abilities.Strike
import nl.t64.cot.components.party.inventory.InventoryGroup
import nl.t64.cot.components.party.inventory.InventoryItem
import nl.t64.cot.components.party.skills.SkillItemId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test


internal class StoneskinTest {

    @BeforeEach
    fun setup() {
        Gdx.files = HeadlessFiles()
    }

    @Test
    fun `when having stoneskin, should halve the damage and use up one hit`() {
        val hero: Participant = createTargetHero(stoneskinHits = 3)

        val attackData: AttackData = createAttackingEnemy().attackWith(hero, ::ShieldBash)

        assertThat(attackData.isHalvedByStoneskin).isTrue()
        assertThat(attackData.damage).isEqualTo(5)
        assertThat(hero.character.bonus.stoneskinHits).isEqualTo(2)
        assertThat(hero.character.currentHp).isEqualTo(START_HP - 5)
    }

    @Test
    fun `when stoneskin is used up, should inflict full damage again`() {
        val hero: Participant = createTargetHero(stoneskinHits = 1)
        val enemy: Participant = createAttackingEnemy()

        enemy.attackWith(hero, ::ShieldBash)
        val secondAttackData: AttackData = enemy.attackWith(hero, ::ShieldBash)

        assertThat(secondAttackData.isHalvedByStoneskin).isFalse()
        assertThat(secondAttackData.damage).isEqualTo(BASH_DAMAGE)
        assertThat(hero.character.bonus.stoneskinHits).isEqualTo(0)
    }

    @Test
    fun `when also having a magic shield, should halve before absorbing`() {
        val hero: Participant = createTargetHero(magicShieldHp = 20, stoneskinHits = 3)

        val attackData: AttackData = createAttackingEnemy().attackWith(hero, ::ShieldBash)

        assertThat(attackData.absorbedDamage).isEqualTo(5)
        assertThat(attackData.damage).isEqualTo(0)
        assertThat(hero.character.bonus.magicShieldHp).isEqualTo(15)
    }

    @Test
    fun `when attacked by magic, should not use stoneskin`() {
        val hero: Participant = createTargetHero(stoneskinHits = 3)

        val attackData: AttackData = createAttackingEnemy(SkillItemId.STAFF_FIRE).attackWith(hero, ::ElementalAttack)

        assertThat(attackData.isHalvedByStoneskin).isFalse()
        assertThat(hero.character.bonus.stoneskinHits).isEqualTo(3)
    }

    @Test
    fun `when checking for a kill, should count stoneskin without using it up`() {
        val hero: Participant = createTargetHero()
        hero.character.currentHp = 10
        val strike = Strike(AbilityItem(), createAttackingEnemy()).apply { target = hero }
        assertThat(strike.isDamageEnoughToKillTarget()).isTrue()

        hero.character.bonus.stoneskinHits = 1

        assertThat(strike.isDamageEnoughToKillTarget()).isFalse()
        assertThat(hero.character.bonus.stoneskinHits).isEqualTo(1)
    }

    @Test
    fun `when drinking again, should refill the hits instead of adding them`() {
        val bonus = BonusContainer()
        val potion = InventoryItem(group = InventoryGroup.POTION, stoneskinHits = 3)

        bonus.applyPotion(potion)
        assertThat(bonus.wouldPotionHaveEffect(potion)).isFalse()

        bonus.stoneskinHits = 1
        assertThat(bonus.wouldPotionHaveEffect(potion)).isTrue()
        bonus.applyPotion(potion)
        assertThat(bonus.stoneskinHits).isEqualTo(3)
    }

}
