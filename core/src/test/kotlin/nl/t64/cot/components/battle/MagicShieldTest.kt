package nl.t64.cot.components.battle

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.backends.headless.HeadlessFiles
import nl.t64.cot.components.party.abilities.*
import nl.t64.cot.components.party.skills.SkillItemId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test


internal class MagicShieldTest {

    @BeforeEach
    fun setup() {
        Gdx.files = HeadlessFiles()
    }

    @Test
    fun `when casting, should give more shield hp for each rank in wizard`() {
        assertThat(castMagicShieldWithWizardRank(1)).isEqualTo(20)
        assertThat(castMagicShieldWithWizardRank(5)).isEqualTo(40)
        assertThat(castMagicShieldWithWizardRank(10)).isEqualTo(65)
    }

    @Test
    fun `when shield is stronger than the damage, should absorb everything`() {
        val hero: Participant = createTargetHero(magicShieldHp = 15)

        val attackData: AttackData = createAttackingEnemy().attackWith(hero, ::ShieldBash)

        assertThat(attackData.absorbedDamage).isEqualTo(BASH_DAMAGE)
        assertThat(attackData.damage).isEqualTo(0)
        assertThat(hero.character.bonus.magicShieldHp).isEqualTo(5)
        assertThat(hero.character.currentHp).isEqualTo(START_HP)
    }

    @Test
    fun `when shield breaks, should inflict the remaining damage`() {
        val hero: Participant = createTargetHero(magicShieldHp = 4)

        val attackData: AttackData = createAttackingEnemy().attackWith(hero, ::ShieldBash)

        assertThat(attackData.absorbedDamage).isEqualTo(4)
        assertThat(attackData.damage).isEqualTo(6)
        assertThat(hero.character.bonus.magicShieldHp).isEqualTo(0)
        assertThat(hero.character.currentHp).isEqualTo(START_HP - 6)
    }

    @Test
    fun `when shield is broken, should be possible to cast again`() {
        val hero: Participant = createTargetHero(magicShieldHp = BASH_DAMAGE)
        val magicShield = MagicShield(AbilityItem(), hero).apply { target = hero }
        assertThat(magicShield.isBuffActive()).isTrue()

        createAttackingEnemy().attackWith(hero, ::ShieldBash)

        assertThat(magicShield.isBuffActive()).isFalse()
    }

    @Test
    fun `when attacked by magic, should not absorb anything`() {
        val hero: Participant = createTargetHero(magicShieldHp = 15)

        val attackData: AttackData = createAttackingEnemy(SkillItemId.STAFF_FIRE).attackWith(hero, ::ElementalAttack)

        assertThat(attackData.absorbedDamage).isEqualTo(0)
        assertThat(attackData.damage).isGreaterThan(0)
        assertThat(hero.character.bonus.magicShieldHp).isEqualTo(15)
        assertThat(hero.character.currentHp).isEqualTo(START_HP - attackData.damage)
    }

    @Test
    fun `when checking for a kill, should count the shield for physical attacks only`() {
        val hero: Participant = createTargetHero(magicShieldHp = 1000).apply { character.currentHp = 1 }
        val strike = Strike(AbilityItem(), createAttackingEnemy()).apply { target = hero }
        val fire = ElementalAttack(AbilityItem(), createAttackingEnemy(SkillItemId.STAFF_FIRE)).apply { target = hero }

        assertThat(strike.isDamageEnoughToKillTarget()).isFalse()
        assertThat(fire.isDamageEnoughToKillTarget()).isTrue()
    }

    private fun castMagicShieldWithWizardRank(rank: Int): Int {
        val hero: Participant = createTargetHero(wizardRank = rank)
        MagicShield(AbilityItem(), hero).apply { target = hero }.handle()
        return hero.character.bonus.magicShieldHp
    }

}
