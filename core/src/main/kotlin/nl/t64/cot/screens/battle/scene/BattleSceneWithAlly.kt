package nl.t64.cot.screens.battle.scene

import nl.t64.cot.components.battle.Character


private const val ALLY_CENTER_X = 960f

abstract class BattleSceneWithAlly(
    heroCharacter: Character,
    allyCharacter: Character
) : BattleScene(heroCharacter) {

    protected val allyCombatant = HeroCombatantActor(allyCharacter.id, HERO_SCALE)

    init {
        allyCombatant.setPosition(ALLY_CENTER_X - (allyCombatant.width / 2f), heroCombatant.y)
        addActor(allyCombatant)
    }

}
