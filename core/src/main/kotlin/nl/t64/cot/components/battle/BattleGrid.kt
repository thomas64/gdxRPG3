package nl.t64.cot.components.battle

import nl.t64.cot.components.party.skills.SkillItemId
import kotlin.math.sign


const val BATTLE_FIELD_SIZE = 20
private const val STEALTH_RANDOMIZER = 10.0

class BattleGrid(participants: List<Participant>) {

    val heroSpaces: MutableList<Participant?> = MutableList(BATTLE_FIELD_SIZE) { null }
    val enemySpaces: MutableList<Participant?> = MutableList(BATTLE_FIELD_SIZE) { null }
    var startingSpace: Int = -1; private set
    private var heroSpacesAtStart: List<Participant?> = emptyList()

    init {
        val heroParticipants: List<Participant> = participants.filter { it.isHero }
        val enemyParticipants: List<Participant> = participants.filterNot { it.isHero }

        val heroesFromLeftToRight: List<Participant> = heroParticipants
            .sortedByDescending { it.getRandomizedStealth() }
        val enemiesFromLeftToRight: List<Participant> = enemyParticipants
            .sortedBy { it.getRandomizedStealth() }

        val heroIndices: List<Int> = (0 until 12).shuffled().take(heroesFromLeftToRight.size).sorted()
        val enemyIndices: List<Int> = (8 until BATTLE_FIELD_SIZE).shuffled().take(enemiesFromLeftToRight.size).sorted()

        heroesFromLeftToRight.forEachIndexed { index, participant -> heroSpaces[heroIndices[index]] = participant }
        enemiesFromLeftToRight.forEachIndexed { index, participant -> enemySpaces[enemyIndices[index]] = participant }
    }

    fun resetStartingSpace() {
        startingSpace = -1
    }

    fun setStartingSpace(index: Int) {
        startingSpace = index
        heroSpacesAtStart = heroSpaces.toList()
    }

    fun restoreHeroSpacesAtStart() {
        heroSpacesAtStart.forEachIndexed { index, participant -> heroSpaces[index] = participant }
    }

    fun getHeroesMovedSinceStart(): List<Participant> {
        return heroSpaces.filterIndexed { index, hero -> hero != heroSpacesAtStart[index] }.filterNotNull()
    }

    fun getEffectiveStartingSpace(currentIndex: Int): Int {
        return if (startingSpace == -1) currentIndex else startingSpace
    }

    fun getSpaceIndexOf(participant: Participant): Int {
        return heroSpaces.indexOf(participant)
            .takeUnless { it == -1 }
            ?: enemySpaces.indexOf(participant)
    }

    fun isEnemySpaceNextToHero(spaceIndex: Int): Boolean {
        return heroSpaces[spaceIndex] != null
            || (spaceIndex < BATTLE_FIELD_SIZE - 1 && heroSpaces[spaceIndex + 1] != null)
    }

    fun isHeroSpaceNextToEnemy(spaceIndex: Int): Boolean {
        return (spaceIndex > 0 && enemySpaces[spaceIndex - 1] != null)
            || enemySpaces[spaceIndex] != null
    }

    fun getRange(fromIndex: Int, offsetLeft: Int, offSetRight: Int, ranges: List<Int>): List<Int> {
        return ranges
            .map { listOf(fromIndex - it + offsetLeft, fromIndex + it + offSetRight) }
            .flatten()
            .filter { it in 0 until BATTLE_FIELD_SIZE }
            .distinct()
    }

    fun moveHeroToSpace(hero: Participant, newSpace: Int) {
        val oldSpace: Int = heroSpaces.indexOf(hero)
        heroSpaces[oldSpace] = null
        placeHeroAndShiftAllies(hero, newSpace, shiftDirection = (oldSpace - newSpace).sign)
    }

    fun moveEnemyToSpace(enemy: Participant, newSpace: Int) {
        enemySpaces[enemySpaces.indexOf(enemy)] = null
        enemySpaces[newSpace] = enemy
    }

    fun removeFledHero(hero: Participant) {
        heroSpaces[heroSpaces.indexOf(hero)] = null
    }

    fun removeDeadParticipants() {
        heroSpaces.removeDeadParticipants()
        enemySpaces.removeDeadParticipants()
    }

    private fun placeHeroAndShiftAllies(hero: Participant, space: Int, shiftDirection: Int) {
        val ally: Participant? = heroSpaces[space]
        heroSpaces[space] = hero
        if (ally != null) {
            placeHeroAndShiftAllies(ally, space + shiftDirection, shiftDirection)
        }
    }

    private fun Participant.getRandomizedStealth(): Double {
        return this.character.getCalculatedTotalSkillOf(SkillItemId.STEALTH) + (Math.random() * STEALTH_RANDOMIZER)
    }

    private fun MutableList<Participant?>.removeDeadParticipants() {
        this.forEachIndexed { index, participant ->
            if (participant?.character?.isAlive == false) {
                this[index] = null
            }
        }
    }

}
