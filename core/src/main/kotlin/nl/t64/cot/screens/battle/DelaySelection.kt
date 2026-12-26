package nl.t64.cot.screens.battle

import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe


class DelaySelection {

    private var maximumTurnsToWait: Int = 0
    var turnsToWait: Int = 0; private set

    fun startWithin(maximumTurnsToWait: Int) {
        this.maximumTurnsToWait = maximumTurnsToWait
        turnsToWait = 0
    }

    fun clear() {
        maximumTurnsToWait = 0
        turnsToWait = 0
    }

    fun waitOneTurnLess() {
        waitFor(turnsToWait - 1)
    }

    fun waitOneTurnMore() {
        waitFor(turnsToWait + 1)
    }

    private fun waitFor(newTurnsToWait: Int) {
        if (newTurnsToWait in 0..maximumTurnsToWait) {
            turnsToWait = newTurnsToWait
            playSe(AudioEvent.SE_MENU_CURSOR)
        } else {
            playSe(AudioEvent.SE_MENU_ERROR)
        }
    }

}
