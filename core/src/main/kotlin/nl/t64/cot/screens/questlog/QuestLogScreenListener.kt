package nl.t64.cot.screens.questlog

import com.badlogic.gdx.Input
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.InputListener
import com.badlogic.gdx.scenes.scene2d.ui.Dialog
import com.badlogic.gdx.scenes.scene2d.ui.List
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.components.quest.QuestGraph
import nl.t64.cot.constants.Constant
import kotlin.math.max
import kotlin.math.min


private const val PAGE_STEP = 10

internal class QuestLogScreenListener(
    private val questList: List<QuestGraph>,
    private val closeScreenFunction: () -> Unit,
    private val inventoryScreenFunction: () -> Unit,
    private val killLogScreenFunction: () -> Unit,
    private val showLegendFunction: () -> Unit,
    private val populateQuestSpecificsFunction: (QuestGraph) -> Unit,
    private val cheatAllQuestsFinishedFunction: () -> Unit
) : InputListener() {

    override fun keyDown(event: InputEvent, keycode: Int): Boolean {
        if (event.stage.actors.items.any { it is Dialog }) return true

        when (keycode) {
            Constant.KEYCODE_RIGHT, Input.Keys.L, Input.Keys.ESCAPE -> closeScreenFunction.invoke()
            Constant.KEYCODE_TOP, Input.Keys.I -> inventoryScreenFunction.invoke()
            Constant.KEYCODE_LEFT, Input.Keys.K -> killLogScreenFunction.invoke()
            Constant.KEYCODE_SELECT, Input.Keys.H -> showLegendFunction.invoke()

            Input.Keys.UP, Input.Keys.DOWN, Input.Keys.HOME, Input.Keys.END -> populateSelectedQuest()
            Constant.KEYCODE_L1, Input.Keys.LEFT -> moveSelectionPageUp()
            Constant.KEYCODE_R1, Input.Keys.RIGHT -> moveSelectionPageDown()

            Input.Keys.NUM_0 -> cheatAllQuestsFinishedFunction.invoke()
        }
        return true
    }

    private fun moveSelectionPageUp() {
        questList.selectedIndex = max(questList.selectedIndex - PAGE_STEP, 0)
        populateSelectedQuest()
    }

    private fun moveSelectionPageDown() {
        questList.selectedIndex = min(questList.selectedIndex + PAGE_STEP, questList.items.size - 1)
        populateSelectedQuest()
    }

    private fun populateSelectedQuest() {
        val selectedQuest: QuestGraph = questList.selected
        populateQuestSpecifics(selectedQuest)
    }

    private fun populateQuestSpecifics(quest: QuestGraph) {
        playSe(AudioEvent.SE_MENU_CURSOR)
        populateQuestSpecificsFunction.invoke(quest)
    }

}
