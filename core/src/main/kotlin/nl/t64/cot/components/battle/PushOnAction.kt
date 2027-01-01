package nl.t64.cot.components.battle

import nl.t64.cot.constants.Constant


const val PUSH_ON_AP: Int = 1

class PushOnAction(
    private val currentParticipant: Participant
) {
    private val character: Character = currentParticipant.character
    private val pushOnSp: Int = currentParticipant.pushOnSp

    fun isUnable(): String? {
        return when {
            currentParticipant.currentAP >= AP_CAP -> "${character.name} is already at maximum AP!"
            character.currentSp < pushOnSp -> "${character.name} has not enough SP!"
            else -> null
        }
    }

    fun handle(): StatChange {
        character.currentSp -= pushOnSp
        currentParticipant.currentAP += PUSH_ON_AP
        currentParticipant.registerPushOn()
        return StatChange("+$PUSH_ON_AP", "Action Point", Constant.AP_GAIN_GREEN)
    }

}
