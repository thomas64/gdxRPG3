package nl.t64.cot.components.party.abilities

import nl.t64.cot.Utils.preferenceManager
import nl.t64.cot.components.battle.AttackData
import nl.t64.cot.components.battle.Participant
import nl.t64.cot.components.party.CalcAttributeId
import nl.t64.cot.components.party.skills.SkillItemId


class ElementalAttack(
    abilityItem: AbilityItem,
    attacker: Participant
) : Strike(
    abilityItem,
    attacker
) {

    override fun handle(): List<AttackData> {
        val attackDataList = super.handle()
        attackDataList.forEach { it.magicAbility = abilityItem.id }
        return attackDataList
    }

    override fun createCopyForPreview(): BattleAbilityItem {
        return ElementalAttack(abilityItem.copy(isPreview = true), attacker)
    }

    override fun createPreviewMessage(): String {
        if (preferenceManager.isCombatDetailsOn) {

            return currentWeapon?.let {
                val weaponHit: Int = it.getAttributeOfCalcAttributeId(CalcAttributeId.BASE_HIT)
                val weaponDamage: Int = it.getAttributeOfCalcAttributeId(CalcAttributeId.DAMAGE)
                """
                $name
                ${createEffectiveMessage()}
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
                -------------------------------------------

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

                Enemy magic protection:             ${String.format("%3d", getTargetProtection())} %
                Damage to inflict:                  ${String.format("%3d", calculateDamageForVisual().minusProtection())}
                Damage to inflict if critical hit:  ${String.format("%3d", calculateCriticalDamageForVisual().minusProtection())}

                [GRAY]Cost:   ${createResourceCost()}[BLACK]
                [GRAY]Weapon: ${it.name} ${it.getDurabilityText()}[BLACK]

            """.trimIndent().trimMargin()
            } ?: createNoWeaponMessage()

        } else {

            return currentWeapon?.let {
                """
                $name
                ${createEffectiveMessage()}
                Hit:    ${String.format("%3d", calculateHitPercentageForVisual())} %
                Damage: ${String.format("%3d", calculateDamageForVisual().minusProtection())}
                Crit:   ${String.format("%3d", calculateCriticalHitPercentage())} %

                [GRAY]Cost:   ${createResourceCost()}[BLACK]
                [GRAY]${createEquipmentLines("Weapon: ", it)}[BLACK]
            """.trimIndent().trimMargin()
            } ?: createNoWeaponMessage()

        }
    }

    override fun getTargetDefense(): Int {
        return 0
    }

    override fun getTargetProtection(): Int {
        return target.character.getCalculatedTotalMagicProtection()
    }

    override fun isPhysical(): Boolean {
        return false
    }

    override fun getCriticalHitSkillId(): SkillItemId {
        return SkillItemId.WIZARD
    }

}
