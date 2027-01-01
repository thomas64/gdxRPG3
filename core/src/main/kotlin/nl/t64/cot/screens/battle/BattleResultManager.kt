package nl.t64.cot.screens.battle

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.actions.Actions
import nl.t64.cot.Utils
import nl.t64.cot.Utils.gameData
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playBgm
import nl.t64.cot.audio.stopAllBgm
import nl.t64.cot.components.battle.EnemyContainer
import nl.t64.cot.components.battle.TurnManager
import nl.t64.cot.components.kill.KillTitle
import nl.t64.cot.components.loot.Loot
import nl.t64.cot.constants.Constant
import nl.t64.cot.screens.dialog.MessageDialog


class BattleResultManager(
    private val stage: Stage,
    private val battleObserver: BattleSubject,
    private val battleId: String,
    private val enemies: EnemyContainer,
    private val turnManager: TurnManager,
    private val battleState: BattleState
) {

    fun winBattle() {
        stage.addAction(Actions.sequence(
            Actions.run { battleState.isBgmFading = true },
            Actions.delay(Constant.FADE_DURATION),
            Actions.run { battleState.isBgmFading = false },
            Actions.run { stopAllBgm() },
            Actions.run { playBgm(AudioEvent.BGM_WIN_BATTLE, false) },
            Actions.run {
                gameData.battles.setBattleWon(battleId)

                val titlesEarnedBefore: List<KillTitle> = gameData.kills.getEarnedTitles()
                registerDefeatedEnemies()
                val newlyEarnedTitles: List<KillTitle> = gameData.kills.getEarnedTitles() - titlesEarnedBefore.toSet()

                val totalXpWon: Int = enemies.getTotalXp()
                turnManager.getHeroesStillFighting().forEach { it.gainXp(totalXpWon) }

                val messageDialog = MessageDialog(createWinMessage(totalXpWon, newlyEarnedTitles))
                messageDialog.setActionAfterHide { battleWonExitScreen() }
                messageDialog.show(stage, AudioEvent.SE_CONVERSATION_NEXT)
            }
        ))
    }

    private fun createWinMessage(totalXpWon: Int, newlyEarnedTitles: List<KillTitle>): String {
        return createXpMessage(totalXpWon) + createNewTitlesMessage(newlyEarnedTitles)
    }

    private fun createXpMessage(totalXpWon: Int): String {
        return if (turnManager.getHeroesStillFighting().size == 1) {
            val heroName = turnManager.getHeroesStillFighting().first().name
            """
            The enemy is defeated!
            $heroName gained [FOREST]$totalXpWon XP[BLACK].""".trimIndent()
        } else if (turnManager.fledParticipants.isEmpty()) {
            """
            The enemy is defeated!
            Every party member gained [FOREST]$totalXpWon XP[BLACK].""".trimIndent()
        } else {
            """
            The enemy is defeated!
            Every remaining party member gained [FOREST]$totalXpWon XP[BLACK].""".trimIndent()
        }
    }

    private fun createNewTitlesMessage(newlyEarnedTitles: List<KillTitle>): String {
        if (newlyEarnedTitles.isEmpty()) return ""
        return newlyEarnedTitles.joinToString(separator = System.lineSeparator(),
                                              prefix = System.lineSeparator().repeat(2),
                                              transform = { "New title: [MAROON]${it.title}[BLACK]!" })
    }

    private fun battleWonExitScreen() {
        gameData.clock.takeUpToHalfHour()
        val spoils: Loot = enemies.getSpoils()
        exitScreen(shouldBgmFadeOut = spoils.isEmpty()) { battleObserver.notifyBattleWon(battleId, spoils) }
    }

    fun battleFledExitScreen() {
        registerDefeatedEnemies()
        gameData.clock.takeUpToQuarterHour()
        exitScreen { battleObserver.notifyBattleFled() }
    }

    fun gameOver() {
        stage.addAction(Actions.sequence(
            Actions.run { battleState.isBgmFading = true },
            Actions.delay(Constant.FADE_DURATION),
            Actions.run { battleState.isBgmFading = false },
            Actions.run { stopAllBgm() },
            Actions.run { playBgm(AudioEvent.BGM_LOSE_BATTLE, false) },
            Actions.run {
                val messageDialog = MessageDialog(createDeathMessage())
                messageDialog.setActionAfterHide { gameOverExitScreen() }
                messageDialog.show(stage, AudioEvent.SE_CONVERSATION_NEXT)
            }
        ))
    }

    private fun createDeathMessage(): String {
        val currentCycle = gameData.numberOfCycles
        val isFacingArdorOrOrcGenerals = enemies.getAll().all { it.id in listOf("orc_general", "ardor") }
        val isFightingForLuanaBody = battleId == "luana_body"

        return when {

            currentCycle in 1..3 && isFacingArdorOrOrcGenerals -> """
                Mozes is knocked down.

                The fight is over.""".trimIndent()

            currentCycle in 2..3 && isFightingForLuanaBody ->
                "Mozes took a fatal blow."

            else -> """
                Mozes took a fatal blow.

                Game Over.""".trimIndent()
        }
    }

    private fun gameOverExitScreen() {
        registerDefeatedEnemies()
        exitScreen { battleObserver.notifyBattleLost(battleId) }
    }

    private fun exitScreen(shouldBgmFadeOut: Boolean = true, actionAfterExit: () -> Unit) {
        stage.addAction(Actions.sequence(
            Actions.run {
                Gdx.input.inputProcessor = null
                Utils.setGamepadInputProcessor(null)
            },
            Actions.run { startPossibleBgmFade(shouldBgmFadeOut) },
            Actions.fadeOut(Constant.FADE_DURATION),
            Actions.run { endPossibleBgmFade(shouldBgmFadeOut) },
            Actions.run { actionAfterExit.invoke() }
        ))
    }

    private fun registerDefeatedEnemies() {
        gameData.kills.registerDefeated(enemies.getAll())
    }

    private fun startPossibleBgmFade(shouldBgmFadeOut: Boolean) {
        if (shouldBgmFadeOut) {
            battleState.isBgmFading = true
        }
    }

    private fun endPossibleBgmFade(shouldBgmFadeOut: Boolean) {
        if (shouldBgmFadeOut) {
            battleState.isBgmFading = false
            stopAllBgm()
        }
    }

}
