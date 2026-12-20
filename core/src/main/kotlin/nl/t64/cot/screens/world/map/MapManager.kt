package nl.t64.cot.screens.world.map

import com.badlogic.gdx.ai.pfa.DefaultGraphPath
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.Sprite
import com.badlogic.gdx.maps.tiled.TiledMap
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer
import com.badlogic.gdx.math.Vector2
import nl.t64.cot.Utils.audioManager
import nl.t64.cot.Utils.brokerManager
import nl.t64.cot.Utils.gameData
import nl.t64.cot.Utils.resourceManager
import nl.t64.cot.Utils.worldScreen
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playBgm
import nl.t64.cot.audio.playBgs
import nl.t64.cot.audio.toAudioEvent
import nl.t64.cot.constants.Constant
import nl.t64.cot.constants.ScreenType
import nl.t64.cot.gamestate.ProfileManager
import nl.t64.cot.screens.world.atmosphere.GameMapRain
import nl.t64.cot.screens.world.entity.Direction
import nl.t64.cot.screens.world.entity.EntityState
import nl.t64.cot.screens.world.lighting.GameMapLightmapCamera
import nl.t64.cot.screens.world.lighting.GameMapLightmapMap
import nl.t64.cot.screens.world.lighting.GameMapParallaxBackground
import nl.t64.cot.screens.world.mapobjects.GameMapConditionTexture
import nl.t64.cot.screens.world.mapobjects.GameMapLight
import nl.t64.cot.screens.world.mapobjects.GameMapParticle
import nl.t64.cot.screens.world.mapobjects.GameMapPortal
import nl.t64.cot.screens.world.pathfinding.TiledNode
import nl.t64.cot.sfx.TransitionPurpose
import nl.t64.cot.subjects.ProfileObserver


private const val RAIN_FADE_DURATION = 0.5f

class MapManager : ProfileObserver {

    lateinit var currentMap: GameMap
    private var isMapLoaded: Boolean = false
    var nextMapTitle: String? = null

    override fun onNotifyCreateProfile(profileManager: ProfileManager) {
        loadMap(Constant.STARTING_MAP)
        currentMap.setPlayerSpawnLocationWithId(Constant.STARTING_MAP)
        onNotifySaveProfile(profileManager)
        worldScreen.changeMap(currentMap)
    }

    override fun onNotifySaveProfileAfterBattle(profileManager: ProfileManager, playerPosition: Vector2) {
        profileManager.setProperty("mapTitleAfterBattle", currentMap.mapTitle)
        profileManager.setProperty("playerLocationAfterBattle", playerPosition)
    }

    override fun onNotifySaveProfile(profileManager: ProfileManager) {
        profileManager.setProperty("mapTitle", currentMap.mapTitle)
        profileManager.setProperty("mapTitleAfterBattle", null)
        profileManager.setProperty("playerLocationAfterBattle", null)
    }

    override fun onNotifyLoadProfile(profileManager: ProfileManager) {
        val mapTitle = profileManager.getProperty<String?>("mapTitleAfterBattle")
            ?: profileManager.getProperty<String>("mapTitle")
        if (gameData.cutscenes.isEverPlayedBefore(ScreenType.SCENE_INTRO)) {
            loadMapWithBgmBgs(mapTitle)
        } else {
            loadMap(mapTitle)
        }
        setPlayerSpawnLocation(profileManager, mapTitle)
        worldScreen.changeMap(currentMap)
    }

    private fun setPlayerSpawnLocation(profileManager: ProfileManager, mapTitle: String) {
        profileManager.getProperty<Vector2?>("playerLocationAfterBattle")
            ?.let { currentMap.setPlayerSpawnLocationForAutoSaveAfterBattle(it) }
            ?: currentMap.setPlayerSpawnLocationWithId(mapTitle)
    }

    fun loadMapAfterFleeing(mapTitle: String) {
        loadMapAfterCutscene(mapTitle, mapTitle)
    }

    fun loadMapAfterCutscene(mapTitle: String, spawnId: String) {
        loadMapWithBgmBgs(mapTitle)
        currentMap.setPlayerSpawnLocationWithId(spawnId)
        worldScreen.changeMap(currentMap)
    }

    fun getTiledMap(): TiledMap = currentMap.tiledMap
    fun getParallaxBackground(): GameMapParallaxBackground? = currentMap.parallaxBackground
    fun getLightmapCamera(): GameMapLightmapCamera? = currentMap.lightmapCamera
    fun getLightmapMap(): GameMapLightmapMap? = currentMap.lightmapMap
    fun getGameMapLights(): List<GameMapLight> = currentMap.lights
    fun getLightmapPlayer(): Sprite? = currentMap.lightmapPlayer
    fun getAmbientLightColor(): Color? = currentMap.getAmbientLightColor()
    fun getTorches(): List<GameMapParticle> = currentMap.torches
    fun getCurrentUnderLampLayer(): TiledMapTileLayer? = currentMap.underLampLayer.getCurrentLayer()
    fun getCurrentOverLampLayer(): TiledMapTileLayer? = currentMap.overLampLayer.getCurrentLayer()
    fun getRain(): GameMapRain? = currentMap.rain
    fun getLowerConditionTextures(): List<GameMapConditionTexture> = currentMap.lowerTextures
    fun getUpperConditionTextures(): List<GameMapConditionTexture> = currentMap.upperTextures

    fun findPath(startPoint: Vector2, endPoint: Vector2, state: EntityState): DefaultGraphPath<TiledNode> {
        return currentMap.getTiledGraph(state)?.findPath(startPoint, endPoint) ?: DefaultGraphPath()
    }

