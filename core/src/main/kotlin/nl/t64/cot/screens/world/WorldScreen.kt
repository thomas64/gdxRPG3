package nl.t64.cot.screens.world

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputMultiplexer
import com.badlogic.gdx.InputProcessor
import com.badlogic.gdx.Screen
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.math.Vector3
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.actions.Actions
import nl.t64.cot.Utils
import nl.t64.cot.Utils.brokerManager
import nl.t64.cot.Utils.fogOfWarManager
import nl.t64.cot.Utils.gameData
import nl.t64.cot.Utils.mapManager
import nl.t64.cot.Utils.profileManager
import nl.t64.cot.Utils.screenManager
import nl.t64.cot.audio.AudioEvent
import nl.t64.cot.audio.playSe
import nl.t64.cot.audio.stopAllBgm
import nl.t64.cot.components.loot.Loot
import nl.t64.cot.components.loot.Spoil
import nl.t64.cot.constants.Constant
import nl.t64.cot.constants.GameState
import nl.t64.cot.constants.ScreenType
import nl.t64.cot.screens.BattleResolver
import nl.t64.cot.screens.battle.BattleObserver
import nl.t64.cot.screens.battle.BattleScreen
import nl.t64.cot.screens.inventory.tooltip.MessageTooltip
import nl.t64.cot.screens.loot.FindScreen
import nl.t64.cot.screens.storage.StorageScreen
import nl.t64.cot.screens.warp.WarpScreen
import nl.t64.cot.screens.world.conversation.ConversationDialog
import nl.t64.cot.screens.world.conversation.ConversationObserver
import nl.t64.cot.screens.world.debug.DebugBox
import nl.t64.cot.screens.world.debug.DebugRenderer
import nl.t64.cot.screens.world.debug.GridRenderer
import nl.t64.cot.screens.world.entity.*
import nl.t64.cot.screens.world.entity.events.DirectionEvent
import nl.t64.cot.screens.world.entity.events.FindPathEvent
import nl.t64.cot.screens.world.entity.events.LoadEntityEvent
import nl.t64.cot.screens.world.loaders.DoorLoader
import nl.t64.cot.screens.world.loaders.LootLoader
import nl.t64.cot.screens.world.loaders.NpcEntitiesLoader
import nl.t64.cot.screens.world.loaders.PartyMembersLoader
import nl.t64.cot.screens.world.map.GameMap
import nl.t64.cot.screens.world.schedule.WorldSchedule
import nl.t64.cot.screens.world.ui.ButtonBox
import nl.t64.cot.screens.world.ui.ClockBox
import nl.t64.cot.screens.world.ui.MovementBox
import nl.t64.cot.screens.world.ui.PartyWindow
import nl.t64.cot.screens.world.wait.WaitDialog
import nl.t64.cot.sfx.TimeWarpEffect
import nl.t64.cot.sfx.Transition
import nl.t64.cot.sfx.TransitionImage
import nl.t64.cot.sfx.TransitionPurpose
import java.time.LocalTime
import java.util.*
import kotlin.concurrent.thread


private const val WAIT_FADE_DURATION = 4f

class WorldScreen : Screen, ConversationObserver, BattleObserver {

    private var previousGameState: GameState = GameState.OFF
    var gameState: GameState = GameState.OFF; private set

    private val stage = Stage()
    private val camera = Camera()
    private val worldRenderer = WorldRenderer(camera)
    private val multiplexer = InputMultiplexer().apply { addProcessor(createListener()) }
    private val shapeRenderer = ShapeRenderer()
    private val clockBox = ClockBox()
    private val partyWindow = PartyWindow().apply { showHide() }
    private val conversationDialog = ConversationDialog(this)
    private val messageDialog = MessageDialog(multiplexer)
    private val waitDialog = WaitDialog({ waitUntil(it) }, { stopWaiting() })
    private val messageTooltip = MessageTooltip()

