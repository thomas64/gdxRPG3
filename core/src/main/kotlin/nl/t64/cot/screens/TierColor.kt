package nl.t64.cot.screens

import com.badlogic.gdx.scenes.scene2d.ui.Image
import com.badlogic.gdx.utils.Scaling
import nl.t64.cot.Utils.resourceManager
import nl.t64.cot.components.party.inventory.InventoryItem
import nl.t64.cot.constants.Constant


private const val NO_TIER: String = "nothing"
private val TIERS: List<String> = listOf(Constant.BASIC,
                                         Constant.FINE,
                                         Constant.SPECIALIST,
                                         Constant.MASTERWORK,
                                         Constant.EPIC,
                                         Constant.LEGENDARY)

fun createTierColor(item: InventoryItem?): Image {
    val tier: String = TIERS.firstOrNull { item?.id.orEmpty().contains(it) } ?: NO_TIER
    return Image(resourceManager.getAtlasTexture(tier)).apply {
        setScaling(Scaling.none)
        name = "tier color"
    }
}
