package nl.t64.cot.components.battle

import com.badlogic.gdx.graphics.Color
import nl.t64.cot.components.party.HeroItem
import kotlin.math.roundToInt


class RestAction(
    private val currentParticipant: Participant
) {
    private val character: Character = currentParticipant.character
    private val hero: HeroItem = character as HeroItem
    val apCost: Int = currentParticipant.currentAP
    val recoveredHp: Int = calculateRecovery().coerceAtMost(hero.maximumHp - hero.currentHp)
    private val message = """
        Resting will make ${character.name} end
        this turn and recover $recoveredHp HP.

        """

    fun isAble(): Pair<Boolean, String> {
        return if (currentParticipant.currentAP < 1) {
            Pair(false, (message + "Not enough AP!").trimIndent())
        } else if (character.currentHp == character.maximumHp) {
            Pair(false, (message + "Already at maximum HP.").trimIndent())
        } else {
            Pair(true, (message + "Do you want to rest? ($apCost AP)").trimIndent())
        }
    }

    fun handle(): StatChange {
        currentParticipant.currentAP = 0
        hero.recoverPartHp(recoveredHp)
        return StatChange("+$recoveredHp", "Hit Points", Color.GREEN)
    }

    private fun calculateRecovery(): Int {
        val percent: Float = apCost * 0.02f
        return (hero.maximumHp * percent).roundToInt().coerceAtLeast(1)
    }

}