    private val player = Entity(Constant.PLAYER_ID, InputPlayer(multiplexer), PhysicsPlayer(), GraphicsPlayer())
    private val gridRenderer = GridRenderer(camera)
    private val debugRenderer = DebugRenderer(camera)
    private val debugBox = DebugBox(player)
    private val buttonsBox = ButtonBox()
    private val movementBox = MovementBox()

    private val worldSchedule = WorldSchedule()

    private val visibleScheduledEntities: MutableList<Entity> = mutableListOf()
    private lateinit var npcEntities: List<Entity>
    private lateinit var currentNpcEntity: Entity
    private lateinit var partyMembers: List<Entity>
    private lateinit var lootList: List<Entity>
    private lateinit var doorList: List<Entity>

    //region public methods ////////////////////////////////////////////////////////////////////////////////////////////

    fun fadeWithFlames() {
        gameState = GameState.ENDING
        player.resetInputWithoutStance()
        setInputProcessors(null)
        player.send(DirectionEvent(Direction.NORTH))

        EndOfTime(stage, camera).fadeWithFlamesAnd {
            player.resetInput()
            conversationDialog.tryToClose()
            gameState = GameState.OFF
            Utils.runWithDelay(1f) { stage.clear() }
        }
    }

    fun fadeOut(
        transitionColor: Color = Color.BLACK,
        duration: Float = 0f,
        transitionPurpose: TransitionPurpose = TransitionPurpose.JUST_FADE,
        actionDuringFade: () -> Unit = {},
        actionAfterFade: () -> Unit = {}
    ) {
        val transition = TransitionImage(transitionPurpose, transitionColor)
        stage.addActor(transition)
        transition.addAction(Actions.sequence(Actions.alpha(0f),
                                              Actions.fadeIn(Constant.FADE_DURATION),
                                              Actions.run(actionDuringFade),
                                              Actions.delay(duration),
                                              Actions.run(actionAfterFade),
                                              Actions.removeActor()))
    }

    fun warpReset(actionAfterFade: () -> Unit) {
        render(0f) // draw the world so the effect can snapshot it
        val projected = camera.project(Vector3(player.position.x + Constant.HALF_TILE_SIZE,
                                               player.position.y + Constant.HALF_TILE_SIZE,
                                               0f))
        val center = Vector2(projected.x / Gdx.graphics.width, projected.y / Gdx.graphics.height)
        val effect = TimeWarpEffect(center.x, center.y)
        stage.addActor(effect)
        effect.play(actionAfterFade)
    }

    fun changeMap(currentMap: GameMap) {
        worldRenderer.map = currentMap.tiledMap
        player.send(LoadEntityEvent(currentMap.playerSpawnDirection, currentMap.playerSpawnLocation))
        mapManager.updateBgsVolumes(player.position)
        camera.setNewMapSize(currentMap.pixelWidth, currentMap.pixelHeight)
        camera.setCameraBlockers(currentMap.cameraBlockers)
        camera.setInitPosition(player.position)
        npcEntities = NpcEntitiesLoader(currentMap).createNpcs()
        lootList = LootLoader(currentMap).createLoot()
        doorList = DoorLoader(currentMap).createDoors()
        partyMembers = PartyMembersLoader(player).loadPartyMembers()
        currentMap.setTiledGraphs()
        mapManager.setNextMapTitleNull()
        fogOfWarManager.setNewMap(currentMap, camera)

        visibleScheduledEntities.clear()
        worldSchedule.update()
    }

    fun shakeCamera() {
        camera.startShaking()
    }

    fun startCutscene(screenType: ScreenType, fadeDuration: Float = 0f) {
        player.resetInput()
        render(0f)
        val actionAfterFade = {
            player.resetInput()
            screenManager.setScreen(screenType)
            stopAllBgm()
        }
        fadeOut(duration = fadeDuration,
                transitionPurpose = TransitionPurpose.MAP_CHANGE,
                actionAfterFade = actionAfterFade)
    }

