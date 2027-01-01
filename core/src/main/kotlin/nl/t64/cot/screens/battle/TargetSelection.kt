package nl.t64.cot.screens.battle

import nl.t64.cot.components.battle.Character
import nl.t64.cot.components.battle.Participant


class TargetSelection {

    private var availableTargetsFromLeftToRight: List<Participant> = emptyList()
    private var selectedIndex: Int = 0
    private var areAllSelected: Boolean = false
    private var expectedHpChange: Int = 0
    var enemySpacesInRange: List<Int>? = null; private set
    var heroSpacesInRange: List<Int> = emptyList(); private set

    val canSelectOther: Boolean get() = !areAllSelected && availableTargetsFromLeftToRight.size > 1
    val selectedTarget: Participant get() = availableTargetsFromLeftToRight[selectedIndex]

    fun chooseOneOf(availableTargetsFromLeftToRight: List<Participant>, previousTarget: Participant?) {
        this.availableTargetsFromLeftToRight = availableTargetsFromLeftToRight
        selectedIndex = availableTargetsFromLeftToRight.indexOf(previousTarget).coerceAtLeast(0)
        areAllSelected = false
    }

    fun chooseAllOf(availableTargetsFromLeftToRight: List<Participant>) {
        this.availableTargetsFromLeftToRight = availableTargetsFromLeftToRight
        selectedIndex = 0
        areAllSelected = true
    }

    fun showRange(enemySpacesInRange: List<Int>, heroSpacesInRange: List<Int>) {
        this.enemySpacesInRange = enemySpacesInRange
        this.heroSpacesInRange = heroSpacesInRange
    }

    fun showExpectedHpChange(expectedHpChange: Int) {
        this.expectedHpChange = expectedHpChange
    }

    fun clearExpectedHpChange() {
        expectedHpChange = 0
    }

    fun getExpectedHpChangeOf(character: Character): Int {
        return if (isSelected(character)) expectedHpChange else 0
    }

    fun clear() {
        clearExpectedHpChange()
        availableTargetsFromLeftToRight = emptyList()
        selectedIndex = 0
        areAllSelected = false
        enemySpacesInRange = null
        heroSpacesInRange = emptyList()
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
