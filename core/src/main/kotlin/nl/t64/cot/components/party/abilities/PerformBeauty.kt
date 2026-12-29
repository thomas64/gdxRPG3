package nl.t64.cot.components.party.abilities

import nl.t64.cot.components.battle.Participant


class PerformBeauty(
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
            Bonus to hit for all allies,
            as long as you are performing.
        """.trimIndent().trimMargin()
    }

}