    fun startCutsceneWithoutBgmFading(screenType: ScreenType, fadeDuration: Float = 0f) {
        player.resetInput()
        render(0f)
        val actionAfterFade = { screenManager.setScreen(screenType) }
        fadeOut(duration = fadeDuration,
                actionAfterFade = actionAfterFade)
    }

    fun showConversationDialogFromNpc(conversationId: String, npcEntity: Entity) {
        if (gameState == GameState.DIALOG) return
        currentNpcEntity = npcEntity
        player.resetInput()
        gameState = GameState.DIALOG
        conversationDialog.loadConversation(conversationId, npcEntity.id)
        conversationDialog.show()
    }

    fun showConversationDialogFromEvent(conversationId: String, entityId: String) {
        if (entityId != Constant.PLAYER_ID) {
            currentNpcEntity = getEntityBasedOnEventData(conversationId, entityId)
        }
        player.resetInput()
        gameState = GameState.DIALOG
        conversationDialog.loadConversation(conversationId, entityId)
        conversationDialog.show()
    }

    private fun getEntityBasedOnEventData(conversationId: String, entityId: String): Entity {
        return npcEntities
            .filter { it.id == entityId }
            .filter { it.getConversationId() == conversationId }
            .first()
    }

    fun showNoteDialog(noteId: String) {
        if (gameState == GameState.DIALOG) return
        player.resetInputWithoutStance()
        gameState = GameState.DIALOG
        conversationDialog.loadNote(noteId)
        conversationDialog.show()
    }

    fun showFindScreenWithMessageDialog(loot: Loot, event: AudioEvent, message: String) {
        gameState = GameState.DIALOG
        messageDialog.setActionAfterHide {
            player.resetInputWithoutStance()
            render(0f)
            FindScreen.load(loot, event)
        }
        messageDialog.show(message, AudioEvent.SE_CONVERSATION_NEXT)
    }

    fun showFindScreen(loot: Loot, event: AudioEvent) {
        player.resetInputWithoutStance()
        render(0f)
        FindScreen.load(loot, event)
    }

    fun showStorageScreen() {
        player.resetInput()
        StorageScreen.load()
    }

    fun showWarpScreen(currentMapName: String) {
        player.resetInput()
        WarpScreen.load(currentMapName)
    }

    fun showMessageDialog(message: String, actionAfterHide: () -> Unit = {}) {
        multiplexer.removeProcessor(0)
        gameState = GameState.DIALOG
        messageDialog.setActionAfterHide {
            player.resetInputWithoutStance()
            gameState = GameState.RUNNING
            actionAfterHide.invoke()
            multiplexer.addProcessor(0, createListener())
        }
        messageDialog.show(message, AudioEvent.SE_CONVERSATION_NEXT)
    }

    fun showBattleScreen(battleId: String, enemyEntity: Entity) {
        if (player.moveSpeed == Constant.MOVE_SPEED_4 || isInMapTransition || gameState == GameState.ENDING) return
        setInputProcessors(null)
        currentNpcEntity = enemyEntity
        gameState = GameState.BATTLE
        player.resetInput()
        render(0f)
        fadeOut(transitionPurpose = TransitionPurpose.MAP_CHANGE,
                actionAfterFade = { BattleScreen.load(battleId, this) })
    }

    fun updateParty() {
        partyMembers = PartyMembersLoader(player).loadPartyMembers()
    }

    fun updateNpcs(newNpcEntities: List<Entity>) {
        npcEntities = newNpcEntities
    }

    fun reloadNpcs() {
        npcEntities.forEach { removeEntityFromObserverSubjects(it) }
        npcEntities = NpcEntitiesLoader(mapManager.currentMap).createNpcs()
    }

    fun isNpcLoaded(npcId: String): Boolean {
        return npcEntities.any { it.id == npcId }
    }

    fun addScheduledEntity(entity: Entity) {
        if (entity !in visibleScheduledEntities) {
            visibleScheduledEntities.add(entity)
        }
    }

