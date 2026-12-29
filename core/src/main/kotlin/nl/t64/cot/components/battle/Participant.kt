package nl.t64.cot.components.battle

import nl.t64.cot.Utils.gameData
import nl.t64.cot.Utils.preferenceManager
import nl.t64.cot.components.party.HeroItem
import nl.t64.cot.components.party.abilities.*
import nl.t64.cot.components.party.inventory.InventoryGroup
import nl.t64.cot.components.party.inventory.InventoryItem
import nl.t64.cot.components.party.skills.SkillItemId
import nl.t64.cot.components.party.stats.StatItemId
import nl.t64.cot.screens.battle.BattleUtils
import kotlin.random.Random


internal const val BASE_TURN_COUNTER_GAIN: Int = 10
private const val PENALTY_AP: Int = 4
private const val BASE_PUSH_ON_SP: Int = 10
private const val PUSH_ON_SP_INCREASE: Int = 5
private const val MINIMUM_AP_WHEN_DROWSY: Int = 2

class Participant(
    val character: Character
) {
    val isHero: Boolean get() = character is HeroItem
    val turnCounterGain: Int get() = BASE_TURN_COUNTER_GAIN + character.getCalculatedTotalStatOf(StatItemId.SPEED)

    val maximumAP: Int get() = character.getCalculatedActionPoints()
    var currentAP: Int = maximumAP; set(value) { field = value.coerceAtMost(AP_CAP) }
    var staggerChance: Float = 65f
    var fleeChance: Int = 50

    val maxCarryOverAp: Int get() = character.getCalculatedTotalStatOf(StatItemId.STAMINA) / 10    // min: 0, max: 4
    private var carryOverAp: Int = 0
    private var isDelayingTurn: Boolean = false
    private var apDebt: Int = 0
    val hasApDebt: Boolean get() = apDebt > 0
    val projectedAP: Int get() = if (isDelayingTurn || isPerforming) currentAP else calculateFreshAp()

    var performingType: AbilityItemId? = null
    val isPerforming: Boolean get() = performingType != null
    private var resistanceToDrowsiness: Int = rollResistanceToDrowsiness()
    val isDrowsy: Boolean
        get() = character.bonus.drowsyChanceFromTroubadour > resistanceToDrowsiness
            && calculateFreshApWhenAwake() > MINIMUM_AP_WHEN_DROWSY
    var hasFailedToFlee: Boolean = false
    val isGuarding: Boolean get() = character.bonus.defenseFromGuard > 0
    private var timesPushedOn: Int = 0
    val pushOnSp: Int get() = BASE_PUSH_ON_SP + (timesPushedOn * PUSH_ON_SP_INCREASE)

    private val stealth: Int get() = character.getCalculatedTotalSkillOf(SkillItemId.STEALTH)


    fun startTurn() {
        character.bonus.defenseFromGuard = 0
        possibleRefreshActionPoints()
    }

    fun finishTurn() {
        carryOverAp = calculateCarryOverAp()
        hasFailedToFlee = false
        resistanceToDrowsiness = rollResistanceToDrowsiness()
        timesPushedOn = 0
    }

    fun registerPushOn() {
        timesPushedOn++
    }

    fun calculateCarryOverAp(): Int {
        val roomUntilCap: Int = AP_CAP - maximumAP
        return currentAP.coerceAtMost(maxCarryOverAp).coerceAtMost(roomUntilCap)
    }

    fun markAsDelaying() {
        isDelayingTurn = true
    }

    // taken from the AP the hero will act with, e.g. when swapped by an ally or after drinking adrenaline.
    fun payApLater(amount: Int) {
        if (isDelayingTurn) {
            currentAP = (currentAP - amount).coerceAtLeast(0)
        } else {
            apDebt += amount
        }
    }

    fun loseCarryOverAp() {
        carryOverAp = 0
    }

    fun getPriorityFor(currentEnemy: Participant, isEnemyNextToHero: Boolean, apLeftForAttacking: Int?): Float {
        // todo, weaker character types? weapon types, or bow and throw?

        val attackSkill: SkillItemId = currentEnemy.getCurrentWeapon()!!.skill!!
        val targetSkill: SkillItemId? = getCurrentWeapon()?.skill
        val enemyAbility: BattleAbilityItem = currentEnemy.getPreferredAttackAbility()
        enemyAbility.target = this

        val nextToTargetScore: Int = if (isEnemyNextToHero) -8 else 0
        val killableScore: Int = if (isKillableBy(currentEnemy, apLeftForAttacking)) -10 else 0
        val attackerHasAdvantageScore: Int = if (attackSkill.hasAdvantageOver(targetSkill)) -4 else 0
        val attackerHasDisadvantageScore: Int = if (attackSkill.hasDisadvantageFrom(targetSkill)) 4 else 0
        val stealthScore: Float = if (isEnemyNextToHero) stealth * 0.5f else stealth * 1.25f
        val lowHpScore: Float = enemyAbility.getTargetHpAlsoWithMagicShield() / 25f
        val protectionScore: Float = enemyAbility.getTargetProtection() / 8f
        val defenseScore: Float = enemyAbility.getTargetDefense() / 8f
        val totalScore: Float =
            stealthScore +
                lowHpScore +
                protectionScore +
                defenseScore +
                attackerHasAdvantageScore +
                attackerHasDisadvantageScore +
                nextToTargetScore +
                killableScore

        if (preferenceManager.isDebugModeOn) {
            println("${character.name} " +
                        "nextToTarget: $nextToTargetScore, " +
                        "killable: $killableScore, " +
                        "attackerHasAdvantage: $attackerHasAdvantageScore, " +
                        "attackerHasDisadvantage: $attackerHasDisadvantageScore, " +
                        "stealth: $stealthScore, " +
                        "lowHp: $lowHpScore, " +
                        "protection: $protectionScore, " +
                        "defense: $defenseScore = " +
                        "total: $totalScore")
        }
        return totalScore
    }

    private fun isKillableBy(currentEnemy: Participant, apLeftForAttacking: Int?): Boolean {
        val availableAp: Int = apLeftForAttacking ?: return false
        val ability: BattleAbilityItem = currentEnemy.getAffordableAttackAbility(availableAp) ?: return false
        ability.target = this
        return ability.isDamageEnoughToKillTarget()
    }

    fun getFreeStealthSteps(): Int {
        return stealth
    }

    fun getPenaltyAp(): Int {
        return (PENALTY_AP - (stealth / 3f)).toInt().coerceAtLeast(0)
    }

    fun hasRangedWeapon(): Boolean {
        val currentRanges: List<Int> = getWeaponRanges()
        if (currentRanges.isEmpty()) return false
        return currentRanges.contains(1).not()
    }

    fun getWeaponRanges(): List<Int> {
        return getCurrentWeapon()?.getWeaponRange().orEmpty()
    }

    fun getStashedWeaponRanges(): List<Int> {
        val enemy = character as EnemyItem
        return enemy.stashedWeapon?.getWeaponRange().orEmpty()
    }

    fun getCheapestAbilityAp(): Int {
        return getUsableBattleAbilities().minOf { it.ap }
    }

    fun getPreferredAttackAbility(): BattleAbilityItem {
        return getAffordableAttackAbility(currentAP) ?: getUsableBattleAbilities().first()
    }

    private fun getAffordableAttackAbility(availableAp: Int): BattleAbilityItem? {
        return getUsableBattleAbilities()
            .filter { it.ap <= availableAp }
            .maxByOrNull { it.ap }
    }

    fun getUsableBattleAbilities(): List<BattleAbilityItem> {
        return getBattleAbilities().filter { it.isWeaponAllowed() }
    }

    fun getBattleAbilities(): List<BattleAbilityItem> {
        return character.getAllAbilities().map { createBattleAbilityItemFrom(it) }
    }

    fun canSwitchWeapon(): Boolean {
        val enemy = character as EnemyItem
        return enemy.stashedWeapon != null && currentAP >= SWITCH_WEAPON_AP
    }

    fun switchWeapon() {
        val enemy = character as EnemyItem
        enemy.swapToStashedWeapon()
        currentAP -= SWITCH_WEAPON_AP
        BattleUtils.reapplyEffectsOfPerformance()
    }

    fun getCurrentWeapon(): InventoryItem? {
        return character.getInventoryItem(InventoryGroup.WEAPON)
    }

    fun resetAllTemporaryBattleEffects() {
        character.bonus.reset()
        dequipDisallowedWeapon()
        stopPerforming()
    }

    fun startPerforming(abilityItemId: AbilityItemId) {
        performingType = abilityItemId
        currentAP = 0
    }

    fun stopPerforming() {
        performingType = null
    }

    private fun possibleRefreshActionPoints() {
        if (isDelayingTurn) {
            isDelayingTurn = false
            return
        }

        currentAP = calculateFreshAp()
        apDebt = 0
    }

    private fun calculateFreshAp(): Int {
        val apWhenAwake: Int = calculateFreshApWhenAwake()
        return if (isDrowsy) apWhenAwake - 1 else apWhenAwake
    }

    private fun calculateFreshApWhenAwake(): Int {
        return (maximumAP + carryOverAp - apDebt).coerceIn(0, AP_CAP)
    }

    private fun rollResistanceToDrowsiness(): Int {
        return Random.nextInt(0, 100)
    }

    // todo, this crashes when the inventory is full: autoSetItem() finds no empty slot for the weapon.
    //  possible solutions: keep the weapon equipped, or drop it on the map as a sparkle after the battle.
    private fun dequipDisallowedWeapon() {
        val hero = character as HeroItem
        hero.getInventoryItem(InventoryGroup.WEAPON)?.let { weapon ->
            hero.createMessageIfHeroHasNotEnoughFor(weapon)?.let { _ ->
                hero.clearInventoryItemFor(InventoryGroup.WEAPON)
                gameData.inventory.autoSetItem(weapon)
            }
        }
    }

    private fun createBattleAbilityItemFrom(abilityItem: AbilityItem): BattleAbilityItem {
        return when (abilityItem.id) {
            AbilityItemId.STRIKE_2E,
            AbilityItemId.BITE_3,
            AbilityItemId.BITE_4,
            AbilityItemId.BODY_SLAM_2,
            AbilityItemId.SCRATCH_2 -> Strike(abilityItem, this)
            AbilityItemId.STRIKE_2,
            AbilityItemId.STRIKE_3,
            AbilityItemId.STRIKE_3F,
            AbilityItemId.STRIKE_4 -> Strike(abilityItem, this)
            AbilityItemId.STAGGER -> Stagger(abilityItem, this)
            AbilityItemId.SNIPER_ARROW -> Strike(abilityItem, this)
            AbilityItemId.BRUTE_FORCE -> Strike(abilityItem, this)
            AbilityItemId.SHIELD_BASH -> ShieldBash(abilityItem, this)
            AbilityItemId.DOUBLE_THROW -> DoubleThrow(abilityItem, this)
            AbilityItemId.GHOST_TOUCH -> TODO()
            AbilityItemId.BACKSTAB -> TODO()

            AbilityItemId.GUARD -> Guard(abilityItem, this)
            AbilityItemId.LAY_ON_HANDS -> LayOnHands(abilityItem, this)
            AbilityItemId.HEAL_WITH_HERBS -> HealWithHerbs(abilityItem, this)
            AbilityItemId.PERFORM_BEAUTY -> PerformBeauty(abilityItem, this)
            AbilityItemId.PERFORM_CHAOS -> PerformChaos(abilityItem, this)
            AbilityItemId.LULLABY -> Lullaby(abilityItem, this)

            AbilityItemId.FIRE,
            AbilityItemId.ELFIRE,
            AbilityItemId.ARCFIRE,
            AbilityItemId.REXFIRE,
            AbilityItemId.WIND,
            AbilityItemId.ELWIND,
            AbilityItemId.ARCWIND,
            AbilityItemId.REXWIND,
            AbilityItemId.THUNDER,
            AbilityItemId.ELTHUNDER,
            AbilityItemId.ARCTHUNDER,
            AbilityItemId.REXTHUNDER -> ElementalAttack(abilityItem, this)
            AbilityItemId.MAGIC_SHIELD -> MagicShield(abilityItem, this)
            AbilityItemId.TELEPORTATION -> TODO()
            AbilityItemId.BRILLIANCE -> Brilliance(abilityItem, this)
            AbilityItemId.STUPIDITY -> Stupidity(abilityItem, this)
            AbilityItemId.FINESSE -> Finesse(abilityItem, this)
            AbilityItemId.CLUMSINESS -> Clumsiness(abilityItem, this)
            AbilityItemId.MIGHT -> Might(abilityItem, this)
            AbilityItemId.DEBILITATION -> Debilitation(abilityItem, this)
            AbilityItemId.HASTE -> Haste(abilityItem, this)
            AbilityItemId.SLUGGISHNESS -> Sluggishness(abilityItem, this)
            AbilityItemId.RESISTANCE -> Resistance(abilityItem, this)
        }
    }

}