    fun updateConditionLayers() {
        currentMap.conditionBlockers.forEach { it.update() }
        currentMap.temporaryBlockers.forEach { it.update() }
        currentMap.upperTextures.forEach { it.update() }
        currentMap.lowerTextures.forEach { it.update() }
    }

    fun updateMapEffects(dt: Float) {
        currentMap.torches.forEach { it.update(dt) }
        currentMap.lights.forEach { it.update(dt) }
        currentMap.underLampLayer.update()
        currentMap.overLampLayer.update()
        currentMap.rain?.update(dt)
    }

    fun isSpecialDirectionNorth(playerFeetPosition: Vector2): Boolean {
        return currentMap.isSpecialDirectionNorth(playerFeetPosition)
    }

    fun getGroundSound(x: Float, y: Float): AudioEvent {
        return getGroundSound(Vector2(x, y))
    }

    fun getGroundSound(playerFeetPosition: Vector2): AudioEvent {
        return currentMap.getUnderground(playerFeetPosition).toAudioEvent()
    }

    fun updateBgsVolumes(playerFeetPosition: Vector2) {
        val volumeAdjustments: Map<AudioEvent, Float> = currentMap.getBgsVolumeAdjustments(playerFeetPosition)
        audioManager.adjustBgsVolumes(volumeAdjustments)
    }

    /** Voor cutscenes: daar loopt de klok niet, dus één keer zetten na het starten van de bgs is genoeg. */
    fun updateRainVolume() {
        audioManager.adjustBgsVolumes(currentMap.getRainVolumeAdjustments())
    }

    fun fadeRainVolume() {
        audioManager.fadeBgsVolumesInThread(currentMap.getRainVolumeAdjustments(), RAIN_FADE_DURATION)
    }

    fun setNextMapTitleNull() {
        nextMapTitle = null
    }

    fun schedulePortal(portal: GameMapPortal, playerDirection: Direction) {
        worldScreen.fadeOut(duration = 1f,
                            transitionPurpose = TransitionPurpose.MAP_CHANGE,
                            actionAfterFade = { changeMap(portal, playerDirection) })
    }

    fun collisionPortal(portal: GameMapPortal, playerDirection: Direction) {
        nextMapTitle = portal.toMapName
        worldScreen.fadeOut(transitionColor = portal.fadeColor,
                            transitionPurpose = TransitionPurpose.MAP_CHANGE,
                            actionAfterFade = { changeMap(portal, playerDirection) })
    }

    fun changeMapWithWarpPortal(warpToMapName: String) {
        loadMapWithBgmBgs(warpToMapName)
        currentMap.setPlayerSpawnLocationForWarpPortal()
        worldScreen.changeMap(currentMap)
        worldScreen.shakeCamera()
    }

    private fun changeMap(portal: GameMapPortal, direction: Direction) {
        portal.enterDirection = direction
        loadMapWithBgmBgs(portal.toMapName)
        currentMap.setPlayerSpawnLocationForRegularPortal(portal)
        worldScreen.changeMap(currentMap)
    }

    fun setTiledGraph() {
        currentMap.setTiledGraphs()
    }

    fun continueAudio() {
        if (isMapLoaded) {
            playBgm(currentMap.bgm)
            playBgs(currentMap.bgs)
        }
    }

    fun fadeAudio() {
        val nextMap: TiledMap = resourceManager.getTiledMapAsset(nextMapTitle)
        audioManager.possibleBgmFade(currentMap.bgm, nextMap.bgm)
        audioManager.possibleBgsFade(currentMap.bgs, nextMap.bgs)
    }

    fun loadMapWithHardBgmBgsSwitch(mapTitle: String) {
        loadMap(mapTitle)
        audioManager.certainBgmSwitch(currentMap.bgm)
        audioManager.certainBgsSwitch(currentMap.bgs)
    }

    fun loadMapWithBgmBgs(mapTitle: String) {
        val prevBgm = if (isMapLoaded) currentMap.bgm else AudioEvent.NONE
        val prevBgs = if (isMapLoaded) currentMap.bgs else listOf(AudioEvent.NONE)
        loadMap(mapTitle)
        val nextBgm = currentMap.bgm
        val nextBgs = currentMap.bgs
        audioManager.possibleBgmSwitch(prevBgm, nextBgm)
        audioManager.possibleBgsSwitch(prevBgs, nextBgs)
    }

    fun loadMapWithBgsSwitch(mapTitle: String) {
        val prevBgs = if (isMapLoaded) currentMap.bgs else listOf(AudioEvent.NONE)
        loadMap(mapTitle)
        audioManager.possibleBgsSwitch(prevBgs, currentMap.bgs)
    }

    fun loadMapWithBgs(mapTitle: String) {
        val prevBgs = if (isMapLoaded) currentMap.bgs else listOf(AudioEvent.NONE)
        loadMap(mapTitle)
        val nextBgs = currentMap.bgs
        audioManager.possibleBgsSwitch(prevBgs, nextBgs)
    }

    fun loadMap(mapTitle: String) {
        disposeOldMaps()
        currentMap = GameMap(mapTitle)
        isMapLoaded = true
    }

    fun disposeOldMaps() {
        brokerManager.actionObservers.removeAllObservers()
        brokerManager.blockObservers.removeAllObservers()
        brokerManager.bumpObservers.removeAllObservers()
        brokerManager.detectionObservers.removeAllObservers()
        brokerManager.collisionObservers.removeAllObservers()
        if (isMapLoaded) {
            currentMap.dispose()
            isMapLoaded = false
        }
    }

}
