package nl.t64.cot.screens.battle

import nl.t64.cot.components.battle.Character
import nl.t64.cot.components.battle.Participant


class TargetSelection {

    private var availableTargetsFromLeftToRight: List<Participant> = emptyList()
    private var selectedIndex: Int = 0
    private var areAllSelected: Boolean = false
    var enemySpacesInRange: List<Int>? = null; private set

    val selectedTarget: Participant get() = availableTargetsFromLeftToRight[selectedIndex]

    fun chooseOneOf(
        availableTargetsFromLeftToRight: List<Participant>,
        previousTarget: Participant?,
        enemySpacesInRange: List<Int>
    ) {
        this.availableTargetsFromLeftToRight = availableTargetsFromLeftToRight
        selectedIndex = availableTargetsFromLeftToRight.indexOf(previousTarget).coerceAtLeast(0)
        areAllSelected = false
        this.enemySpacesInRange = enemySpacesInRange
    }

    fun chooseAllOf(availableTargetsFromLeftToRight: List<Participant>) {
        this.availableTargetsFromLeftToRight = availableTargetsFromLeftToRight
        selectedIndex = 0
        areAllSelected = true
        enemySpacesInRange = emptyList()
    }

    fun clear() {
        availableTargetsFromLeftToRight = emptyList()
        selectedIndex = 0
        areAllSelected = false
        enemySpacesInRange = null
    }

    fun selectLeft() {
        selectWithWrapAround(selectedIndex - 1)
    }

    fun selectRight() {
        selectWithWrapAround(selectedIndex + 1)
    }

    fun isSelected(character: Character): Boolean {
        return if (areAllSelected) {
            availableTargetsFromLeftToRight.any { it.character == character }
        } else {
            availableTargetsFromLeftToRight.getOrNull(selectedIndex)?.character == character
        }
    }

    private fun selectWithWrapAround(index: Int) {
        selectedIndex = index.mod(availableTargetsFromLeftToRight.size)
    }

}