    fun removeScheduledEntity(entity: Entity) {
        visibleScheduledEntities.remove(entity)
    }

    fun dropItems(drops: Loot) {
        val spoil = Spoil(mapManager.currentMap.mapTitle, player.position.x, player.position.y, drops)
        gameData.spoils.addSpoil(UUID.randomUUID().toString(), spoil)
        updateLoot()
    }

    fun updateLoot() {
        lootList.forEach { brokerManager.actionObservers.removeObserver(it) }
        lootList.forEach { brokerManager.blockObservers.removeObserver(it) }
        lootList = LootLoader(mapManager.currentMap).createLoot()
    }

    fun showMessageTooltip(message: String) {
        messageTooltip.show(message, stage)
    }
    //endregion

    //region ConversationObserver //////////////////////////////////////////////////////////////////////////////////////

    override fun onNotifyExitConversation() {
        updateLoot()
        show()
        render(0f)
    }

    override fun onNotifyHeroJoined() {
        removeEntityFromObserverSubjects(currentNpcEntity)
        npcEntities = npcEntities.filter { it != currentNpcEntity }
        partyMembers = PartyMembersLoader(player).loadPartyMembers()
    }

    override fun onNotifyShowBattleScreen(battleId: String) {
        gameState = GameState.BATTLE
        fadeOut(transitionPurpose = TransitionPurpose.MAP_CHANGE,
                actionAfterFade = { BattleScreen.load(battleId, this) })
    }

    override fun onNotifyFadeAndReloadNpcs(duration: Float) {
        fadeOut(duration = duration,
                transitionPurpose = TransitionPurpose.JUST_FADE,
                actionAfterFade = { reloadNpcs() })
    }

    override fun onNotifyFadeAndReloadNpcsPlusOneMinute() {
        val oneMinute = 2f
        fadeOut(duration = oneMinute,
                transitionPurpose = TransitionPurpose.UPDATE,
                actionAfterFade = { reloadNpcs() })
    }

    override fun onNotifyFade(transitionColor: Color,
                              duration: Float,
                              transitionPurpose: TransitionPurpose,
                              actionDuringFade: () -> Unit,
                              actionAfterFade: () -> Unit) {
        fadeOut(transitionColor = transitionColor,
                duration = duration,
                transitionPurpose = transitionPurpose,
                actionDuringFade = actionDuringFade,
                actionAfterFade = actionAfterFade)
    }

    override fun onNotifyShowPersistentMessageTooltip(message: String) {
        messageTooltip.showPersistent(message, stage)
    }

    override fun onNotifyHidePersistentMessageTooltip() {
        messageTooltip.hidePersistent()
    }
    //endregion

    //region BattleObserver ////////////////////////////////////////////////////////////////////////////////////////////

    override fun onNotifyBattleWon(battleId: String, spoils: Loot) {
        gameState = GameState.BATTLE
        screenManager.setScreen(ScreenType.WORLD)
        BattleResolver.resolveWin(battleId, spoils, player.position, currentNpcEntity, npcEntities)
        thread { profileManager.autoSaveAfterBattle(player.position) }
        player.resetInput()
        render(0f)
        if (gameState == GameState.RUNNING) {
            mapManager.continueAudio()
            mapManager.updateBgsVolumes(player.position)
        }
    }

    override fun onNotifyBattleLost(battleId: String) {
        if (battleId == "luana_body") {
            when (gameData.numberOfCycles) {
                2 -> screenManager.setScreen(ScreenType.SCENE_CYCLE_2_IN_HEAVEN)
                3 -> screenManager.setScreen(ScreenType.SCENE_CYCLE_3_IN_HEAVEN)
                else -> screenManager.setScreen(ScreenType.MENU_MAIN)
            }
        } else {
            screenManager.setScreen(ScreenType.MENU_MAIN)
        }
    }

    override fun onNotifyBattleFled() {
        val mapTitle = profileManager.getLastSaveLocation()
        mapManager.loadMapAfterFleeing(mapTitle)
        screenManager.setScreen(ScreenType.WORLD)
    }
    //endregion

