package nl.t64.cot.screens.world.loaders

import nl.t64.cot.Utils.brokerManager
import nl.t64.cot.Utils.gameData
import nl.t64.cot.components.party.HeroItem
import nl.t64.cot.screens.world.entity.*
import nl.t64.cot.screens.world.entity.events.LoadEntityEvent
import nl.t64.cot.screens.world.map.GameMap
import nl.t64.cot.screens.world.mapobjects.GameMapEnemy
import nl.t64.cot.screens.world.mapobjects.GameMapHero
import nl.t64.cot.screens.world.mapobjects.GameMapNpc


internal class NpcEntitiesLoader(private val currentMap: GameMap) {

    private val npcEntities: MutableList<Entity> = ArrayList()

    fun createNpcs(): List<Entity> {
        loadNpcs()
        loadHeroes()
        loadEnemies()
        return ArrayList(npcEntities)
    }

    private fun loadNpcs() {
        currentMap.npcs
            .filter { it.isMeetingConditions() }
            .filterNot { it.isEnemy && gameData.battles.isBattleWon(it.conversation) }
            .forEach { loadNpc(it) }
    }

    private fun loadHeroes() {
        currentMap.heroes
            .filter { it.isMeetingConditions() }
            .forEach { loadHero(it) }
    }

    private fun loadEnemies() {
        currentMap.enemies
            .filter { it.isMeetingConditions() }
            .filterNot { gameData.battles.isBattleWon(it.battleId) }
            .forEach { loadEnemy(it) }
    }

    private fun loadNpc(gameMapNpc: GameMapNpc) {
        when {
            gameMapNpc.isEnemy -> loadNpcEntity(gameMapNpc, GraphicsEnemyNpc(gameMapNpc.name))
            gameMapNpc.hasRecruitMarker -> loadNpcEntity(gameMapNpc, GraphicsMarkedNpc(gameMapNpc.name))
            else -> loadNpcEntity(gameMapNpc)
        }
    }

    private fun loadHero(gameMapHero: GameMapHero) {
        val hero: HeroItem = gameData.heroes.getCertainHero(gameMapHero.name)
        if (hero.isAlive && gameMapHero.hasBeenRecruited == hero.hasBeenRecruited) {
            if (hero.hasBeenRecruited) {
                loadNpcEntity(gameMapHero)
            } else {
                loadNpcEntity(gameMapHero, GraphicsMarkedNpc(gameMapHero.name))
            }
        }
    }

    private fun loadEnemy(gameMapEnemy: GameMapEnemy) {
        val entityId = gameMapEnemy.name
        val enemyEntity = Entity(entityId, InputEnemy(), PhysicsEnemy(), GraphicsEnemy(entityId))
        npcEntities.add(enemyEntity)
        addObserversForEnemy(gameMapEnemy, enemyEntity)
        enemyEntity.send(LoadEntityEvent(gameMapEnemy.state,
                                         gameMapEnemy.direction,
                                         gameMapEnemy.position,
                                         gameMapEnemy.wanderBoxSize,
                                         gameMapEnemy.detectionRange,
                                         gameMapEnemy.battleId))
    }

    private fun addObserversForEnemy(gameMapEnemy: GameMapEnemy, enemyEntity: Entity) {
        if (gameMapEnemy.state == EntityState.FIXED) {
            brokerManager.actionObservers.addObserver(enemyEntity)
        } else {
            if (gameData.battles.doEnemiesWantToFight(gameMapEnemy.battleId)) {
                brokerManager.detectionObservers.addObserver(enemyEntity)
            }
            brokerManager.bumpObservers.addObserver(enemyEntity)
        }
    }

    private fun loadNpcEntity(gameMapNpc: GameMapNpc, graphicsNpc: GraphicsNpc = GraphicsNpc(gameMapNpc.name)) {
        val entityId = gameMapNpc.name
        val npcEntity = Entity(entityId, InputNpc(), PhysicsNpc(), graphicsNpc)
        npcEntities.add(npcEntity)
        addObserversForNpc(gameMapNpc, npcEntity)
        npcEntity.send(LoadEntityEvent(gameMapNpc.state,
                                       gameMapNpc.direction,
                                       gameMapNpc.position,
                                       gameMapNpc.wanderBoxSize,
                                       gameMapNpc.conversation))
    }

    private fun addObserversForNpc(gameMapNpc: GameMapNpc, npcEntity: Entity) {
        brokerManager.actionObservers.addObserver(npcEntity)
        brokerManager.blockObservers.addObserver(npcEntity)
        if (gameMapNpc.state in listOf(EntityState.NO_BUMP, EntityState.FIXED)) return
        brokerManager.bumpObservers.addObserver(npcEntity)
    }

}
