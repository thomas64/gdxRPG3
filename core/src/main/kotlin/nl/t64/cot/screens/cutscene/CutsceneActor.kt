package nl.t64.cot.screens.cutscene

import com.badlogic.gdx.scenes.scene2d.ui.Image
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.Scaling
import nl.t64.cot.Utils.gameData
import nl.t64.cot.constants.Constant
import nl.t64.cot.screens.world.atmosphere.LitSchedule
import nl.t64.cot.screens.world.entity.*
import nl.t64.cot.screens.world.entity.events.DirectionEvent
import nl.t64.cot.screens.world.entity.events.StateEvent


class CutsceneActor : Image {

    private var stateTime: Float
    private val entity: Entity
    var entityState: EntityState
    var direction: Direction

    private constructor(entity: Entity, direction: Direction) {
        this.stateTime = Constant.NO_FRAMES
        this.entity = entity
        this.entityState = EntityState.STANDING
        this.direction = direction
        this.entity.send(StateEvent(this.entityState))
        this.entity.send(DirectionEvent(this.direction))

        val keyFrame = this.entity.getAnimation().getKeyFrame(stateTime)
        super.setDrawable(TextureRegionDrawable(keyFrame))
        super.setScaling(Scaling.stretch)
        super.setAlign(Align.center)
        super.setSize(super.getPrefWidth(), super.getPrefHeight())
        super.setVisible(false)
    }

    private constructor(entity: Entity, entityState: EntityState) {
        this.stateTime = Constant.NO_FRAMES
        this.entity = entity
        this.entityState = entityState
        this.direction = Direction.NONE

        val keyFrame = this.entity.getAnimation().getKeyFrame(stateTime)
        super.setDrawable(TextureRegionDrawable(keyFrame))
        super.setScaling(Scaling.stretch)
        super.setAlign(Align.center)
        super.setSize(super.getPrefWidth(), super.getPrefHeight())
        super.setVisible(true)
    }

    companion object {
        fun createCharacter(characterId: String): CutsceneActor {
            val entity = Entity(characterId, InputEmpty(), PhysicsNpc(), GraphicsCutsceneActor(characterId))
            return CutsceneActor(entity, Direction.SOUTH)
        }

        fun createDoor(doorId: String, litSchedule: LitSchedule? = null): CutsceneActor {
            val door = gameData.doors.getDoor(doorId)
            val entity = Entity(doorId, InputEmpty(), PhysicsDoor(door), GraphicsDoor(door, litSchedule))
            return CutsceneActor(entity, EntityState.CLOSED)
        }

        fun createFlame(): CutsceneActor {
            val entity = Entity("flame", InputEmpty(), PhysicsEmpty(), GraphicsFlame())
            return CutsceneActor(entity, EntityState.WALKING)
        }
    }

    override fun act(dt: Float) {
        super.act(dt)
        entity.send(StateEvent(entityState))
        entity.send(DirectionEvent(direction))
        stateTime = getStateTime(dt)
        val region = entity.getAnimation().getKeyFrame(stateTime)
        (drawable as TextureRegionDrawable).region = region
    }

    private fun getStateTime(dt: Float): Float {
        return when (entityState) {
            EntityState.WALKING, EntityState.RUNNING, EntityState.CRAWLING -> (stateTime + dt) % 12
            EntityState.OPENED -> stateTime + dt
            else -> Constant.NO_FRAMES
        }
    }

}
