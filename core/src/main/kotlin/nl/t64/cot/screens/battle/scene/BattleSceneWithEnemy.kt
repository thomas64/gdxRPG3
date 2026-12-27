package nl.t64.cot.screens.battle.scene

import nl.t64.cot.components.battle.Character


private const val ENEMY_SCALE = 2.5f
private const val ENEMY_CENTER_X = 1340f

abstract class BattleSceneWithEnemy(
    heroCharacter: Character,
    enemyCharacter: Character
) : BattleScene(heroCharacter) {

    protected val enemyCombatant = EnemyCombatantActor(enemyCharacter.id, ENEMY_SCALE)

    // the enemy is put behind the hero, so that a hero who steps forward stands in front of it.
    init {
        enemyCombatant.setPosition(ENEMY_CENTER_X - (enemyCombatant.width / 2f), heroCombatant.y)
        addActorBefore(heroCombatant, enemyCombatant)
    }

}
