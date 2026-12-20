package nl.t64.cot.audio

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.audio.Music
import com.badlogic.gdx.audio.Sound
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.utils.TimeUtils
import nl.t64.cot.Utils.mapManager
import nl.t64.cot.Utils.preferenceManager
import nl.t64.cot.Utils.resourceManager
import nl.t64.cot.constants.Constant
import java.util.*
import kotlin.concurrent.thread
import kotlin.math.max
import kotlin.math.min


private const val BGS_FADE_IN_DURATION = 3f

class AudioManager {

    private val queuedBgm: EnumMap<AudioEvent, Music> = EnumMap(AudioEvent::class.java)
    private val queuedBgs: EnumMap<AudioEvent, Music> = EnumMap(AudioEvent::class.java)
    private val queuedMe: EnumMap<AudioEvent, Sound> = EnumMap(AudioEvent::class.java)
    private val queuedSe: EnumMap<AudioEvent, Sound> = EnumMap(AudioEvent::class.java)

    // BGM_END_NEAR ////////////////////////////////////////////////////////////////////////////////////////////////////

    fun fadeMapBgmAndPlayWarningBgm() {
        if (isAnyBgmPlaying() && !isBgmPlaying(AudioEvent.BGM_END_NEAR)) {
            certainBgmFade()
        } else if (isNoBgmPlaying()) {
            handle(AudioCommand.BGM_PLAY_LOOP, AudioEvent.BGM_END_NEAR)
        }
    }

    fun tryToEndWarningBgmAndPlayMapBgm() {
        stopBgmAndPlayBgm(AudioEvent.BGM_END_NEAR, mapManager.currentMap.bgm)
    }

