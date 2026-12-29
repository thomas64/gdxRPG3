package nl.t64.cot.components.party.abilities

import nl.t64.cot.components.battle.Participant
import nl.t64.cot.components.party.skills.SkillItemId


class Lullaby(
    abilityItem: AbilityItem,
    attacker: Participant
) : PerformingAbilityItem(
    abilityItem,
    attacker
) {

    override fun createPreviewMessage(): String {
        val skillRank: Int = attacker.character.getCalculatedTotalSkillOf(SkillItemId.TROUBADOUR)
        return """
            $name

            Effect:
            Each enemy has a ${calculateDrowsyChance(skillRank)}% chance
            to start its turn with 1 AP less,
            as long as you are performing.
        """.trimIndent().trimMargin()
    }

}
