package nl.t64.cot.screens.world.entity

import kotlin.random.Random


enum class EntityState {
    IDLE,
    WALKING,

    IDLE_ANIMATING,
    PLAYING,
    FLYING,
    STANDING,   // no movement, but turns towards the player when talked to or bumped into.
    GUARDING,   // only for enemies. no movement, but does enter battle when within range.
    NO_BUMP,    // no movement, but turns towards the player only when talked to.
    FIXED,      // no movement and never turns towards the player, not even when talked to.
    ALIGNING,
    INVISIBLE,
    CLOSED,
    OPENED,
    CLOSING,
    CRAWLING,   // only for scheduled npc's and cutscenes.
    RUNNING;    // only for scheduled npc's and cutscenes.


    companion object {
        fun getRandomIdleOrWalking(): EntityState {
            val onlyIdleAndWalking = 2
            val randomNumber = Random.nextInt(onlyIdleAndWalking)
            return entries[randomNumber]
        }
    }

}
