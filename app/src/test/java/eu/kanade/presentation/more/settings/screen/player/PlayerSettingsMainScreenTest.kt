package eu.kanade.presentation.more.settings.screen.player

import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.ObjectOutputStream

/** Screens are saved with the app's state when it goes to the background: this one can be. */
class PlayerSettingsMainScreenTest {

    @Test
    fun `the player settings screen can be saved`() {
        // Threw NotSerializableException - and crashed the app - while it kept its list of entries.
        ObjectOutputStream(ByteArrayOutputStream()).use {
            it.writeObject(PlayerSettingsMainScreen(mainSettings = true))
        }
    }
}
