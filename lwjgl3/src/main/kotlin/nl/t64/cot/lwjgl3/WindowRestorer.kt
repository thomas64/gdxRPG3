package nl.t64.cot.lwjgl3

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Window
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3WindowAdapter


class WindowRestorer : Lwjgl3WindowAdapter() {

    private lateinit var window: Lwjgl3Window

    override fun created(window: Lwjgl3Window) {
        this.window = window
    }

    fun undoMaximize() {
        window.restoreWindow()
    }

}
