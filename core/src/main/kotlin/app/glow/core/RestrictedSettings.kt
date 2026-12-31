package app.glow.core

/**
 * From Android 13, an app that did not come from a store can find its access switches greyed out
 * ("Controlled by restricted setting") until the person allows it on the app's info page.
 */
object RestrictedSettings {
    const val FIRST_SDK = 33
    const val PLAY_STORE = "com.android.vending"

    /** Android never tells us that the switch was greyed out, so we help once they came back with it still off. */
    fun showHelp(sdk: Int, installer: String?, cameBackFromSettings: Boolean, accessOn: Boolean): Boolean =
        sdk >= FIRST_SDK && installer != PLAY_STORE && cameBackFromSettings && !accessOn
}