    override fun show() {
        if (gameState !in listOf(GameState.DIALOG, GameState.BATTLE)) mapManager.continueAudio()
        mapManager.updateBgsVolumes(player.position)
        gameState = GameState.RUNNING
        setInputProcessors(multiplexer)
        Utils.disposeScreenshots()
    }

    override fun render(dt: Float) {
        when (gameState) {
            GameState.OFF,
            GameState.PAUSED -> Unit
            GameState.MINIMAP -> renderMiniMap(dt)
            GameState.DIALOG,
            GameState.BATTLE -> renderAll(dt)
            GameState.ENDING,
            GameState.RUNNING -> { update(dt); renderAll(dt) }
        }
    }

    private fun update(dt: Float) {
        if (!isInTransition || isInUpdateTransition) {
            clockBox.update(dt)
            player.update(dt)
            worldSchedule.update()
            mapManager.updateConditionLayers()
            mapManager.updateBgsVolumes(player.position)
        }
        doorList.forEach { it.update(dt) }
        lootList.forEach { it.update(dt) }
        val playerGridPosition = player.getPositionInGrid()
        npcEntities.forEach { it.update(dt) }
        npcEntities.forEach { it.send(FindPathEvent(playerGridPosition)) }
        visibleScheduledEntities.forEach { it.update(dt) }
        partyMembers.forEach { it.update(dt) }
        partyMembers.forEach { it.send(FindPathEvent(playerGridPosition, partyMembers)) }
        fogOfWarManager.update(player.position, dt)
    }

