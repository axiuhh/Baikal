package eu.kanade.tachiyomi.data.backup.create

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import logcat.LogPriority
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.backup.service.BackupPreferences
import tachiyomi.domain.storage.service.StorageManager
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.time.Instant

/*
 * Backups somewhere else too: a file the user picked with the system's picker - in Google Drive,
 * Dropbox, OneDrive, anything that offers files - overwritten with each automatic backup. Off until
 * one's picked.
 */
object CloudBackupCopy {

    private val preferences: BackupPreferences get() = Injekt.get()

    /** The file backups are copied to, or null for none. */
    fun target(): Uri? = preferences.cloudCopyUri().get().takeIf { it.isNotBlank() }?.toUri()

    /** Copies [backup] over the picked file; false where there's none, or it couldn't be written. */
    suspend fun copy(context: Context, backup: Uri): Boolean = withIOContext {
        val target = target() ?: return@withIOContext false
        try {
            val input = context.contentResolver.openInputStream(backup) ?: return@withIOContext false
            // "wt": written over from the start, not appended to.
            val output = context.contentResolver.openOutputStream(target, "wt") ?: return@withIOContext false
            input.use { from -> output.use { to -> from.copyTo(to) } }
            preferences.lastCloudCopyTimestamp().set(Instant.now().toEpochMilli())
            true
        } catch (e: Exception) {
            logcat(LogPriority.WARN, e) { "Couldn't copy the backup to the cloud" }
            false
        }
    }

    /** Copies the newest automatic backup over the picked file, there being one. */
    suspend fun copyLatest(context: Context): Boolean {
        val latest = withIOContext {
            Injekt.get<StorageManager>().getAutomaticBackupsDirectory()
                ?.listFiles { _, name -> name.endsWith(".tachibk") }
                .orEmpty()
                .maxByOrNull { it.name.orEmpty() }
        } ?: return false
        return copy(context, latest.uri)
    }
}
