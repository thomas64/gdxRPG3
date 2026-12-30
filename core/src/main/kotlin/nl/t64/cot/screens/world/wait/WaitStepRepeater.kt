package nl.t64.cot.screens.world.wait


private const val SECONDS_BEFORE_REPEATING = 0.4f

internal class WaitStepRepeater(
    private val takeStep: (WaitStep) -> Unit
) {
    private var heldStep: WaitStep? = null
    private var heldSeconds: Float = 0f
    private var unfinishedSteps: Float = 0f

    fun press(step: WaitStep) {
        heldStep = step
        heldSeconds = 0f
        unfinishedSteps = 0f
        takeStep.invoke(step)
    }

    fun release(step: WaitStep) {
        if (heldStep == step) {
            stop()
        }
    }

    fun stop() {
        heldStep = null
    }

    fun update(dt: Float) {
        val step: WaitStep = heldStep ?: return
        heldSeconds += dt
        if (heldSeconds > SECONDS_BEFORE_REPEATING) {
            repeatStep(step, dt)
        }
    }

    private fun repeatStep(step: WaitStep, dt: Float) {
        unfinishedSteps += step.getStepsPerSecond(heldSeconds - SECONDS_BEFORE_REPEATING) * dt
        val finishedSteps: Int = unfinishedSteps.toInt()
        unfinishedSteps -= finishedSteps
        repeat(finishedSteps) { heldStep?.let { takeStep.invoke(it) } }
    }

}
