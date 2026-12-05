package nl.t64.cot.components.battle

import com.badlogic.gdx.graphics.Color
import nl.t64.cot.components.party.CalcAttributeId


class EndTurnAction(
    private val currentParticipant: Participant
) {

    fun handle(): StatChange? {
        val carryOver: Int = currentParticipant.calculateCarryOverAp()
        val alreadyCarried: Int = (currentParticipant.currentAP - currentParticipant.maximumAP).coerceAtLeast(0)
        val gain: Int = carryOver - alreadyCarried
        return if (gain <= 0) null else StatChange("+$gain", CalcAttributeId.ACTION_POINTS.title, Color.WHITE)
    }

}
