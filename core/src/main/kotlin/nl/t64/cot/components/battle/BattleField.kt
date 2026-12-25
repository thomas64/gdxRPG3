package nl.t64.cot.components.battle

import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import kotlin.math.abs


class BattleField(
    participants: List<Participant>,
    private val currentParticipant: () -> Participant
) {

    private val grid: BattleGrid = BattleGrid(participants)
    private val enemyAi: EnemyAi = EnemyAi(grid, currentParticipant)

    val heroSpaces: MutableList<Participant?> get() = grid.heroSpaces
    val enemySpaces: MutableList<Participant?> get() = grid.enemySpaces
    val startingSpace: Int get() = grid.startingSpace

    fun resetStartingSpace() {
        grid.resetStartingSpace()
    }

    fun setStartingSpace() {
        grid.setStartingSpace(getSpaceIndexOfCurrentParticipant())
    }

    fun cancelMovement() {
        if (grid.startingSpace == -1) return
        grid.moveHeroToSpace(currentParticipant.invoke(), grid.startingSpace)
    }

    // Heroes that are locked in battle can't swap, neither the acting hero nor the ally.
    fun getSwappableAlliesOfActingHero(): List<Participant> {
        if (currentParticipant.invoke().isLockedInBattle()) return emptyList()
        return getTargetableAlliesNextToActingHero().filterNot { it.isLockedInBattle() }
    }

    fun swapActingHeroWith(ally: Participant) {
        grid.swapHeroes(currentParticipant.invoke(), ally)
    }

    fun removeFledHero(hero: Participant) {
        grid.removeFledHero(hero)
    }

    fun removeDeadParticipants() {
        grid.removeDeadParticipants()
    }

    fun createEnemyCountMap(): Map<String, Int> {
        return enemySpaces.filterNotNull()
            .groupingBy { it.character.id }
            .eachCount()
    }

    fun isParticipantNextToOpponent(participant: Participant): Boolean {
        val spaceIndex: Int = grid.getSpaceIndexOf(participant)
        return if (participant.isHero) {
            grid.isHeroSpaceNextToEnemy(spaceIndex)
        } else {
            grid.isEnemySpaceNextToHero(spaceIndex)
        }
    }

    fun moveHeroRight() {
        moveHeroRightWithin(getModifiedApForHero())
    }

    fun moveHeroLeft() {
        moveHeroLeftWithin(getModifiedApForHero())
    }

    fun moveHeroRightWithStealth() {
        moveHeroRightWithin(getFreeStealthStepsForHero())
    }

    fun moveHeroLeftWithStealth() {
        moveHeroLeftWithin(getFreeStealthStepsForHero())
    }

    fun getModifiedApForHero(): Int {
        return currentParticipant.invoke().currentAP - getPenaltyApForHero()
    }

    fun getPenaltyApForHero(): Int {
        return if (isHeroStartingSpaceNextToEnemy()) currentParticipant.invoke().getPenaltyAp() else 0
    }

    fun getFreeStealthStepsForHero(): Int {
        return currentParticipant.invoke().getFreeStealthSteps()
    }

    fun getSpaceIndexOfCurrentParticipant(): Int {
        return grid.getSpaceIndexOf(currentParticipant.invoke())
    }

    fun getTargetableAlliesNextToActingHero(): List<Participant> {
        return heroSpaces.filterNotNull()
            .filter { it != currentParticipant.invoke() }
            .filter { isActingHeroNextToAlly(it) }
    }

    fun getTargetableEnemiesForActingHero(): List<Participant> {
        return enemySpaces.filterNotNull()
            .filter { it.isEnemyInRangeOfActingHero() }
    }

    fun getTargetableEnemiesInRangeOfActingHero(maxRange: Int): List<Participant> {
        val range: List<Int> = getRangeOfActingHero(maxRange)
        return enemySpaces.filterNotNull()
            .filter { enemySpaces.indexOf(it) in range }
    }

    fun getTargetableAlliesInRangeOfActingHero(range: Int): List<Participant> {
        val casterIndex: Int = getSpaceIndexOfCurrentParticipant()
        return heroSpaces.filterNotNull()
            .filter { it != currentParticipant.invoke() }
            .filter { abs(heroSpaces.indexOf(it) - casterIndex) <= range }
    }

    fun getWeaponRangeOfActingHero(): List<Int> {
        val ranges: List<Int> = currentParticipant.invoke().getWeaponRanges()
        return grid.getRange(getSpaceIndexOfCurrentParticipant(), 0, -1, ranges)
    }

    fun getRangeOfActingHero(maxRange: Int): List<Int> {
        return grid.getRange(getSpaceIndexOfCurrentParticipant(), 0, -1, (1..maxRange).toList())
    }

    fun getWeaponRangeOfActingEnemy(): List<Int> {
        return enemyAi.getWeaponRange()
    }

    fun possibleSwitchWeaponOfActingEnemy() {
        enemyAi.possibleSwitchWeapon()
    }

    fun possibleGetHeroTargetAndMoveEnemy(): Participant? {
        return enemyAi.possibleGetHeroTargetAndMove()
    }

    private fun moveHeroRightWithin(range: Int) {
        val currentIndex: Int = getSpaceIndexOfCurrentParticipant()
        val upperBound: Int = minOf(startingSpace + 1 + range, BATTLE_FIELD_SIZE)
        val allSpacesFromHere: IntProgression = currentIndex + 1 until upperBound
        moveHero(allSpacesFromHere)
    }

    private fun moveHeroLeftWithin(range: Int) {
        val currentIndex: Int = getSpaceIndexOfCurrentParticipant()
        val lowerBound: Int = maxOf(startingSpace - range, 0)
        val allSpacesFromHere: IntProgression = currentIndex - 1 downTo lowerBound
        moveHero(allSpacesFromHere)
    }

    private fun moveHero(allSpacesInTheChosenDirection: IntProgression) {
        val freeSpace: Int? = allSpacesInTheChosenDirection.firstOrNull { heroSpaces[it] == null }
        if (freeSpace != null) {
            grid.moveHeroToSpace(currentParticipant.invoke(), freeSpace)
            playSe(AudioEvent.SE_MENU_CURSOR)
        } else {
            playSe(AudioEvent.SE_MENU_ERROR)
        }
    }

    private fun isHeroStartingSpaceNextToEnemy(): Boolean {
        val actingHeroIndex: Int = getSpaceIndexOfCurrentParticipant()
        val effectiveStartingSpace: Int = grid.getEffectiveStartingSpace(actingHeroIndex)
        return grid.isHeroSpaceNextToEnemy(effectiveStartingSpace)
    }

    private fun isActingHeroNextToAlly(ally: Participant): Boolean {
        val actingHeroIndex: Int = getSpaceIndexOfCurrentParticipant()
        val allyIndex: Int = grid.getSpaceIndexOf(ally)
        return actingHeroIndex - 1 == allyIndex || actingHeroIndex + 1 == allyIndex
    }

    private fun Participant.isLockedInBattle(): Boolean {
        return isParticipantNextToOpponent(this)
    }

    private fun Participant.isEnemyInRangeOfActingHero(): Boolean {
        val enemySpace: Int = enemySpaces.indexOf(this)
        val range: List<Int> = getWeaponRangeOfActingHero()
        return enemySpace in range
    }

}
