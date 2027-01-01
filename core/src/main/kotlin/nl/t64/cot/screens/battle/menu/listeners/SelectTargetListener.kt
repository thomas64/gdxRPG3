package nl.t64.cot.screens.battle.menu.listeners

import com.badlogic.gdx.Input
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.InputListener
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.components.battle.Participant
import nl.t64.cot.components.party.abilities.BattleAbilityItem
import nl.t64.cot.constants.Constant
import nl.t64.cot.screens.battle.TargetSelection


class SelectTargetListener(
    private val targetSelection: TargetSelection,
    private val confirm: (BattleAbilityItem, Participant) -> Unit,
    private val back: () -> Unit,
    private val showInventory: () -> Unit,
    private val showHelp: () -> Unit,
    private val targetChanged: (BattleAbilityItem, Participant) -> Unit
) : InputListener() {
    private lateinit var selectedAbility: BattleAbilityItem

    override fun keyDown(event: InputEvent, keycode: Int): Boolean {
        if (event.isDialogOpen()) return true

        when (keycode) {
            Input.Keys.LEFT -> selectOther(targetSelection::selectLeft)
            Input.Keys.RIGHT -> selectOther(targetSelection::selectRight)
            Constant.KEYCODE_BOTTOM, Input.Keys.ENTER, Input.Keys.A -> event.handleEnter()
            Constant.KEYCODE_RIGHT, Input.Keys.ESCAPE -> handleEscape(back)
            Constant.KEYCODE_TOP, Input.Keys.I -> showInventory.invoke()
            Constant.KEYCODE_L3, Input.Keys.T -> showHelp.invoke()
        }
        return true
    }

    fun setSelectedAbility(ability: BattleAbilityItem) {
        selectedAbility = ability
    }

    private fun InputEvent.handleEnter() {
        if (isJustOpened()) return

        confirm.invoke(selectedAbility, targetSelection.selectedTarget)
    }

    private fun selectOther(selectNext: () -> Unit) {
        if (!targetSelection.canSelectOther) return

        playSe(AudioEvent.SE_MENU_CURSOR)
        selectNext.invoke()
        targetChanged.invoke(selectedAbility, targetSelection.selectedTarget)
    }

}
