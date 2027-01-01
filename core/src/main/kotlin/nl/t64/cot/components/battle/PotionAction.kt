package nl.t64.cot.components.battle

import com.badlogic.gdx.graphics.Color
import nl.t64.cot.Utils.gameData
import nl.t64.cot.components.party.CalcAttributeId
import nl.t64.cot.components.party.inventory.BattlePotionItem
import nl.t64.cot.components.party.skills.SkillItemId
import nl.t64.cot.components.party.stats.StatItemId
import nl.t64.cot.constants.Constant


const val POTION_AP: Int = 3

class PotionAction(
    private val currentParticipant: Participant,
    private val selectedPotion: BattlePotionItem,
    private val potionAp: Int = POTION_AP
) {
    private val character: Character = currentParticipant.character
    private val isPreBattle: Boolean = potionAp == 0
    val isAdrenaline: Boolean = selectedPotion.inventoryItem.actionPoints > 0
    val gainedApAfterCost: Int = calculateGainedApAfterCost()

    fun isAble(): Pair<Boolean, String> {
        val reasonWhyUnable: String? = getReasonWhyUnable()
        val question: String = "Do you want to drink this" + System.lineSeparator() +
            "${selectedPotion.name}?${getApCostText()}"
        val message: String =
            """${selectedPotion.description}
                |
                |${reasonWhyUnable ?: question}""".trimIndent().trimMargin()
        return Pair(reasonWhyUnable == null, message)
    }

    fun handle(): List<StatChange> {
        currentParticipant.currentAP -= potionAp
        gameData.inventory.autoRemoveItem(selectedPotion.id, 1)
        return if (isAdrenaline) listOf(drinkAdrenaline()) else character.drink(selectedPotion)
    }

    private fun getReasonWhyUnable(): String? {
        return if (isAdrenaline) getReasonWhyUnableToDrinkAdrenaline() else getReasonWhyUnableToDrinkRegularPotion()
    }

    private fun getReasonWhyUnableToDrinkAdrenaline(): String? {
        return when {
            isPreBattle -> "It can only be used during the battle!"
            currentParticipant.hasApDebt -> "${character.name} already used one this turn!"
            currentParticipant.currentAP >= AP_CAP -> "${character.name} is already at maximum AP!"
            else -> getReasonWhyUnableToPay()
        }
    }

    private fun getReasonWhyUnableToDrinkRegularPotion(): String? {
        return if (character.canUsePotion(selectedPotion.inventoryItem)) {
            getReasonWhyUnableToPay()
        } else {
            "It would have no effect!"
        }
    }

    private fun getReasonWhyUnableToPay(): String? {
        return if (currentParticipant.currentAP < potionAp) "Not enough AP!" else null
    }

    private fun getApCostText(): String {
        return if (isPreBattle) "" else " ($potionAp AP)"
    }

    private fun drinkAdrenaline(): StatChange {
        currentParticipant.currentAP += selectedPotion.inventoryItem.actionPoints
        currentParticipant.payApLater(selectedPotion.inventoryItem.apDebt)
        return StatChange("+$gainedApAfterCost", CalcAttributeId.ACTION_POINTS.title, Constant.AP_GAIN_GREEN)
    }

    private fun calculateGainedApAfterCost(): Int {
        val apAfterDrinking: Int = currentParticipant.currentAP - potionAp + selectedPotion.inventoryItem.actionPoints
        return apAfterDrinking.coerceAtMost(AP_CAP) - currentParticipant.currentAP
    }

    private fun Character.drink(potion: BattlePotionItem): List<StatChange> {
        val (recoveredHp, recoveredSp) = this.applyRecoveryEffects(potion)
        this.applyBuffEffects(potion)
        return determineStatChanges(potion, recoveredHp, recoveredSp)
    }

    private fun Character.applyRecoveryEffects(potion: BattlePotionItem): Pair<Int, Int> {
        val effect = potion.inventoryItem

        val oldHp = this.currentHp
        val oldSp = this.currentSp

        if (effect.hp > 0) this.recoverPartHp(effect.hp)
        if (effect.sp > 0) this.recoverPartSp(effect.sp)

        return Pair(this.currentHp - oldHp, this.currentSp - oldSp)
    }

    private fun Character.applyBuffEffects(potion: BattlePotionItem) {
        this.bonus.applyPotion(potion.inventoryItem)
    }

    private fun determineStatChanges(potion: BattlePotionItem,
                                     recoveredHp: Int,
                                     recoveredSp: Int): List<StatChange> {
        val effect = potion.inventoryItem
        val isRecoveryPotion: Boolean = effect.hp > 0 || effect.sp > 0
        return if (isRecoveryPotion) {
            determineRecoveryChanges(recoveredHp, recoveredSp)
        } else {
            listOf(determineBuffChange(potion))
        }
    }

    // a recovery that had nothing left to restore is not shown.
    private fun determineRecoveryChanges(recoveredHp: Int, recoveredSp: Int): List<StatChange> {
        return listOfNotNull(
            StatChange("+$recoveredHp", "Hit Points", Color.GREEN).takeIf { recoveredHp > 0 },
            StatChange("+$recoveredSp", "Stamina Points", Color.CYAN).takeIf { recoveredSp > 0 }
        )
    }

    private fun determineBuffChange(potion: BattlePotionItem): StatChange {
        val effect = potion.inventoryItem

        return when {
            // @formatter:off
            effect.stoneskinHits > 0 -> StatChange("Stoneskin",               "${effect.stoneskinHits} hits", Color.YELLOW)
            effect.intelligence > 0  -> StatChange("+${effect.intelligence}", StatItemId.INTELLIGENCE.title,  Color.MAGENTA)
            effect.dexterity > 0     -> StatChange("+${effect.dexterity}",    StatItemId.DEXTERITY.title,     Color.MAGENTA)
            effect.strength > 0      -> StatChange("+${effect.strength}",     StatItemId.STRENGTH.title,      Color.MAGENTA)
            effect.speed > 0         -> StatChange("+${effect.speed}",        StatItemId.SPEED.title,         Color.MAGENTA)
            effect.willpower > 0     -> StatChange("+${effect.willpower}",    StatItemId.WILLPOWER.title,     Color.MAGENTA)
            effect.stealth > 0       -> StatChange("+${effect.stealth}",      SkillItemId.STEALTH.title,      Color.LIGHT_GRAY)
            // @formatter:on
            else -> throw IllegalStateException("Effect of potion ${potion.name} unknown.")
        }
    }

}
