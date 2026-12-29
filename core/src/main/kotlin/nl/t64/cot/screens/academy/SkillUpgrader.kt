package nl.t64.cot.screens.academy

import com.badlogic.gdx.scenes.scene2d.Stage
import nl.t64.cot.Utils.gameData
import nl.t64.cot.Utils.worldScreen
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.stopAllSe
import nl.t64.cot.components.party.HeroItem
import nl.t64.cot.components.party.abilities.AbilityDatabase
import nl.t64.cot.components.party.abilities.AbilityItemId
import nl.t64.cot.components.party.abilities.ResourceType
import nl.t64.cot.components.party.skills.SkillItem
import nl.t64.cot.components.party.skills.SkillItemId
import nl.t64.cot.screens.dialog.MessageDialog
import nl.t64.cot.screens.dialog.QuestionDialog
import nl.t64.cot.screens.inventory.InventoryUtils
import nl.t64.cot.screens.school.SpellLearner


class SkillUpgrader private constructor(
    trainerSkill: SkillItem,
    private val stage: Stage,
    private val setHasJustUpdatedToTrue: () -> Unit
) {

    companion object {
        fun upgradeSkill(skillToUpgrade: SkillItem, stage: Stage, actionAfterSuccess: () -> Unit) {
            SkillUpgrader(skillToUpgrade, stage, actionAfterSuccess).upgrade()
        }
    }

    private val selectedHero: HeroItem = InventoryUtils.getSelectedHero()
    private val skillToUpgrade: SkillItem = selectedHero.getSkillById(trainerSkill.id)
    private val skillName: String = skillToUpgrade.name

    private val xpCost: Int = skillToUpgrade.getXpCostForNextRank(trainerSkill)
    private val goldCost: Int = skillToUpgrade.getGoldCostForNextRank(trainerSkill)
    private val hasEnoughXp: Boolean = selectedHero.hasEnoughXpFor(xpCost)
    private val hasEnoughGold: Boolean = gameData.inventory.hasEnoughOfItem(ResourceType.GOLD.id, goldCost)

    private fun upgrade() {
        when {
            selectedHero.isDead -> showError("${selectedHero.name} is deceased.")
            xpCost == -2 -> showError("I cannot train you in the $skillName skill any further.")
            xpCost == -1 -> showError("${selectedHero.name} is not capable of acquiring the $skillName skill.")
            xpCost == 0 -> showError("You cannot train in the $skillName skill any further.")
            !hasEnoughXp -> showError("I'm sorry. You don't seem to have enough XP.")
            !hasEnoughGold -> showError("I'm sorry. You don't seem to have enough gold.")
            else -> showConfirmDialog()
        }
    }

    private fun showError(message: String) {
        MessageDialog(message).show(stage, AudioEvent.SE_MENU_ERROR)
    }

    private fun showConfirmDialog() {
        val question = """
            Are you sure you wish to train
            ${selectedHero.name} with $skillName for $xpCost XP and $goldCost gold?""".trimIndent()
        val dialog = QuestionDialog(question) { upgradeSkill() }
        dialog.show(stage, AudioEvent.SE_CONVERSATION_NEXT, 0)
    }

    private fun upgradeSkill() {
        gameData.inventory.autoRemoveItem(ResourceType.GOLD.id, goldCost)
        selectedHero.doUpgrade(skillToUpgrade, xpCost)
        possibleLearnAbilitiesThatBelongToThisSkill()
        possibleUpdateSparkles()
        setHasJustUpdatedToTrue.invoke()
        showConfirmMessage()
    }

    private fun possibleUpdateSparkles() {
        if (skillToUpgrade.id == SkillItemId.RANGER) {
            worldScreen.updateLoot()
        }
    }

    private fun possibleLearnAbilitiesThatBelongToThisSkill() {
        if (skillToUpgrade.rank != 1) return

        when (skillToUpgrade.id) {
            SkillItemId.SHIELD -> learnForFree(AbilityItemId.GUARD)
            SkillItemId.WARRIOR -> learnForFree(AbilityItemId.STAGGER)
            SkillItemId.HEALER -> learnForFree(AbilityItemId.LAY_ON_HANDS, AbilityItemId.HEAL_WITH_HERBS)
            // todo, kies standaard abilities voor troubadour. of wellicht geen?
            // SkillItemId.TROUBADOUR -> learnForFree(AbilityItemId.PERFORM_BEAUTY, AbilityItemId.PERFORM_CHAOS)
            else -> {}
        }
    }

    private fun learnForFree(vararg ids: AbilityItemId) {
        ids.forEach { SpellLearner.learnSpellForFree(AbilityDatabase.createAbilityItem(it)) }
    }

    private fun showConfirmMessage() {
        stopAllSe()
        MessageDialog("""
                ${skillToUpgrade.name}:
                ${skillToUpgrade.rank - 1} -> ${skillToUpgrade.rank}""".trimIndent())
            .show(stage, AudioEvent.SE_UPGRADE)
    }

}
