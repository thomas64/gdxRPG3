package nl.t64.cot.components.battle

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.backends.headless.HeadlessFiles
import nl.t64.cot.components.party.HeroItem
import nl.t64.cot.components.party.abilities.*
import nl.t64.cot.components.party.inventory.InventoryGroup
import nl.t64.cot.components.party.inventory.InventoryItem
import nl.t64.cot.components.party.skills.SkillContainer
import nl.t64.cot.components.party.skills.SkillItemId
import nl.t64.cot.components.party.stats.StatContainer
import nl.t64.cot.components.party.stats.StatItemId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test


private const val START_HP: Int = 40
private const val BASH_DAMAGE: Int = 10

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
        val hero: Participant = createHero(magicShieldHp = 15)

        val attackData: AttackData = createEnemy().attackWith(hero, ::ShieldBash)

        assertThat(attackData.absorbedDamage).isEqualTo(BASH_DAMAGE)
        assertThat(attackData.damage).isEqualTo(0)
        assertThat(hero.character.bonus.magicShieldHp).isEqualTo(5)
        assertThat(hero.character.currentHp).isEqualTo(START_HP)
    }

    @Test
    fun `when shield breaks, should inflict the remaining damage`() {
        val hero: Participant = createHero(magicShieldHp = 4)

        val attackData: AttackData = createEnemy().attackWith(hero, ::ShieldBash)

        assertThat(attackData.absorbedDamage).isEqualTo(4)
        assertThat(attackData.damage).isEqualTo(6)
        assertThat(hero.character.bonus.magicShieldHp).isEqualTo(0)
        assertThat(hero.character.currentHp).isEqualTo(START_HP - 6)
    }

    @Test
    fun `when shield is broken, should be possible to cast again`() {
        val hero: Participant = createHero(magicShieldHp = BASH_DAMAGE)
        val magicShield = MagicShield(AbilityItem(), hero).apply { target = hero }
        assertThat(magicShield.isBuffActive()).isTrue()

        createEnemy().attackWith(hero, ::ShieldBash)

        assertThat(magicShield.isBuffActive()).isFalse()
    }

    @Test
    fun `when attacked by magic, should not absorb anything`() {
        val hero: Participant = createHero(magicShieldHp = 15)

        val attackData: AttackData = createEnemy(SkillItemId.STAFF_FIRE).attackWith(hero, ::ElementalAttack)

        assertThat(attackData.absorbedDamage).isEqualTo(0)
        assertThat(attackData.damage).isGreaterThan(0)
        assertThat(hero.character.bonus.magicShieldHp).isEqualTo(15)
        assertThat(hero.character.currentHp).isEqualTo(START_HP - attackData.damage)
    }

    @Test
    fun `when checking for a kill, should count the shield for physical attacks only`() {
        val hero: Participant = createHero(magicShieldHp = 1000).apply { character.currentHp = 1 }
        val strike = Strike(AbilityItem(), createEnemy()).apply { target = hero }
        val fire = ElementalAttack(AbilityItem(), createEnemy(SkillItemId.STAFF_FIRE)).apply { target = hero }

        assertThat(strike.isDamageEnoughToKillTarget()).isFalse()
        assertThat(fire.isDamageEnoughToKillTarget()).isTrue()
    }

    private fun castMagicShieldWithWizardRank(rank: Int): Int {
        val hero: Participant = createHero(wizardRank = rank)
        MagicShield(AbilityItem(), hero).apply { target = hero }.handle()
        return hero.character.bonus.magicShieldHp
    }

    private fun Participant.attackWith(
        hero: Participant,
        createAttack: (AbilityItem, Participant) -> BattleAbilityItem
    ): AttackData {
        val attackData = AttackData()
        createAttack.invoke(AbilityItem(), this)
            .apply { target = hero }
            .handleSuccess(attackData)
        return attackData
    }

    private fun createHero(magicShieldHp: Int = 0, wizardRank: Int = 1): Participant {
        val skills = SkillContainer(mapOf(SkillItemId.WIZARD.name to wizardRank))
        val hero = HeroItem(id = "a", name = "A", stats = createStats(), skills = skills)
        hero.currentHp = START_HP
        hero.bonus.magicShieldHp = magicShieldHp
        return Participant(hero)
    }

    private fun createEnemy(weaponSkill: SkillItemId = SkillItemId.SWORD): Participant {
        val enemy = EnemyItem(id = "x", name = "X", ap = 6, stats = createStats())
        val weapon = InventoryItem(group = InventoryGroup.WEAPON, skill = weaponSkill, minStrength = 1, damage = 10)
        val shield = InventoryItem(group = InventoryGroup.SHIELD, defense = BASH_DAMAGE)
        enemy.forceSetInventoryItemFor(InventoryGroup.WEAPON, weapon)
        enemy.forceSetInventoryItemFor(InventoryGroup.SHIELD, shield)
        return Participant(enemy)
    }

    private fun createStats(): StatContainer {
        return StatContainer(StatItemId.entries.associate { it.name to 10 })
    }

}
