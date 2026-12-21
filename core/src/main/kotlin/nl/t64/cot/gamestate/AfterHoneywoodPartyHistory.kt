package nl.t64.cot.gamestate

import nl.t64.cot.Utils.gameData
import nl.t64.cot.components.party.inventory.InventoryGroup
import nl.t64.cot.components.party.stats.StatItemId
import nl.t64.cot.constants.Constant


object AfterHoneywoodPartyHistory : PartyHistory() {

    override fun replay() {
        playThroughHoneywood()
        equipParty()
        wearDownUsedGear()
        gameData.party.fullRecover()
    }

    fun playThroughHoneywood() {
        playWithMozesAlone()
        playWithLuanaInParty()
        trainMozes()
    }

    private fun playWithMozesAlone() {
        winBattles("battle0001", "battle0003", "battle0004", "battle0005", "battle0006", "battle0007",
                   "battle0008", "battle0009", "battle0010", "battle0011", "quest_get_medicine_academy_shop")
        receiveXpRewardOf("quest_mother_fairy")
        receiveSkillRewardOf("fairy_academy")
        receiveSpellRewardOf("fairy_school")
    }

    private fun playWithLuanaInParty() {
        recruit("luana")
        winBattles("farm_battle1", "farm_battle2", "farm_battle3", "alva_battle_01", "alva_battle_02", "alva_battle_03")
        receiveXpRewardOf("mr_isembert_after_11_after_win")
    }

    private fun trainMozes() {
        trainStat(Constant.PLAYER_ID, StatItemId.DEXTERITY, 2)
        trainStat(Constant.PLAYER_ID, StatItemId.STRENGTH, 2)
    }

    private fun equipParty() {
        equip(Constant.PLAYER_ID,
              "basic_sword", "basic_light_shield", "fine_fairy_ring", "fine_light_belt",
              "basic_light_helmet", "basic_light_shoulders", "basic_light_chest", "basic_light_cloak",
              "basic_light_bracers", "basic_light_gloves", "basic_light_pants", "basic_light_boots")
        equip("luana",
              "basic_knife", "basic_light_belt",
              "basic_light_helmet", "basic_light_shoulders", "basic_light_chest", "basic_light_cloak",
              "basic_light_bracers", "basic_light_gloves", "basic_light_pants", "basic_light_boots")
    }

    private fun wearDownUsedGear() {
        wearDown(Constant.PLAYER_ID, InventoryGroup.WEAPON, 7)
        wearDown(Constant.PLAYER_ID, InventoryGroup.SHIELD, 3)
        wearDown("luana", InventoryGroup.WEAPON, 11)
        putWornDownInInventory("basic_axe", 7)
    }

}
