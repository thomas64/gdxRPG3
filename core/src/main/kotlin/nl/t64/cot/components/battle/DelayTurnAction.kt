package nl.t64.cot.components.battle


class DelayTurnAction(
    private val currentParticipant: Participant
) {
    private val character: Character = currentParticipant.character
    private val message = """
        Delaying will make ${character.name} end this turn and
        become next in line, keeping ${character.gender} current AP.
        But ${character.gender} turn after that will come a bit later.

        """

    fun isAble(): Pair<Boolean, String> {
        return if (currentParticipant.currentAP < 1) {
            Pair(false, (message + "Not enough AP!").trimIndent())
        } else {
            Pair(true, (message + "Do you want to delay your turn?").trimIndent())
        }
    }

}
