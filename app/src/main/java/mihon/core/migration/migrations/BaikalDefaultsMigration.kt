package mihon.core.migration.migrations

import eu.kanade.domain.ui.UiPreferences
import eu.kanade.domain.ui.model.AppTheme
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext

/**
 * Baikal 1.4.0: Ice and the Baikal visual effects as the look of every install, not only new ones -
 * once, on updating. Anything changed afterwards stays changed.
 */
class BaikalDefaultsMigration : Migration {
    override val version: Float = 138f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        val uiPreferences = migrationContext.get<UiPreferences>() ?: return false
        uiPreferences.appTheme().set(AppTheme.ICE)
        uiPreferences.baikalEffects().set(true)
        uiPreferences.frostedIce().set(true)
        uiPreferences.coverTilt().set(true)
        return true
    }
}
