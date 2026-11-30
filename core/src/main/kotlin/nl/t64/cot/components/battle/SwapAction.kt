package nl.t64.cot.components.battle


const val SWAP_AP: Int = 1

class SwapAction(
    private val battleField: BattleField,
    private val currentParticipant: Participant,
    private val ally: Participant
) {

    fun isUnable(): String? {
        if (ally.projectedAP >= SWAP_AP) return null
        return """
            Swapping costs both heroes $SWAP_AP AP.
            ${ally.character.name} has not enough AP!
            """.trimIndent()
    }

    fun handle() {
        currentParticipant.currentAP -= SWAP_AP
        ally.payApLater(SWAP_AP)
        battleField.swapActingHeroWith(ally)
    }

}
