package nl.t64.cot.gamestate

import nl.t64.cot.components.party.inventory.InventoryGroup
import nl.t64.cot.components.party.skills.SkillItemId
import nl.t64.cot.constants.Constant


object AfterLastdennPartyHistory : PartyHistory() {

    override fun playUntilCheckpoint() {
        BeforeLastdennPartyHistory.playUntilCheckpoint()
        playWithValterInParty()
        playWithFullParty()
        moveHeroLeft("reignald", 2)
    }

    private fun playWithValterInParty() {
        recruit("valter")
        trainSkillAtAcademy("luana", SkillItemId.DRUID, 2)
        receiveXpRewardOf("garrin_happy")
    }

    private fun playWithFullParty() {
        recruit("reignald")
        recruit("ryiah")
        winBattles("alva_battle_11")
        receiveXpRewardOf("quest_lastdenn_ring")
    }

    override fun equipParty() {
        equip(Constant.PLAYER_ID,
              "basic_sword", "basic_light_shield", "fine_fairy_ring", "fine_light_belt",
              "fine_light_helmet", "fine_light_shoulders", "fine_light_chest", "basic_light_cloak",
              "fine_light_bracers", "fine_light_gloves", "fine_light_pants", "fine_light_boots")
        equip("luana",
              "basic_knife", "fine_light_belt",
              "basic_light_helmet", "basic_light_shoulders", "basic_light_chest", "fine_light_cloak",
              "basic_light_bracers", "basic_light_gloves", "basic_light_pants", "basic_light_boots")
        equip("valter",
              "basic_staff_fire", "basic_light_belt",
              "basic_light_helmet", "basic_light_shoulders", "basic_light_chest", "basic_light_cloak",
              "basic_light_bracers", "basic_light_gloves", "basic_light_pants", "basic_light_boots")
        equip("reignald",
              "basic_sword", "basic_medium_shield", "basic_medium_belt",
              "fine_light_helmet", "fine_light_shoulders", "basic_medium_chest", "basic_medium_cloak",
              "fine_light_bracers", "fine_light_gloves", "basic_medium_pants", "basic_medium_boots")
        equip("ryiah",
              "basic_staff_thunder", "basic_light_belt",
              "basic_light_helmet", "basic_light_shoulders", "basic_light_chest", "basic_light_cloak",
              "basic_light_bracers", "basic_light_gloves", "basic_light_pants", "basic_light_boots")
    }

    override fun wearDownUsedGear() {
        wearDown(Constant.PLAYER_ID, InventoryGroup.WEAPON, 20)
        wearDown(Constant.PLAYER_ID, InventoryGroup.SHIELD, 7)
        wearDown("luana", InventoryGroup.WEAPON, 6)
        wearDown("reignald", InventoryGroup.WEAPON, 1)
    }

}
