package nl.t64.cot.screens.battle.menu


// Not a data class: the list finds the selected item by equality, and the same name can appear more than once.
class BattleTurnItem(
    val name: String
) {
    override fun toString(): String {
        return name
    }
}
