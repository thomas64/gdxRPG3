package nl.t64.cot.components.party.abilities

import nl.t64.cot.Utils.gameData
import nl.t64.cot.components.battle.*
import nl.t64.cot.components.party.inventory.InventoryGroup
import nl.t64.cot.components.party.inventory.InventoryItem
import nl.t64.cot.components.party.skills.SkillItemId
import nl.t64.cot.splitIntoLines
import kotlin.math.roundToInt
import kotlin.random.Random


private const val HIT_ADVANTAGE = 10
private const val HIT_DISADVANTAGE = -10
private const val DAMAGE_ADVANTAGE_MULTIPLIER = 1.0f
private const val DAMAGE_NORMAL_MULTIPLIER = 1.0f
private const val DAMAGE_DISADVANTAGE_MULTIPLIER = 0.75f
private const val CRIT_HIT_ADVANTAGE = 25
private const val CRIT_HIT_DISADVANTAGE = -25
private const val CRIT_DAMAGE_MULTIPLIER = 1.5f

private const val MENU_LINE_WIDTH: Int = 30
private const val SP_FIELD_WIDTH: Int = 8
private const val MAXIMUM_NAME_LINE_LENGTH: Int = 16
private const val TRIM_MARGIN_PREFIX: String = "                   |"

abstract class BattleAbilityItem(
    val abilityItem: AbilityItem,
    val attacker: Participant
) {
    protected val id: AbilityItemId = abilityItem.id
    val name: String = abilityItem.name
    val ap: Int = calculateAp()
    val minimumAp: Int = if (abilityItem.ap == AP_USE_REMAINING) MINIMUM_REMAINING_AP else ap
    val sp: Int = abilityItem.sp

    protected val currentWeapon: InventoryItem? get() = attacker.character.getInventoryItem(InventoryGroup.WEAPON)

    lateinit var target: Participant

    private fun calculateAp(): Int {
        return when (abilityItem.ap) {
            AP_USE_ALL -> maxOf(attacker.currentAP, attacker.maximumAP)
            AP_USE_REMAINING -> maxOf(MINIMUM_REMAINING_AP, attacker.currentAP)
            else -> abilityItem.ap
        }
    }

    override fun toString(): String {
        if (name == "Back") return name
        val apField: String = String.format("%3d AP", ap)
        val spField: String = if (sp > 0) String.format(" | %2d SP", sp) else " ".repeat(SP_FIELD_WIDTH)
        val rightPart: String = apField + spField
        return possibleGetGrayPrefix() + name.padEnd(MENU_LINE_WIDTH - rightPart.length) + rightPart
    }

    abstract fun createCopyForPreview(): BattleAbilityItem
    abstract fun createPreviewMessage(): String
    abstract fun handleSuccess(attackData: AttackData)

    open fun handle(): List<AttackData> {
        val attackDataList = mutableListOf<AttackData>()
        handleSingleAttack(attackDataList)
        return attackDataList
    }

    protected fun handleSingleAttack(attackDataList: MutableList<AttackData>) {
        val singleAttack = AttackData()
        singleAttack.attacker = attacker.character.name
        singleAttack.target = target.character.name
        singleAttack.weaponSkill = currentWeapon?.skill
        singleAttack.ability = id

        if (isHit()) {
            handleHit(singleAttack)
        } else {
            handleFailure(singleAttack)
        }

        attackDataList.add(singleAttack)
    }

    protected open fun isHit(): Boolean {
        return calculateHitPercentage() > Random.nextInt(0, 100)
    }

    private fun handleHit(attackData: AttackData) {
        if (isBlock()) {
            handleBlock(attackData)
        } else {
            handleSuccess(attackData)
        }

        handleDurability(attackData)

        if (target.character.isDead) {
            attackData.isTargetDead = true
        }
    }

    private fun isBlock(): Boolean {
        if (!canBlock()) return false
        return getTargetDefenseWithGuard() > Random.nextInt(0, 100)
    }

    private fun canBlock(): Boolean {
        return getTargetDefense() > 0
    }

    private fun handleFailure(attackData: AttackData) {
        attackData.isMissed = true
    }

    private fun handleBlock(attackData: AttackData) {
        attackData.isBlocked = true
        val shield: InventoryItem = target.character.getInventoryItem(InventoryGroup.SHIELD)!!
        shield.durability--
        if (shield.durability <= 0) {
            attackData.targetShieldBrokeMessage = "${target.character.name} ${shield.name} broke!"
            target.character.clearInventoryItemFor(InventoryGroup.SHIELD)
        }
    }

    protected open fun handleDurability(attackData: AttackData) {
        val weapon: InventoryItem = currentWeapon!!
        weapon.durability--
        if (attacker.isHero && weapon.durability <= 0) {
            attackData.attackerWeaponBrokeMessage = "Your ${weapon.name} broke!"
            attacker.character.clearInventoryItemFor(InventoryGroup.WEAPON)
        }
    }

    fun isUsable(): Boolean {
        if (abilityItem.isPreview) return isWeaponAllowed()
        return isWeaponAllowed() && hasEnoughApSp()
    }

    fun hasEnoughApSp(): Boolean {
        return attacker.currentAP >= ap
            && attacker.character.currentSp >= sp
    }

    fun hasEnoughResources(): Boolean {
        return when (abilityItem.requiredResource) {
            ResourceType.NONE -> true
            else -> gameData.inventory.hasEnoughOfItem(abilityItem.requiredResource.id, 1)
        }
    }

    open fun isWeaponAllowed(): Boolean {
        return abilityItem.isWeaponAllowed(currentWeapon)
    }

    protected open fun getAdvantageOver(opponent: Character): WeaponAdvantage {
        return WeaponAdvantage.of(currentWeapon!!, opponent)
    }

    fun calculateHitPercentage(): Int {
        val baseHit: Float = attacker.character.getCalculatedTotalHitWithBonus() * abilityItem.hitMultiplier
        val hitWithGambler: Float = attacker.character.applyGamblerBonusTo(baseHit)
        val weaponTriangle: Int = getAdvantageBonusHit()
        return (hitWithGambler + weaponTriangle).roundToInt().coerceAtLeast(0)
    }

    protected fun calculateHitPercentageForVisual(): Int {
        val baseHit: Float = attacker.character.getCalculatedTotalHitWithBonus() * abilityItem.hitMultiplier
        val weaponTriangle: Int = getAdvantageBonusHit()
        return (baseHit + weaponTriangle).roundToInt().coerceAtLeast(0).coerceAtMost(100)
    }

    open fun calculateCriticalHitPercentage(): Int {
        val critSkill: SkillItemId = getCriticalHitSkillId()
        val attackerCriticalHitPercentage: Int = attacker.character.getCalculatedTotalSkillOf(critSkill) * 4
        val weaponCrit: Int = currentWeapon?.critHit ?: 0
        val weaponTriangle: Int = getAdvantageBonusCrit()
        val killTitleBonus: Int = getKillTitleBonusCrit()
        return (attackerCriticalHitPercentage + weaponCrit + weaponTriangle + killTitleBonus).coerceIn(0, 100)
    }

    protected open fun getCriticalHitSkillId(): SkillItemId {
        return SkillItemId.WARRIOR
    }

    protected fun calculateCriticalDamageMinusProtection(): Int {
        return calculateCriticalDamage().minusProtection()
    }

    private fun calculateCriticalDamage(): Float {
        return calculateDamage() * CRIT_DAMAGE_MULTIPLIER
    }

    protected fun calculateCriticalDamageForVisual(): Float {
        return calculateDamageForVisual() * CRIT_DAMAGE_MULTIPLIER
    }

    fun isDamageEnoughToKillTarget(): Boolean {
        return calculateDamageMinusProtection().possibleHalveByStoneskin() >= getTargetHpAlsoWithMagicShield()
    }

    open fun calculateExpectedHpChange(): Int {
        return 0
    }

    protected fun calculateDamageMinusProtection(): Int {
        return calculateDamage().minusProtection()
    }

    fun getTargetHpAlsoWithMagicShield(): Int {
        return target.character.currentHp + getTargetMagicShieldHp()
    }

    protected fun inflictDamage(damage: Int, attackData: AttackData) {
        val isHalvedByStoneskin: Boolean = isStoneskinProtectingTarget()
        val damageAfterStoneskin: Int = damage.possibleHalveByStoneskin()
        val absorbedDamage: Int = damageAfterStoneskin.coerceAtMost(getTargetMagicShieldHp())
        val remainingDamage: Int = damageAfterStoneskin - absorbedDamage

        if (isHalvedByStoneskin) target.character.bonus.stoneskinHits--
        target.character.bonus.magicShieldHp -= absorbedDamage
        target.character.takeDamage(remainingDamage)

        attackData.isHalvedByStoneskin = isHalvedByStoneskin
        attackData.absorbedDamage = absorbedDamage
        attackData.damage = remainingDamage
    }

    private fun Int.possibleHalveByStoneskin(): Int {
        return if (isStoneskinProtectingTarget()) (this / 2f).roundToInt() else this
    }

    private fun isStoneskinProtectingTarget(): Boolean {
        return isPhysical() && target.character.bonus.stoneskinHits > 0
    }

    private fun getTargetMagicShieldHp(): Int {
        return if (isPhysical()) target.character.bonus.magicShieldHp else 0
    }

    protected open fun isPhysical(): Boolean {
        return true
    }

    private fun getTargetDefenseWithGuard(): Int {
        return getTargetDefense() + target.character.bonus.defenseFromGuard
    }

    open fun getTargetDefense(): Int {
        return target.character.getCalculatedTotalDefense()
    }

    open fun getTargetProtection(): Int {
        return target.character.getCalculatedTotalProtection()
    }

    private fun calculateDamage(): Float {
        val baseDamage: Float = attacker.character.getCalculatedTotalDamage() * abilityItem.damageMultiplier
        val damageWithGambler: Float = attacker.character.applyGamblerBonusTo(baseDamage)
        return damageWithGambler * getAdvantageMultiplierDamage()
    }

    protected fun calculateDamageForVisual(): Float {
        val baseDamage: Float = attacker.character.getCalculatedTotalDamage() * abilityItem.damageMultiplier
        return baseDamage * getAdvantageMultiplierDamage()
    }

    protected fun Float.minusProtection(): Int {
        val reductionPercentage: Float = getTargetProtection().toFloat()
        val modifiedDamage: Float = this * (1f - (reductionPercentage / 100f))
        return modifiedDamage.roundToInt().coerceAtLeast(1)
    }

    protected fun createResourceCost(): String {
        val resource: ResourceType = abilityItem.requiredResource
        return "1 ${resource.title} (${createOwnedText(resource)})"
    }

    private fun createOwnedText(resource: ResourceType): String {
        val ownedText = "have ${gameData.inventory.getTotalOfItem(resource.id)}"
        return if (hasEnoughResources()) ownedText else "[FIREBRICK]$ownedText[GRAY]"
    }

    protected fun createEquipmentLines(title: String, item: InventoryItem): String {
        val nameLines: String = item.name.splitIntoLines(MAXIMUM_NAME_LINE_LENGTH)
            .joinToString(createNextLineBelow(title))
        return "$title$nameLines ${item.getDurabilityText()}"
    }

    private fun createNextLineBelow(title: String): String {
        return System.lineSeparator() + TRIM_MARGIN_PREFIX + " ".repeat(title.length)
    }

    protected fun createNoWeaponMessage(): String {
        return """
            $name

            No weapon equipped.
            ${WeaponAdvantage.DISADVANTAGE.toTextWithIcon()}
        """.trimIndent()
    }

    protected fun createEffectiveMessage(): String {
        return getAdvantageOver(target.character).toTextWithIcon() + System.lineSeparator() + TRIM_MARGIN_PREFIX
    }

    protected fun getMultiplierForVisual(multiplier: Float): String {
        val formatted: String = when {
            multiplier % 1 == 0f -> String.format("%.1f", multiplier)       // hele getallen -> 1 decimaal
            multiplier * 10 % 1 == 0f -> String.format("%.1f", multiplier)  // één decimaal  -> 1 decimaal
            else -> String.format("%.3f", multiplier)                       // rest          -> 3 decimalen
        }
        val parts = formatted.split(".")
        return "${String.format("%3s", "x " + parts[0])}.${parts.getOrNull(1) ?: "0"}"
    }

    protected fun getGamblerBonusForVisual(): Int {
        return attacker.character.getCalculatedTotalSkillOf(SkillItemId.GAMBLER)
            .takeIf { it > 0 }
            ?.let { it * 5 }
            ?: 0
    }

    protected fun getAdvantageMultiplierDamageForVisual(): String {
        return getMultiplierForVisual(getAdvantageMultiplierDamage())
    }

    private fun possibleGetGrayPrefix(): String {
        return if (isUsable()) "" else "[GRAY]"
    }

    protected fun getAdvantageBonusHit(): Int {
        return when {
            hasWeaponTriangleAdvantage() -> HIT_ADVANTAGE
            hasWeaponTriangleDisadvantage() -> HIT_DISADVANTAGE
            else -> 0
        }
    }

    private fun getAdvantageBonusCrit(): Int {
        return when {
            hasWeaponTriangleAdvantage() -> CRIT_HIT_ADVANTAGE
            hasWeaponTriangleDisadvantage() -> CRIT_HIT_DISADVANTAGE
            else -> 0
        }
    }

    private fun getKillTitleBonusCrit(): Int {
        if (!attacker.isHero || target.isHero) return 0
        val enemy: EnemyItem = target.character as EnemyItem
        return gameData.kills.getCritBonusAgainst(EnemyDatabase.getFamilyOf(enemy))
    }

    private fun getAdvantageMultiplierDamage(): Float {
        return when {
            hasWeaponTriangleAdvantage() -> DAMAGE_ADVANTAGE_MULTIPLIER
            hasWeaponTriangleDisadvantage() -> DAMAGE_DISADVANTAGE_MULTIPLIER
            else -> DAMAGE_NORMAL_MULTIPLIER
        }
    }

    protected fun hasWeaponTriangleAdvantage(): Boolean {
        return getAdvantageOver(target.character) == WeaponAdvantage.ADVANTAGE
    }

    protected fun hasWeaponTriangleDisadvantage(): Boolean {
        return getAdvantageOver(target.character) == WeaponAdvantage.DISADVANTAGE
    }

}