    private fun renderMiniMap(dt: Float) {
        updateCameraPosition(dt)
        worldRenderer.renderMapWithoutEntities()
        // todo, eventually remove shaperenderer and use sprite icons for minimap.
        shapeRenderer.projectionMatrix = camera.combined
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)
        npcEntities.forEach { it.renderOnMiniMap(worldRenderer.batch, shapeRenderer) }
        visibleScheduledEntities.forEach { it.renderOnMiniMap(worldRenderer.batch, shapeRenderer) }
        mapManager.currentMap.minimapIcons.forEach { it.renderOnMiniMap(worldRenderer.batch, shapeRenderer) }
        player.renderOnMiniMap(worldRenderer.batch, shapeRenderer)
        fogOfWarManager.draw(shapeRenderer)
        shapeRenderer.end()
    }

    private fun renderAll(dt: Float) {
        updateCameraPosition(dt)
        mapManager.updateMapEffects(dt)
        worldRenderer.renderAll(player.position) { renderEntities(it) }
        gridRenderer.possibleRender()
        debugRenderer.possibleRenderObjects(doorList + lootList + npcEntities + visibleScheduledEntities + partyMembers + player)
        debugBox.possibleUpdate(dt)
        buttonsBox.update(camera.isZoomPossible(), isWaitPossible(), dt)
        movementBox.update(player.moveSpeed, dt)
        partyWindow.update(dt)
        clockBox.render(dt)
        conversationDialog.update(dt)
        messageDialog.update(dt)
        waitDialog.update(dt)

        stage.act(dt)
        if (isInMapTransition) {
            mapManager.fadeAudio()
        }
        stage.draw()
    }

    private fun updateCameraPosition(dt: Float) {
        camera.setPosition(player.position, dt)
        worldRenderer.updateCamera()
    }

    private fun renderEntities(batch: Batch) {
        lootList.forEach { it.render(batch) }
        (doorList + npcEntities + visibleScheduledEntities + partyMembers + player)
            .sortedByDescending { it.position.y }
            .forEach { it.render(batch) }
    }

    private fun removeEntityFromObserverSubjects(entity: Entity) {
        brokerManager.actionObservers.removeObserver(entity)
        brokerManager.blockObservers.removeObserver(entity)
        brokerManager.bumpObservers.removeObserver(entity)
        brokerManager.detectionObservers.removeObserver(entity)
    }

    private fun openMiniMap() {
        if (camera.isZoomPossible()) {
            camera.zoom()
            camera.setInitPosition(player.position)
            playSe(AudioEvent.SE_MINIMAP)
            gameState = GameState.MINIMAP
            multiplexer.removeProcessor(0)
            multiplexer.addProcessor(0, MiniMapListener { closeMiniMap() })
        } else {
            playSe(AudioEvent.SE_MENU_ERROR)
        }
    }

    private fun closeMiniMap() {
        playSe(AudioEvent.SE_MINIMAP)
        gameState = GameState.RUNNING
        multiplexer.removeProcessor(0)
        multiplexer.addProcessor(0, createListener())
        camera.reset()
        camera.setInitPosition(player.position)
    }

    private fun openWaitDialog() {
        if (isWaitPossible()) {
            player.resetInputWithoutStance()
            gameState = GameState.DIALOG
            waitDialog.show(gameData.clock.getTimeOfDay())
        } else {
            playSe(AudioEvent.SE_MENU_ERROR)
        }
    }

    private fun isWaitPossible(): Boolean {
        return gameData.clock.isRunning() && npcEntities.none { it.isDetectingPlayer() }
    }

    private fun waitUntil(time: LocalTime) {
        setInputProcessors(null)
        fadeOut(duration = WAIT_FADE_DURATION,
                actionDuringFade = { skipTimeTo(time) },
                actionAfterFade = { stopWaiting() })
    }

    private fun skipTimeTo(time: LocalTime) {
        playSe(AudioEvent.SE_CLOCK_TICKING)
        gameData.clock.setTimeOfDay(time.toString())
        mapManager.fadeRainVolume()
        reloadNpcs()
        worldSchedule.updateEntities()
        mapManager.updateConditionLayers()
    }

    private fun stopWaiting() {
        gameState = GameState.RUNNING
        setInputProcessors(multiplexer)
    }

    private fun createListener(): WorldScreenListener {
        return WorldScreenListener({ isInTransition },
                                   { player.resetInputWithoutStance(); render(0f) },
                                   { partyWindow.showHide() },
                                   { openMiniMap() },
                                   { openWaitDialog() },
                                   { gridRenderer.setShowGrid() },
                                   { debugRenderer.setShowObjects() },
                                   { debugBox.setShowDebug() })
    }

    private fun setInputProcessors(inputProcessor: InputProcessor?) {
        Gdx.input.inputProcessor = inputProcessor
        Utils.setGamepadInputProcessor(inputProcessor)
    }

    private val isInMapTransition: Boolean
        get() = isInTransition && (stage.actors.peek() as Transition).purpose == TransitionPurpose.MAP_CHANGE
    private val isInUpdateTransition: Boolean
        get() = isInTransition && (stage.actors.peek() as Transition).purpose == TransitionPurpose.UPDATE
    private val isJustInTransition: Boolean
        get() = isInTransition && (stage.actors.peek() as Transition).purpose == TransitionPurpose.JUST_FADE
    private val isInTransition: Boolean
        get() = stage.actors.notEmpty() && gameState != GameState.DIALOG && stage.actors.peek() is Transition

    override fun resize(width: Int, height: Int) {
        // empty
    }

    override fun pause() {
        previousGameState = gameState
        gameState = GameState.PAUSED
    }

    override fun resume() {
        gameState = previousGameState
    }

    override fun hide() {
        pause()
        setInputProcessors(null)
    }

    override fun dispose() {
        clockBox.dispose()
        player.dispose()
        worldRenderer.dispose()
        shapeRenderer.dispose()
        partyWindow.dispose()
        conversationDialog.dispose()
        messageDialog.dispose()
        waitDialog.dispose()
        debugRenderer.dispose()
        gridRenderer.dispose()
        debugBox.dispose()
        buttonsBox.dispose()
        movementBox.dispose()
        stage.dispose()
    }

}
