package nl.t64.cot.screens.battle.menu

import nl.t64.cot.components.battle.Participant
import nl.t64.cot.components.party.HeroItem
import nl.t64.cot.components.party.abilities.BattleAbilityItem
import nl.t64.cot.components.party.inventory.BattlePotionItem
import nl.t64.cot.components.party.inventory.BattleWeaponItem


class BattleMenuHandlers(
    val cheatWinBattle: () -> Unit,
    val openPauseMenu: () -> Unit,
    val showHelpScreen: () -> Unit,

    val showInventoryScreenPreBattle: () -> Unit,
    val startBattle: () -> Unit,
    val heroIsSelectedForPrePotion: (String) -> Unit,
    val switchPreBattleHero: (HeroItem) -> Unit,
    val equipPreBattle: (BattleWeaponItem) -> Unit,
    val showConfirmPotionDialogPreBattle: (BattlePotionItem) -> Unit,

    val showInventoryScreen: () -> Unit,
    val showFleeDialog: () -> Unit,
    val delayTurnConfirmed: (Int) -> Unit,
    val tryPushOn: () -> Unit,
    val showConfirmRestDialog: () -> Unit,
    val endTurn: () -> Unit,
    val attack: (BattleAbilityItem, Participant) -> Unit,
    val useSpecial: (BattleAbilityItem, Participant) -> Unit,
    val equip: (BattleWeaponItem) -> Unit,
    val showConfirmPotionDialog: (BattlePotionItem) -> Unit,

    val confirmMovement: () -> Unit,
    val confirmStealthMovement: () -> Unit
)
