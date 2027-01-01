package nl.t64.cot.screens.battle

import nl.t64.cot.components.battle.Character


class ExpectedRecovery {

    private var recoveringCharacter: Character? = null
    private var hp: Int = 0
    private var sp: Int = 0
    private var ap: Int = 0

    fun changeTo(recoveringCharacter: Character, hp: Int = 0, sp: Int = 0, ap: Int = 0) {
        this.recoveringCharacter = recoveringCharacter
        this.hp = hp
        this.sp = sp
        this.ap = ap
    }

    fun clear() {
        recoveringCharacter = null
        hp = 0
        sp = 0
        ap = 0
    }

    fun getHpOf(character: Character): Int {
        return if (character == recoveringCharacter) hp else 0
    }

    fun getSpOf(character: Character): Int {
        return if (character == recoveringCharacter) sp else 0
    }

    fun getApOf(character: Character): Int {
        return if (character == recoveringCharacter) ap else 0
    }

}
