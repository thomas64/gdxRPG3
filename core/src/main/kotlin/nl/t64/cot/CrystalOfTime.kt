package nl.t64.cot

import com.badlogic.gdx.Application
import com.badlogic.gdx.Game
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.controllers.Controllers
import nl.t64.cot.audio.AudioManager
import nl.t64.cot.constants.Constant
import nl.t64.cot.constants.ScreenType
import nl.t64.cot.gamestate.GameData
import nl.t64.cot.gamestate.PreferenceManager
import nl.t64.cot.gamestate.ProfileManager
import nl.t64.cot.gamestate.Scenario
import nl.t64.cot.input.GamepadMapping
import nl.t64.cot.resources.ResourceManager
import nl.t64.cot.screens.ScreenManager
import nl.t64.cot.screens.VirtualScreen
import nl.t64.cot.screens.world.map.FogOfWarManager
import nl.t64.cot.screens.world.map.MapManager


class CrystalOfTime(
    private val undoMaximize: () -> Unit
) : Game() {

    private var runtime: Float = 0f

    private lateinit var virtualScreen: VirtualScreen
    lateinit var preferenceManager: PreferenceManager
    val profileManager: ProfileManager = ProfileManager()
    val resourceManager: ResourceManager = ResourceManager()
    val gameData: GameData = GameData()
    val scenario: Scenario = Scenario()
    val screenManager: ScreenManager = ScreenManager()
    val audioManager: AudioManager = AudioManager()
    val fogOfWarManager: FogOfWarManager = FogOfWarManager()
    val mapManager: MapManager = MapManager()
    val brokerManager: BrokerManager = BrokerManager()
    val gamepadMapping: GamepadMapping = GamepadMapping()

    override fun create() {
        preferenceManager = PreferenceManager(undoMaximize)
        if (Gdx.app.type == Application.ApplicationType.Desktop) {
            preferenceManager.setScreenModeAccordingToPreference()
        }
        virtualScreen = VirtualScreen()
        virtualScreen.installVirtualGraphics()

        brokerManager.profileObservers.addObserver(gameData)
        brokerManager.profileObservers.addObserver(fogOfWarManager)
        brokerManager.profileObservers.addObserver(mapManager)

        Controllers.addListener(gamepadMapping.controllerToInputAdapter)

        screenManager.setScreen(ScreenType.MENU_MAIN)
    }

    override fun render() {
        updateTitleBar()
        virtualScreen.render { super.render() }
    }

    override fun dispose() {
        screenManager.dispose()
        virtualScreen.dispose()
    }

    private fun updateTitleBar() {
        val previousRuntime: Float = runtime
        runtime += Gdx.graphics.deltaTime
        if (isSameInterval(previousRuntime, runtime)) return

        Gdx.graphics.setTitle("${Constant.TITLE} - FPS: ${Gdx.graphics.framesPerSecond} - runtime: ${runtime.toTitle()}")
    }

    private fun isSameInterval(previousRuntime: Float, currentRuntime: Float): Boolean {
        val titleBarInterval = 0.5f
        return (previousRuntime / titleBarInterval).toInt() == (currentRuntime / titleBarInterval).toInt()
    }

    private fun Float.toTitle(): String {
        return with(toString()) { substring(0, if (length > 4) length - 4 else length) }
    }

}
