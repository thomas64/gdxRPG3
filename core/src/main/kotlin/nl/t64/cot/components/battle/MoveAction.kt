package nl.t64.cot.components.battle

import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import kotlin.math.abs


const val SWAP_AP: Int = 1

class MoveAction(
    private val battleField: BattleField,
    private val currentParticipant: Participant,
) {
    private val currentSpace: Int = battleField.getSpaceIndexOfCurrentParticipant()
    private val startingSpace: Int = battleField.startingSpace
    private val movedSpaces: Int = abs(currentSpace - startingSpace)
    val apCost: Int = if (movedSpaces == 0) 0 else movedSpaces + battleField.getPenaltyApForHero()
    val shiftedAllies: List<Participant> = battleField.getShiftedAllies()

    fun didCharacterRemainOnTheSameSpace(): Boolean {
        if (movedSpaces == 0) {
            playSe(AudioEvent.SE_MENU_BACK)
            return true
        } else {
            return false
        }
    }

    fun handle() {
        playSe(AudioEvent.SE_MENU_CONFIRM)
        currentParticipant.currentAP -= apCost
        shiftedAllies.forEach { it.payApLater(SWAP_AP) }
        battleField.setStartingSpace()
    }

}
