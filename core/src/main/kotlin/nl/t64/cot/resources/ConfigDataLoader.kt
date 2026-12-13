package nl.t64.cot.resources

import com.badlogic.gdx.Gdx
import com.fasterxml.jackson.core.json.JsonReadFeature
import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.json.JsonMapper
import com.fasterxml.jackson.module.kotlin.jacksonMapperBuilder
import nl.t64.cot.components.battle.Battle
import nl.t64.cot.components.battle.EnemyFamily
import nl.t64.cot.components.battle.EnemyItem
import nl.t64.cot.components.conversation.ConversationGraph
import nl.t64.cot.components.door.Door
import nl.t64.cot.components.event.Event
import nl.t64.cot.components.loot.Loot
import nl.t64.cot.components.party.HeroItem
import nl.t64.cot.components.party.abilities.AbilityItem
import nl.t64.cot.components.party.abilities.AbilityItemId
import nl.t64.cot.components.party.inventory.InventoryItem
import nl.t64.cot.components.party.skills.SkillItem
import nl.t64.cot.components.party.skills.SkillItemId
import nl.t64.cot.components.party.stats.StatItem
import nl.t64.cot.components.party.stats.StatItemId
import nl.t64.cot.components.quest.QuestGraph
import nl.t64.cot.components.schedule.MapSchedule
import nl.t64.cot.constants.Constant
import nl.t64.cot.screens.battle.scene.BattleSceneAnimation


object ConfigDataLoader {

    private val mapper: JsonMapper = jacksonMapperBuilder()
        .enable(JsonReadFeature.ALLOW_JAVA_COMMENTS)
        .build()

    fun getShopIds(): List<String> {
        return getListWithFilenames("shops")
    }

    fun createBattles(): Map<String, Battle> {
        return loadConfigData<Battle>("battles")
    }

    fun createBattleSceneAnimations(): Map<String, BattleSceneAnimation> {
        return loadConfigData<BattleSceneAnimation>("animations")
    }

    fun createDoors(): Map<String, Door> {
        return loadConfigData<Door>("doors")
    }

    fun createEvents(): Map<String, Event> {
        return loadConfigData<Event>("events")
            .mapValues { it.value.copy(id = it.key) }
    }

    fun createLoot(): Map<String, Loot> {
        return loadConfigData<Loot>("loot")
    }

    fun createNotes(): Map<String, ConversationGraph> {
        return loadConfigData<ConversationGraph>("notes")
            .mapValues { it.value.copy(id = it.key) }
            .onEach { it.value.initId() }
    }

    fun createConversations(): Map<String, ConversationGraph> {
        return loadConfigData<ConversationGraph>("conversations")
            .mapValues { it.value.copy(id = it.key) }
            .onEach { it.value.initId() }
    }

    fun createSchedules(): Map<String, MapSchedule> {
        return loadConfigData<MapSchedule>("schedules/maps")
            .mapValues { it.value.copy(fromMapName = it.key) }
    }

    fun createItems(): Map<String, InventoryItem> {
        return loadConfigData<InventoryItem>("inventory")
            .mapValues { it.value.copy(id = it.key) }
    }

    fun createQuests(): Map<String, QuestGraph> {
        return loadConfigData<QuestGraph>("quests")
            .mapValues { it.value.copy(id = it.key) }
    }

    fun createSkills(): Map<String, SkillItem> {
        return loadConfigData<SkillItem>("skills")
            .mapValues {
                it.value.copy(id = SkillItemId.valueOf(it.key.uppercase()),
                              name = it.key.replaceFirstChar(Char::uppercase))
            }
    }

    fun createHeroes(): MutableMap<String, HeroItem> {
        val json = readString("characters", "hero1.json")
        val heroes = readValue<HeroItem>(json)
            .mapValues { it.value.createCopy(id = it.key) }
            .toMutableMap()

        val mozesBaseline: Int = heroes[Constant.PLAYER_ID]!!.totalXp
        heroes.values.forEach { it.totalXp -= mozesBaseline }

        return heroes
    }

    fun createEnemies(): Map<String, EnemyItem> {
        return loadConfigData<EnemyItem>("characters")
            .mapValues { it.value.createCopy(id = it.key) }
    }

    fun createEnemyFamilies(): Map<String, EnemyFamily> {
        return getListWithFilenames("characters")
            .flatMap { filename ->
                val family: EnemyFamily = EnemyFamily.fromConfigFilename(filename)
                readValue<Any>(readString("characters", filename)).keys.map { enemyId -> enemyId to family }
            }
            .toMap()
    }

    fun createStats(): Map<String, StatItem> {
        val json = readString("stats", "stats.json")
        return readValue<StatItem>(json)
            .mapValues {
                it.value.copy(id = StatItemId.valueOf(it.key.uppercase()),
                              name = it.key.replaceFirstChar(Char::uppercase))
            }
    }

    fun createAbilities(): Map<String, AbilityItem> {
        return loadConfigData<AbilityItem>("abilities")
            .mapValues {
                it.value.copy(id = AbilityItemId.valueOf(it.key.uppercase()),
                              imageId = it.key.uppercase().replace(Regex("""_\d+$"""), ""))
            }
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    private inline fun <reified T> loadConfigData(path: String): Map<String, T> {
        return getListWithFilenames(path)
            .map { readString(path, it) }
            .map { readValue<T>(it) }
            .flatMap { it.toList() }
            .toMap()
    }

    private fun getListWithFilenames(path: String): List<String> {
        return readString(path, "_files.txt")
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
    }

    private fun readString(path: String, filename: String): String {
        return Gdx.files.internal("configs/${path}/${filename}").readString()
    }

    private inline fun <reified T> readValue(json: String): Map<String, T> {
        val valueType = mapper.typeFactory.constructMapType(Map::class.java, String::class.java, T::class.java)
        return mapper.readValue(json, valueType)
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    private fun <T> readValue(json: String, clazz: Class<T>): HashMap<String, T> {
        val valueType = mapper.typeFactory.constructMapType(HashMap::class.java, String::class.java, clazz)
        return mapper.readValue(json, valueType)
    }

    private fun <T> readListValue(json: String, clazz: Class<T>): Map<String, List<T>> {
        val valueType = object : TypeReference<Map<String, List<T>>>() {}
        return mapper.readValue(json, valueType)
    }

}
