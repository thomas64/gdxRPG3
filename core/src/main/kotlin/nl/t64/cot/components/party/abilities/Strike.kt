package nl.t64.cot.components.party.abilities

import nl.t64.cot.Utils.preferenceManager
import nl.t64.cot.components.battle.AttackData
import nl.t64.cot.components.battle.Participant
import nl.t64.cot.components.party.CalcAttributeId
import nl.t64.cot.components.party.inventory.InventoryItem
import kotlin.random.Random


private const val TITLE_WIDTH: Int = 8
private const val DETAILED_TITLE_WIDTH: Int = 36

open class Strike(
    abilityItem: AbilityItem,
    attacker: Participant
) : BattleAbilityItem(
    abilityItem,
    attacker
) {

    override fun createCopyForPreview(): BattleAbilityItem {
        return Strike(abilityItem.copy(isPreview = true), attacker)
    }

    override fun createPreviewMessage(): String {
        val weapon: InventoryItem = currentWeapon ?: return createNoWeaponMessage()
        return if (preferenceManager.isCombatDetailsOn) createDetailedMessage(weapon) else createShortMessage(weapon)
    }

    override fun calculateExpectedHpChange(): Int {
        return -calculateDamageForVisual().minusProtection()
    }

    override fun handleSuccess(attackData: AttackData) {
        val isCriticalHit: Boolean = calculateCriticalHitPercentage() > Random.nextInt(0, 100)
        val damageDone: Int = if (isCriticalHit) calculateCriticalDamageMinusProtection() else calculateDamageMinusProtection()

        inflictDamage(damageDone, attackData)

        attackData.hasAdvantage = hasWeaponTriangleAdvantage()
        attackData.hasDisadvantage = hasWeaponTriangleDisadvantage()
        attackData.isCriticalHit = isCriticalHit
    }

    protected open val titleWidth: Int get() = TITLE_WIDTH
    protected open val protectionTitle: String get() = "Enemy protection:"
    protected open val amountOfHitsText: String get() = ""

    protected open fun createAdditionalHitChance(): String {
        return ""
    }

    protected open fun createAdditionalStat(): String {
        return ""
    }

    protected open fun createCostLine(): String {
        return ""
    }

    private fun createDetailedMessage(weapon: InventoryItem): String {
        val weaponHit: Int = weapon.getAttributeOfCalcAttributeId(CalcAttributeId.BASE_HIT)
        val weaponDamage: Int = weapon.getAttributeOfCalcAttributeId(CalcAttributeId.DAMAGE)
        return """
                $name
                ${createEquipmentText(weapon)}   ${createAdvantageText()}
                -------------------------------------------
                Weapon base hit chance:             ${String.format("%3d", weaponHit)} %
                Character modifier:                 ${String.format("%3d", attacker.character.getCalculatedTotalHit() - weaponHit)}
                Troubadour modifier:                ${String.format("%3d", attacker.character.bonus.getHitBonus())}
                Attack type multiplier:             ${getMultiplierForVisual(abilityItem.hitMultiplier)}
                Gambler modifier (+/-):             ${String.format("%3d", getGamblerBonusForVisual())}
                (Dis)advantage modifier:            ${String.format("%3d", getAdvantageBonusHit())}
                -------------------------------------------
                Total hit chance:                   ${String.format("%3d", calculateHitPercentageForVisual())} %
                Critical hit chance:                ${String.format("%3d", calculateCriticalHitPercentage())} %
                ${createAdditionalHitChance()}-------------------------------------------
                -------------------------------------------
                Weapon base damage:                 ${String.format("%3d", weaponDamage)}
                Character modifier:                 ${String.format("%3d", attacker.character.getCalculatedTotalDamage() - weaponDamage)}
                Attack type multiplier:             ${getMultiplierForVisual(abilityItem.damageMultiplier)}
                Gambler modifier (+/-):             ${String.format("%3d", getGamblerBonusForVisual())}
                (Dis)advantage multiplier:          ${getAdvantageMultiplierDamageForVisual()}
                -------------------------------------------
                Total damage:                       ${String.format("%3.0f", calculateDamageForVisual())}
                Critical hit damage:                ${String.format("%3.0f", calculateCriticalDamageForVisual())}
                -------------------------------------------
                -------------------------------------------
                ${protectionTitle.padEnd(DETAILED_TITLE_WIDTH)}${String.format("%3d", getTargetProtection())} %
                Damage to inflict:                  ${String.format("%3d", calculateDamageForVisual().minusProtection())}$amountOfHitsText
                Damage to inflict if critical hit:  ${String.format("%3d", calculateCriticalDamageForVisual().minusProtection())}${createCostLine()}
            """.trimIndent().trimMargin()
    }

    private fun createShortMessage(weapon: InventoryItem): String {
        return """
                $name
                ${createEquipmentText(weapon)}
                ${createAdvantageText()}

                ${"Hit:".padEnd(titleWidth)}${String.format("%3d", calculateHitPercentageForVisual())} %
                ${createAdditionalStat()}${"Damage:".padEnd(titleWidth)}${String.format("%3d", calculateDamageForVisual().minusProtection())}$amountOfHitsText
                ${"Crit:".padEnd(titleWidth)}${String.format("%3d", calculateCriticalHitPercentage())} %${createCostLine()}
            """.trimIndent().trimMargin()
    }

}
