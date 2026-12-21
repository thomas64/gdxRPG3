package nl.t64.cot.gamestate

import com.badlogic.gdx.Gdx


enum class Checkpoint(
    private val profileName: String,
    private val partyHistory: PartyHistory
) {

    AFTER_HONEYWOOD("aftrhwd", AfterHoneywoodPartyHistory),
    BEFORE_LASTDENN("b4lastdn", BeforeLastdennPartyHistory),
    AFTER_LASTDENN("aftrltdn", AfterLastdennPartyHistory);

    companion object {
        fun findByProfileName(profileName: String): Checkpoint? {
            return entries.find { it.profileName.equals(profileName, ignoreCase = true) }
        }
    }

    fun readWorldStateJson(): String {
        return Gdx.files.internal("configs/checkpoints/${name.lowercase()}.json").readString()
    }

    fun replayPartyHistory() {
        partyHistory.replay()
    }

}
