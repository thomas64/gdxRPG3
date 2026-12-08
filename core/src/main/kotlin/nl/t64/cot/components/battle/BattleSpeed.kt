package nl.t64.cot.components.battle

import nl.t64.cot.Utils
import nl.t64.cot.Utils.preferenceManager


// a factor this large lets every timed step in a battle finish within a single frame.
private const val FAST_BATTLE_TIME_FACTOR: Float = 1000f

/**
 * The single place where battle time passes. With fast battles on, every animation, pause and delay
 * is skipped, so that only the player's own clicks are left.
 */
object BattleSpeed {

    fun speedUp(delta: Float): Float {
        return if (preferenceManager.isFastBattleOn) delta * FAST_BATTLE_TIME_FACTOR else delta
    }

    fun runWithDelay(delayInSeconds: Float, action: () -> Unit) {
        val delay: Float = if (preferenceManager.isFastBattleOn) 0f else delayInSeconds
        Utils.runWithDelay(delay, action)
    }

    fun sleep(millis: Long) {
        if (preferenceManager.isFastBattleOn) return
        Thread.sleep(millis)
    }

}
