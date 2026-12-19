package me.alpha432.oxevy.gui

/**
 * The "ClickGUI" is the client's module list hosted in the Oxevy UI.
 * Right Shift opens it; while a vanilla screen is open we remember it so
 * closing the UI returns to that screen.
 */
object ClickGui {
    fun open() {
        OxevyUiIntegration.openClickGui()
    }
}