    fun fadeBgmBgsWhenWarningBgm() {
        if (isBgmPlaying(AudioEvent.BGM_END_NEAR)) {
            certainFadeBgmBgs()
        } else if (isAnyBgmPlaying()) {
            stopAllBgm()
        }
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    fun fadeBgmAndPlayBgm(toFade: AudioEvent, toPlay: AudioEvent) {
        if (isBgmPlaying(toFade)) {
            certainBgmFade()
        } else if (isNoBgmPlaying()) {
            handle(AudioCommand.BGM_PLAY_LOOP, toPlay)
        }
    }

    fun stopBgmAndPlayBgm(toStop: AudioEvent, toPlay: AudioEvent) {
        if (isBgmPlaying(toStop)) {
            handle(AudioCommand.BGM_STOP, toStop)
            handle(AudioCommand.BGM_PLAY_LOOP, toPlay)
        }
    }

    fun possibleBgmFade(bgm: AudioEvent) {
        if (isBgmPlaying(bgm)) {
            certainBgmFade()
        }
    }

    fun possibleBgmFade(currentBgm: AudioEvent, newBgm: AudioEvent) {
        if (currentBgm != newBgm) {
            certainBgmFade()
        }
    }

    fun possibleBgsFade(currentBgs: List<AudioEvent>, newBgs: List<AudioEvent>) {
        currentBgs
            .filter { it != AudioEvent.NONE }
            .filter { !newBgs.contains(it) }
            .forEach { fade(queuedBgs[it]!!, it.volume) }
    }

    fun certainFadeBgmBgs() {
        (queuedBgm + queuedBgs).forEach { fade(it.value, it.key.volume) }
    }

    fun fadeAndPauseBgmInThread() {
        thread {
            fadeBgmUntilSilent()
        }
    }

    fun fadeAndStopBgmInThread() {
        thread {
            fadeBgmUntilSilent()
            stopAllBgm()
        }
    }

    private fun fadeBgmUntilSilent() {
        while (true) {
            certainBgmFade()
            if (isNoBgmPlaying()) break
            Thread.sleep(5L)
        }
    }

    fun fadeBgsInThread() {
        thread {
            while (true) {
                certainBgsFade()
                if (isNoBgsPlaying()) break
                Thread.sleep(5L)
            }
        }
    }

    fun possibleBgmSwitch(prevBgm: AudioEvent, nextBgm: AudioEvent) {
        if (prevBgm != nextBgm) {
            certainBgmSwitch(nextBgm)
        }
    }

    fun certainBgmSwitch(nextBgm: AudioEvent) {
        handle(AudioCommand.BGM_STOP_ALL)
        handle(AudioCommand.BGM_PLAY_LOOP, nextBgm)
    }

    fun possibleBgsSwitch(prevBgs: List<AudioEvent>, nextBgs: List<AudioEvent>) {
        prevBgs
            .filter { it != AudioEvent.NONE }
            .filter { !nextBgs.contains(it) }
            .forEach { handle(AudioCommand.BGS_STOP, it) }
        nextBgs
            .filter { it != AudioEvent.NONE }
            .filter { !prevBgs.contains(it) }
            .forEach { handle(AudioCommand.BGS_PLAY_LOOP, it) }
    }

    fun certainBgsSwitch(nextBgs: List<AudioEvent>) {
        handle(AudioCommand.BGS_STOP_ALL)
        nextBgs.forEach { handle(AudioCommand.BGS_PLAY_LOOP, it) }
    }

    fun adjustBgsVolumes(volumeAdjustments: Map<AudioEvent, Float>) {
        queuedBgs
            .filter { it.key in volumeAdjustments.keys }
            .forEach { it.adjustVolume(volumeAdjustments) }
    }

    fun fadeBgsVolumesInThread(volumeAdjustments: Map<AudioEvent, Float>, duration: Float) {
        if (!preferenceManager.isSoundOn) return
        queuedBgs
            .filter { it.key in volumeAdjustments.keys }
            .forEach { it.value.fadeVolumeInThread(it.key.getAdjustedVolume(volumeAdjustments), duration) }
    }

    fun handle(command: AudioCommand, event: AudioEvent) {
        when (command) {
            AudioCommand.BGM_PLAY_ONCE -> playBgm(event, false)
            AudioCommand.BGM_PLAY_LOOP -> playBgm(event, true)
            AudioCommand.BGM_STOP -> queuedBgm[event]?.stop()
            AudioCommand.BGM_PAUSE -> queuedBgm[event]!!.pause()

            AudioCommand.BGS_PLAY_ONCE -> playBgs(event, false)
            AudioCommand.BGS_PLAY_LOOP -> playBgs(event, true)
            AudioCommand.BGS_FADE_IN -> fadeInBgs(event)
            AudioCommand.BGS_STOP -> queuedBgs[event]?.stop()
            AudioCommand.BGS_PAUSE -> queuedBgs[event]!!.pause()

            AudioCommand.ME_PLAY_ONCE -> playMe(event, false)
            AudioCommand.ME_PLAY_LOOP -> playMe(event, true)
            AudioCommand.ME_STOP -> queuedMe[event]!!.stop()

            AudioCommand.SE_PLAY_ONCE -> playSe(event, false)
            AudioCommand.SE_PLAY_LOOP -> playSe(event, true)
            AudioCommand.SE_STOP -> queuedSe[event]?.stop()
            else -> throw IllegalArgumentException("Call non-'ALL' AudioCommands with second argument AudioEvent.")
        }
    }

    fun handle(command: AudioCommand, events: List<AudioEvent>) {
        when (command) {
            AudioCommand.SE_STOP_ALL_EXCEPT ->
                queuedSe
                    .filterNot { (key, _) -> key in events }
                    .forEach { (_, value) -> value.stop() }
            else -> throw IllegalArgumentException("Call 'ALL_EXCEPT' AudioCommands with second argument List<AudioEvent>.")
        }
    }

    fun handle(command: AudioCommand) {
        when (command) {
            AudioCommand.BGM_STOP_ALL -> queuedBgm.values.forEach { it.stop() }
            AudioCommand.BGM_PAUSE_ALL -> queuedBgm.values.forEach { it.pause() }

            AudioCommand.BGS_STOP_ALL -> queuedBgs.values.forEach { it.stop() }
            AudioCommand.BGS_PAUSE_ALL -> queuedBgs.values.forEach { it.pause() }

            AudioCommand.SE_STOP_ALL -> queuedSe.values.forEach { it.stop() }
            else -> throw IllegalArgumentException("Call 'ALL' AudioCommands without second argument.")
        }
    }

    fun dispose() {
        queuedBgm.values.forEach { it.dispose() }
        queuedBgs.values.forEach { it.dispose() }
        queuedMe.values.forEach { it.dispose() }
        queuedSe.values.forEach { it.dispose() }
    }

    private fun isBgmPlaying(audioEvent: AudioEvent): Boolean {
        return queuedBgm[audioEvent]?.isPlaying ?: false
    }

    private fun isAnyBgmPlaying(): Boolean {
        return queuedBgm.values.any { it.isPlaying }
    }

    private fun isNoBgmPlaying(): Boolean {
        return queuedBgm.values.none { it.isPlaying }
    }

    private fun isNoBgsPlaying(): Boolean {
        return queuedBgs.values.none { it.isPlaying }
    }

    private fun certainBgmFade() {
        queuedBgm.forEach { fade(it.value, it.key.volume) }
    }

    private fun certainBgsFade() {
        queuedBgs.forEach { fade(it.value, it.key.volume) }
    }

    private fun fade(bgmBgs: Music, defaultVolume: Float) {
        if (bgmBgs.isPlaying) {
            var volume = bgmBgs.volume
            if (volume > 0f) {
                volume -= defaultVolume / Constant.FADE_DURATION * Gdx.graphics.deltaTime
                bgmBgs.volume = max(volume, 0f)
            } else {
                bgmBgs.pause()
                bgmBgs.volume = defaultVolume
            }
        }
    }

    private fun playBgm(event: AudioEvent, isLooping: Boolean) {
        if (event.filePath.isNotEmpty()) {
            val bgm: Music
            if (queuedBgm.containsKey(event)) {
                bgm = queuedBgm[event]!!
            } else {
                bgm = resourceManager.getMusicAsset(event.filePath)
                queuedBgm[event] = bgm
            }
            if (preferenceManager.isMusicOn) {
                bgm.isLooping = isLooping
                bgm.play()
                bgm.volume = event.volume
            } else {
                bgm.stop()
            }
        }
    }

    private fun playBgs(event: AudioEvent, isLooping: Boolean) {
        if (event.filePath.isNotEmpty()) {
            val bgs: Music
            if (queuedBgs.containsKey(event)) {
                bgs = queuedBgs[event]!!
            } else {
                bgs = resourceManager.getMusicAsset(event.filePath)
                queuedBgs[event] = bgs
            }
            if (preferenceManager.isSoundOn) {
                bgs.isLooping = isLooping
                bgs.play()
                bgs.volume = event.volume
            } else {
                bgs.stop()
            }
        }
    }

    private fun fadeInBgs(event: AudioEvent) {
        val bgs: Music
        if (queuedBgs.containsKey(event)) {
            bgs = queuedBgs[event]!!
        } else {
            bgs = resourceManager.getMusicAsset(event.filePath)
            queuedBgs[event] = bgs
        }
        if (preferenceManager.isSoundOn) {
            bgs.isLooping = true
            bgs.volume = 0f
            bgs.play()
            bgs.fadeVolumeInThread(event.volume, BGS_FADE_IN_DURATION)
        } else {
            bgs.stop()
        }
    }

    private fun playMe(event: AudioEvent, isLooping: Boolean) {
        val me: Sound
        if (queuedMe.containsKey(event)) {
            me = queuedMe[event]!!
        } else {
            me = resourceManager.getSoundAsset(event.filePath)
            queuedMe[event] = me
        }
        if (preferenceManager.isMusicOn) {
            val meId = me.play(event.volume)
            me.setLooping(meId, isLooping)
        } else {
            me.stop()
        }
    }

    private fun playSe(event: AudioEvent, isLooping: Boolean) {
        val se: Sound
        if (queuedSe.containsKey(event)) {
            se = queuedSe[event]!!
        } else {
            se = resourceManager.getSoundAsset(event.filePath)
            queuedSe[event] = se
        }
        if (preferenceManager.isSoundOn) {
            val seId = se.play(event.volume)
            se.setLooping(seId, isLooping)
        } else {
            se.stop()
        }
    }

    private fun Map.Entry<AudioEvent, Music>.adjustVolume(volumeAdjustments: Map<AudioEvent, Float>) {
        if (preferenceManager.isSoundOn) {
            this.value.volume = this.key.getAdjustedVolume(volumeAdjustments)
            this.value.play()
        }
    }

    private fun Music.fadeVolumeInThread(targetVolume: Float, duration: Float) {
        val startVolume: Float = this.volume
        val durationInMillis: Float = duration * 1000f
        val startTime: Long = TimeUtils.millis()
        thread {
            var progress = 0f
            while (progress < 1f) {
                progress = min(TimeUtils.timeSinceMillis(startTime) / durationInMillis, 1f)
                this.volume = MathUtils.lerp(startVolume, targetVolume, progress)
                Thread.sleep(5L)
            }
        }
    }

    private fun AudioEvent.getAdjustedVolume(volumeAdjustments: Map<AudioEvent, Float>): Float {
        val adjustment: Float = volumeAdjustments[this] ?: 0f
        val targetVolume: Float = this.volume + adjustment
        return max(0f, min(targetVolume, this.volume))
    }

}
