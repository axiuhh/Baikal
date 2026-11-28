package eu.kanade.presentation.theme.colorscheme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Baikal's own theme: the frozen lake. Snow-white surfaces with Baikal blue by day; deep
 * lake-at-night navy with glacier cyan in the dark. Matches the seal's icon and splash.
 */
internal object IceColorScheme : BaseColorScheme() {

    override val darkScheme = darkColorScheme(
        primary = Color(0xFF8FD3F0),
        onPrimary = Color(0xFF00344A),
        primaryContainer = Color(0xFF134A62),
        onPrimaryContainer = Color(0xFFCBEBFA),
        inversePrimary = Color(0xFF0B4F6C),
        secondary = Color(0xFFA9CDE0), // Unread badge
        onSecondary = Color(0xFF0D3344), // Unread badge text
        secondaryContainer = Color(0xFF2A4A5A), // Navigation bar selector pill & progress indicator (remaining)
        onSecondaryContainer = Color(0xFFCFE8F5), // Navigation bar selector icon
        tertiary = Color(0xFF7FD6D0), // Downloaded badge
        onTertiary = Color(0xFF003734), // Downloaded badge text
        tertiaryContainer = Color(0xFF1E4F4C),
        onTertiaryContainer = Color(0xFFB9F2EC),
        background = Color(0xFF0A1A23),
        onBackground = Color(0xFFDCEBF3),
        surface = Color(0xFF0A1A23),
        onSurface = Color(0xFFDCEBF3),
        surfaceVariant = Color(0xFF23394A), // Navigation bar background (ThemePrefWidget)
        onSurfaceVariant = Color(0xFFB8CBD6),
        surfaceTint = Color(0xFF8FD3F0),
        inverseSurface = Color(0xFFDCEBF3),
        inverseOnSurface = Color(0xFF14262F),
        outline = Color(0xFF7E97A5),
        outlineVariant = Color(0xFF3A5262),
        surfaceContainerLowest = Color(0xFF06131A),
        surfaceContainerLow = Color(0xFF0F222C),
        surfaceContainer = Color(0xFF132732),
        surfaceContainerHigh = Color(0xFF1A303C),
        surfaceContainerHighest = Color(0xFF213846), // Navigation bar background
    )

    override val lightScheme = lightColorScheme(
        primary = Color(0xFF0B4F6C),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFC8E6F5),
        onPrimaryContainer = Color(0xFF002233),
        inversePrimary = Color(0xFF8FD3F0),
        secondary = Color(0xFF3E6A80), // Unread badge
        onSecondary = Color(0xFFFFFFFF), // Unread badge text
        secondaryContainer = Color(0xFFD3E9F5), // Navigation bar selector pill & progress indicator (remaining)
        onSecondaryContainer = Color(0xFF0B3A50), // Navigation bar selector icon
        tertiary = Color(0xFF2F7F86), // Downloaded badge
        onTertiary = Color(0xFFFFFFFF), // Downloaded badge text
        tertiaryContainer = Color(0xFFC4ECEC),
        onTertiaryContainer = Color(0xFF002022),
        background = Color(0xFFF4F9FC),
        onBackground = Color(0xFF102028),
        surface = Color(0xFFF4F9FC),
        onSurface = Color(0xFF102028),
        surfaceVariant = Color(0xFFDCE8EF), // Navigation bar background (ThemePrefWidget)
        onSurfaceVariant = Color(0xFF3F5560),
        surfaceTint = Color(0xFF0B4F6C),
        inverseSurface = Color(0xFF253A45),
        inverseOnSurface = Color(0xFFE7F3F9),
        outline = Color(0xFF6F8794),
        outlineVariant = Color(0xFFBFD1DB),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFEDF5F9),
        surfaceContainer = Color(0xFFE6F0F5), // Navigation bar background
        surfaceContainerHigh = Color(0xFFE0EBF1),
        surfaceContainerHighest = Color(0xFFDAE6ED),
    )
}
