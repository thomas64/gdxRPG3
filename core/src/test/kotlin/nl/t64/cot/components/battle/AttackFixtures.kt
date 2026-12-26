package nl.t64.cot.components.battle

import nl.t64.cot.components.party.HeroItem
import nl.t64.cot.components.party.abilities.AbilityItem
import nl.t64.cot.components.party.abilities.BattleAbilityItem
import nl.t64.cot.components.party.inventory.InventoryGroup
import nl.t64.cot.components.party.inventory.InventoryItem
import nl.t64.cot.components.party.skills.SkillContainer
import nl.t64.cot.components.party.skills.SkillItemId
import nl.t64.cot.components.party.stats.StatContainer
import nl.t64.cot.components.party.stats.StatItemId


internal const val START_HP: Int = 40
internal const val BASH_DAMAGE: Int = 10

internal fun createTargetHero(magicShieldHp: Int = 0, stoneskinHits: Int = 0, wizardRank: Int = 1): Participant {
    val skills = SkillContainer(mapOf(SkillItemId.WIZARD.name to wizardRank))
    val hero = HeroItem(id = "a", name = "A", stats = createStats(), skills = skills)
    hero.currentHp = START_HP
    hero.bonus.magicShieldHp = magicShieldHp
    hero.bonus.stoneskinHits = stoneskinHits
    return Participant(hero)
}

internal fun createAttackingEnemy(weaponSkill: SkillItemId = SkillItemId.SWORD): Participant {
    val enemy = EnemyItem(id = "x", name = "X", ap = 6, stats = createStats())
    val weapon = InventoryItem(group = InventoryGroup.WEAPON, skill = weaponSkill, minStrength = 1, damage = 10)
    val shield = InventoryItem(group = InventoryGroup.SHIELD, defense = BASH_DAMAGE)
    enemy.forceSetInventoryItemFor(InventoryGroup.WEAPON, weapon)
    enemy.forceSetInventoryItemFor(InventoryGroup.SHIELD, shield)
    return Participant(enemy)
}

internal fun Participant.attackWith(
    hero: Participant,
    createAttack: (AbilityItem, Participant) -> BattleAbilityItem
): AttackData {
    val attackData = AttackData()
    createAttack.invoke(AbilityItem(), this)
        .apply { target = hero }
        .handleSuccess(attackData)
    return attackData
}

private fun createStats(): StatContainer {
    return StatContainer(StatItemId.entries.associate { it.name to 10 })
}
