package nl.t64.cot.components.battle

import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import kotlin.math.abs
import kotlin.math.sign


class BattleField(
    participants: List<Participant>,
    private val currentParticipant: () -> Participant
) {

    private val grid: BattleGrid = BattleGrid(participants)
    private val enemyAi: EnemyAi = EnemyAi(grid, currentParticipant)

    val heroSpaces: MutableList<Participant?> get() = grid.heroSpaces
    val enemySpaces: MutableList<Participant?> get() = grid.enemySpaces
    val startingSpace: Int get() = grid.startingSpace
    var swappableSpaces: List<Int> = emptyList(); private set

    fun resetStartingSpace() {
        grid.resetStartingSpace()
    }

    fun setStartingSpace() {
        grid.setStartingSpace(getSpaceIndexOfCurrentParticipant())
        swappableSpaces = heroSpaces.indices.filter { !isFreeToMoveTo(it) && canSwapAt(it) }
    }

    fun cancelMovement() {
        if (grid.startingSpace == -1) return
        grid.restoreHeroSpacesAtStart()
    }

    fun getShiftedAllies(): List<Participant> {
        return grid.getHeroesMovedSinceStart().filter { it != currentParticipant.invoke() }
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
        moveHeroRightWithin(getModifiedApForHero(), ::isFreeOrSwappable)
    }

    fun moveHeroLeft() {
        moveHeroLeftWithin(getModifiedApForHero(), ::isFreeOrSwappable)
    }

    fun moveHeroRightWithStealth() {
        moveHeroRightWithin(getFreeStealthStepsForHero(), ::isFreeToMoveTo)
    }

    fun moveHeroLeftWithStealth() {
        moveHeroLeftWithin(getFreeStealthStepsForHero(), ::isFreeToMoveTo)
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

    private fun moveHeroRightWithin(range: Int, canStopAt: (Int) -> Boolean) {
        val currentIndex: Int = getSpaceIndexOfCurrentParticipant()
        val upperBound: Int = minOf(startingSpace + 1 + range, BATTLE_FIELD_SIZE)
        val allSpacesFromHere: IntProgression = currentIndex + 1 until upperBound
        moveHero(allSpacesFromHere, canStopAt)
    }

    private fun moveHeroLeftWithin(range: Int, canStopAt: (Int) -> Boolean) {
        val currentIndex: Int = getSpaceIndexOfCurrentParticipant()
        val lowerBound: Int = maxOf(startingSpace - range, 0)
        val allSpacesFromHere: IntProgression = currentIndex - 1 downTo lowerBound
        moveHero(allSpacesFromHere, canStopAt)
    }

    private fun moveHero(allSpacesInTheChosenDirection: IntProgression, canStopAt: (Int) -> Boolean) {
        val currentSpace: Int = getSpaceIndexOfCurrentParticipant()
        cancelMovement()
        val newSpace: Int? = allSpacesInTheChosenDirection.firstOrNull { canStopAt.invoke(it) }
        grid.moveHeroToSpace(currentParticipant.invoke(), newSpace ?: currentSpace)
        playSe(if (newSpace != null) AudioEvent.SE_MENU_CURSOR else AudioEvent.SE_MENU_ERROR)
    }

    private fun isFreeOrSwappable(space: Int): Boolean {
        return isFreeToMoveTo(space) || space in swappableSpaces
    }

    private fun canSwapAt(space: Int): Boolean {
        val directionToStart: Int = (startingSpace - space).sign
        val spacesTowardsStart: Sequence<Int> = generateSequence(space) { it + directionToStart }
        val alliesToShift: List<Participant> = spacesTowardsStart
            .takeWhile { !isFreeToMoveTo(it) }
            .map { heroSpaces[it]!! }
            .toList()
        val spaceBeforeAllies: Int = spacesTowardsStart.first { isFreeToMoveTo(it) }
        return !grid.isHeroSpaceNextToEnemy(spaceBeforeAllies)
            && alliesToShift.all { !it.isLockedInBattle() && it.projectedAP >= SWAP_AP }
    }

    private fun isFreeToMoveTo(space: Int): Boolean {
        return heroSpaces[space] == null || space == startingSpace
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
