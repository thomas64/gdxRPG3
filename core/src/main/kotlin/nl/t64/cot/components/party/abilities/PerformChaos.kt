package nl.t64.cot.components.party.abilities

import nl.t64.cot.components.battle.Participant


class PerformChaos(
    abilityItem: AbilityItem,
    attacker: Participant
) : PerformingAbilityItem(
    abilityItem,
    attacker
) {

    override fun createPreviewMessage(): String {
        return """
            $name

            Effect:
            Penalty to hit to all enemies,
            as long as you are performing.
        """.trimIndent().trimMargin()
    }

}
