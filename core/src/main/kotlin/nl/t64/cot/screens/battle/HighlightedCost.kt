package nl.t64.cot.screens.battle

import nl.t64.cot.components.battle.Character
import nl.t64.cot.components.battle.SWAP_AP


class HighlightedCost {

    var apCost: Int = 0; private set
    var spCost: Int = 0; private set
    private var swappedAllies: List<Character> = emptyList()

    fun changeTo(apCost: Int, spCost: Int = 0, swappedAllies: List<Character> = emptyList()) {
        this.apCost = apCost
        this.spCost = spCost
        this.swappedAllies = swappedAllies
    }

    fun clear() {
        apCost = 0
        spCost = 0
        swappedAllies = emptyList()
    }

    fun getSwapCostOf(character: Character): Int {
        return if (character in swappedAllies) SWAP_AP else 0
    }

}
