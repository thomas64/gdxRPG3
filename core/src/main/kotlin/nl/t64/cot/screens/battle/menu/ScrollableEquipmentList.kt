package nl.t64.cot.screens.battle.menu

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import nl.t64.cot.components.party.inventory.BattleWeaponItem
import nl.t64.cot.toDrawable
import com.badlogic.gdx.scenes.scene2d.ui.List as GdxList


private const val MAXIMUM_VISIBLE_ITEMS: Int = 10
private const val SCROLLBAR_WIDTH: Float = 6f
private const val SCROLLBAR_GAP: Float = 8f
private const val SCROLLBAR_KNOB_MINIMUM_HEIGHT: Float = 20f

class ScrollableEquipmentList(
    private val equipmentList: GdxList<BattleWeaponItem>
) : ScrollPane(equipmentList, createScrollBarStyle()) {

    private val isScrollable: Boolean get() = equipmentList.items.size > MAXIMUM_VISIBLE_ITEMS

    init {
        setOverscroll(false, false)
        setScrollingDisabled(true, false)
        setFadeScrollBars(false)
        setScrollbarsOnTop(true)
        equipmentList.addListener(object : ChangeListener() {
            override fun changed(event: ChangeEvent, actor: Actor) {
                scrollToSelectedItem()
            }
        })
    }

    override fun getPrefWidth(): Float {
        return equipmentList.prefWidth + if (isScrollable) SCROLLBAR_GAP + SCROLLBAR_WIDTH else 0f
    }

    override fun getPrefHeight(): Float {
        val heightPerItem: Float = equipmentList.prefHeight / equipmentList.items.size
        return heightPerItem * minOf(equipmentList.items.size, MAXIMUM_VISIBLE_ITEMS)
    }

    private fun scrollToSelectedItem() {
        val topOfSelectedItem: Float = equipmentList.height - equipmentList.selectedIndex * equipmentList.itemHeight
        scrollTo(0f, topOfSelectedItem, 0f, equipmentList.itemHeight)
    }

}

fun Table.getFocusableMenuActor(): Actor {
    val menuActor: Actor = this.children.last()
    return if (menuActor is ScrollableEquipmentList) menuActor.actor else menuActor
}

private fun createScrollBarStyle(): ScrollPane.ScrollPaneStyle {
    return ScrollPane.ScrollPaneStyle().apply {
        vScroll = Color.DARK_GRAY.toDrawable().apply { minWidth = SCROLLBAR_WIDTH }
        vScrollKnob = Color.LIGHT_GRAY.toDrawable().apply {
            minWidth = SCROLLBAR_WIDTH
            minHeight = SCROLLBAR_KNOB_MINIMUM_HEIGHT
        }
    }
}
