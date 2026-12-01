package eu.kanade.tachiyomi.data.backup

import android.app.Application
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import eu.kanade.tachiyomi.data.backup.create.CloudBackupCopy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import tachiyomi.core.common.preference.AndroidPreferenceStore
import tachiyomi.domain.backup.service.BackupPreferences
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.addSingleton
import uy.kohesive.injekt.api.get
import java.io.File

/** Backups copied to a file picked in the cloud: written over, not added to. */
@RunWith(RobolectricTestRunner::class)
// The app ships Conscrypt for Android, which can't load on the JVM; nothing here needs TLS.
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34], application = Application::class)
class CloudBackupCopyTest {

    @Test
    fun `each backup is copied over the picked file - and none is, with none picked`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Application>()
        runCatching { Injekt.get<BackupPreferences>() }
            .getOrElse { BackupPreferences(AndroidPreferenceStore(context)).also { Injekt.addSingleton(it) } }
        val preferences = Injekt.get<BackupPreferences>()

        val dir = File(context.cacheDir, "cloud").apply { mkdirs() }
        val backup = File(dir, "backup.tachibk").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val cloud = File(dir, "cloud.tachibk").apply { writeBytes(ByteArray(10) { 9 }) }

        preferences.cloudCopyUri().set("")
        assertFalse("Nothing picked, nothing copied", CloudBackupCopy.copy(context, Uri.fromFile(backup)))

        preferences.cloudCopyUri().set(Uri.fromFile(cloud).toString())
        assertTrue(CloudBackupCopy.copy(context, Uri.fromFile(backup)))
        assertArrayEquals("The cloud file is the backup, no more", byteArrayOf(1, 2, 3), cloud.readBytes())
        assertTrue(preferences.lastCloudCopyTimestamp().get() > 0L)
        preferences.cloudCopyUri().set("")
    }
}
