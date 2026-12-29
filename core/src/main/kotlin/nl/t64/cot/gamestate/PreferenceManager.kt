package nl.t64.cot.gamestate

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Graphics
import com.badlogic.gdx.Preferences
import ktx.preferences.get
import ktx.preferences.set
import nl.t64.cot.constants.Constant


private const val SETTINGS_FILE = "settings.dat"
private const val SETTING_SCREEN = "isFullscreen"
private const val SETTING_MUSIC = "isMusicOn"
private const val SETTING_SOUND = "isSoundOn"
private const val SETTING_TUTORIAL = "isTutorialOn"
private const val SETTING_COMBAT_DETAILS = "isCombatDetailsOn"
private const val SETTING_DEBUG = "isDebugModeOn"
private const val FULLSCREEN_DEFAULT = true
private const val MUSIC_DEFAULT = true
private const val SOUND_DEFAULT = true
private const val TUTORIAL_DEFAULT = true
private const val COMBAT_DETAILS_DEFAULT = false
private const val DEBUG_MODE_DEFAULT = false
private const val FAST_BATTLE_DEFAULT = false
private const val MAX_WINDOW_HEIGHT_RATIO = 0.9f

class PreferenceManager(
    private val undoMaximize: () -> Unit
) {

    private val preferences: Preferences = Gdx.app.getPreferences(SETTINGS_FILE)
    var isFullscreen = preferences[SETTING_SCREEN, FULLSCREEN_DEFAULT]
    var isMusicOn = preferences[SETTING_MUSIC, MUSIC_DEFAULT]
    var isSoundOn = preferences[SETTING_SOUND, SOUND_DEFAULT]
    var isTutorialOn = preferences[SETTING_TUTORIAL, TUTORIAL_DEFAULT]
    var isCombatDetailsOn = preferences[SETTING_COMBAT_DETAILS, COMBAT_DETAILS_DEFAULT]
    var isDebugModeOn = DEBUG_MODE_DEFAULT
    var isFastBattleOn = FAST_BATTLE_DEFAULT

    fun toggleFullscreen() {
        isFullscreen = isFullscreen.not()
        setScreenModeAccordingToPreference()
        preferences[SETTING_SCREEN] = isFullscreen
        preferences.flush()
    }

    fun setScreenModeAccordingToPreference() {
        if (isFullscreen) {
            setBorderlessFullscreenMode()
        } else {
            setWindowedMode()
        }
    }

    fun toggleMusic() {
        isMusicOn = isMusicOn.not()
        preferences[SETTING_MUSIC] = isMusicOn
        preferences.flush()
    }

    fun toggleSound() {
        isSoundOn = isSoundOn.not()
        preferences[SETTING_SOUND] = isSoundOn
        preferences.flush()
    }

    fun toggleTutorial() {
        isTutorialOn = isTutorialOn.not()
        preferences[SETTING_TUTORIAL] = isTutorialOn
        preferences.flush()
    }

    fun toggleCombatDetails() {
        isCombatDetailsOn = isCombatDetailsOn.not()
        preferences[SETTING_COMBAT_DETAILS] = isCombatDetailsOn
        preferences.flush()
    }

    fun toggleDebugMode() {
        isDebugModeOn = isDebugModeOn.not()
    }

    private fun setBorderlessFullscreenMode() {
        undoMaximize.invoke()
        val display: Graphics.DisplayMode = Gdx.graphics.displayMode
        Gdx.graphics.setUndecorated(true)
        changeSizeSoNextResizeAlsoRepositions(display)
        Gdx.graphics.setWindowedMode(display.width, display.height)
    }

    private fun changeSizeSoNextResizeAlsoRepositions(display: Graphics.DisplayMode) {
        Gdx.graphics.setWindowedMode(display.width, display.height - 1)
    }

    private fun setWindowedMode() {
        val scale: Float = getWindowScale(Gdx.graphics.displayMode)
        Gdx.graphics.setUndecorated(false)
        Gdx.graphics.setWindowedMode((Constant.SCREEN_WIDTH * scale).toInt(),
                                     (Constant.SCREEN_HEIGHT * scale).toInt())
    }

    private fun getWindowScale(display: Graphics.DisplayMode): Float {
        val maxHeight: Float = display.height * MAX_WINDOW_HEIGHT_RATIO
        return minOf(1f,
                     display.width.toFloat() / Constant.SCREEN_WIDTH,
                     maxHeight / Constant.SCREEN_HEIGHT)
    }

}
