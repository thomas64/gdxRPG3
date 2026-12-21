package nl.t64.cot.gamestate

import nl.t64.cot.Utils.gameData
import nl.t64.cot.components.party.inventory.InventoryGroup
import nl.t64.cot.components.party.skills.SkillItemId
import nl.t64.cot.components.party.stats.StatItemId
import nl.t64.cot.constants.Constant


object BeforeLastdennPartyHistory : PartyHistory() {

    override fun replay() {
        AfterHoneywoodPartyHistory.playThroughHoneywood()
        playAlvaRoad()
        helpHoneywoodInn()
        learnFromSwordmasterDeryk()
        trainLuana()
        equipParty()
        wearDownUsedGear()
        gameData.party.fullRecover()
    }

    private fun playAlvaRoad() {
        winBattles("alva_battle_04", "alva_battle_05", "alva_battle_07", "alva_battle_08", "alva_battle_09",
                   "alva_battle_10", "alva_battle_12", "alva_battle_13", "alva_battle_14")
    }

    private fun helpHoneywoodInn() {
        winBattles("quest_honeywood_inn_price-1")
        receiveXpRewardOf("quest_honeywood_inn_price-1")
    }

    private fun learnFromSwordmasterDeryk() {
        receiveSpellRewardOf("quest_honeywood_swordmaster_school")
    }

    private fun trainLuana() {
        trainStat("luana", StatItemId.STAMINA, 1)
        trainSkillWithoutTeacher("luana", SkillItemId.THIEF, 1)
        trainSkillAtAcademy("luana", SkillItemId.RANGER, 1)
        trainSkillAtAcademy("luana", SkillItemId.DIPLOMAT, 1)
    }

    private fun equipParty() {
        equip(Constant.PLAYER_ID,
              "basic_sword", "basic_light_shield", "fine_fairy_ring", "fine_light_belt",
              "fine_light_helmet", "basic_light_shoulders", "basic_light_chest", "basic_light_cloak",
              "fine_light_bracers", "basic_light_gloves", "basic_light_pants", "basic_light_boots")
        equip("luana",
              "basic_knife", "basic_light_belt",
              "basic_light_helmet", "basic_light_shoulders", "basic_light_chest", "fine_light_cloak",
              "basic_light_bracers", "basic_light_gloves", "basic_light_pants", "basic_light_boots")
    }

    private fun wearDownUsedGear() {
        wearDown(Constant.PLAYER_ID, InventoryGroup.WEAPON, 20)
        wearDown(Constant.PLAYER_ID, InventoryGroup.SHIELD, 7)
        wearDown("luana", InventoryGroup.WEAPON, 3)
    }

}
