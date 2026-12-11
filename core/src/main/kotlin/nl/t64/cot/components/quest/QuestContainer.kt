package nl.t64.cot.components.quest

import nl.t64.cot.resources.ConfigDataLoader


class QuestContainer {

    private val quests: Map<String, QuestGraph> = ConfigDataLoader.createQuests()

    init {
        quests.values.forEach { verifyNoTaskIdIsSharedWithLinkedQuests(it) }
    }

    fun toProgress(): Map<String, QuestProgress> {
        return quests
            .filterValues { it.isChanged() }
            .mapValues { (_, quest) -> quest.toProgress() }
    }

    fun applyProgress(progress: Map<String, QuestProgress>) {
        progress.forEach { (questId, questProgress) -> quests[questId]!!.applyProgress(questProgress) }
    }

    fun getAllKnownQuestsForVisual(): Array<QuestGraph> = quests.values
        .asSequence()
        .filterNot { it.isHidden }
        .filterNot { it.isSubQuest }
        .filterNot { it.isHiddenInQuestLog }
        .filter { it.isOneOfBothStatesEqualOrHigherThan(QuestState.KNOWN) }
        .sortedWith(compareBy({ it.resetState }, { it.isFailed }, { it.currentState }, { it.id }))
        .toList()
        .toTypedArray()

    fun reset() {
        quests.values.forEach { it.reset() }
    }

    fun updateFindItem(changedItemId: String) {
        quests.values.forEach { it.updateFindItemTasks(changedItemId) }
    }

    fun updateDeliverItem(conversationId: String) {
        quests.values.forEach { it.possibleSetDeliverItemTaskComplete(conversationId) }
    }

    fun updateDeliverItemAlternate(conversationId: String) {
        quests.values.forEach { it.possibleSetDeliverItemAlternateTaskComplete(conversationId) }
    }

    fun updateDeliverItemToShow(conversationId: String) {
        quests.values.forEach { it.possibleSetDeliverItemToShowTaskComplete(conversationId) }
    }

    fun updateTalkToPerson(conversationId: String) {
        quests.values.forEach { it.setTalkToPersonTaskComplete(conversationId) }
    }

    fun updateDeliverMessage(conversationId: String) {
        quests.values.forEach { it.possibleSetDeliverMessageTaskComplete(conversationId) }
    }

    fun contains(questId: String): Boolean {
        return quests.containsKey(questId)
    }

    fun getSingleQuestByTaskWithConversationId(conversationId: String): QuestGraph {
        return quests.values.single { it.hasTaskWithConversationId(conversationId) }
    }

    fun getQuestById(questId: String): QuestGraph {
        return quests[questId]!!
    }

    fun getParentsOf(questId: String): List<QuestGraph> {
        return quests.values
            .filterNot { it.isSubQuest }
            .filter { it.linkedWith.contains(questId) }
    }

    private fun verifyNoTaskIdIsSharedWithLinkedQuests(quest: QuestGraph) {
        val linkedQuests: List<QuestGraph> = quest.linkedWith.map { getQuestById(it) }
        val sharedTaskIds: Set<String> = (listOf(quest) + linkedQuests)
            .flatMap { it.tasks.keys }
            .groupingBy { it }
            .eachCount()
            .filterValues { it > 1 }
            .keys
        check(sharedTaskIds.isEmpty()) {
            "Quest '${quest.id}' shares task ids $sharedTaskIds with its linked quests ${quest.linkedWith}, " +
                "so one task would overwrite the other."
        }
    }

}
