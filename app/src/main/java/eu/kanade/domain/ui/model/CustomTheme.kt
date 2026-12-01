package eu.kanade.domain.ui.model

import dev.icerock.moko.resources.StringResource
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put
import tachiyomi.i18n.aniyomi.AYMR

/**
 * A theme someone made: their colours, and how boldly to use them. Every colour but the main one
 * can be left to follow from it. Settings > Appearance > Theme.
 */
data class CustomTheme(
    val id: Long,
    val name: String,
    /** The main colour, as ARGB: buttons, highlights, the selected tab. */
    val primary: Int,
    /** The second colour, or null to follow from the main one. */
    val secondary: Int? = null,
    /** The accent colour, or null to follow from the main one. */
    val tertiary: Int? = null,
    /** What backgrounds and surfaces are tinted with, or null to follow from the main colour. */
    val neutral: Int? = null,
    val style: CustomThemeStyle = CustomThemeStyle.BALANCED,
) {
    companion object {
        private const val ID = "id"
        private const val NAME = "name"
        private const val PRIMARY = "primary"
        private const val SECONDARY = "secondary"
        private const val TERTIARY = "tertiary"
        private const val NEUTRAL = "neutral"
        private const val STYLE = "style"

        /** Every custom theme, as the preference keeps them. */
        fun serialize(themes: List<CustomTheme>): String = buildJsonArray {
            themes.forEach { theme ->
                add(
                    buildJsonObject {
                        put(ID, theme.id)
                        put(NAME, theme.name)
                        put(PRIMARY, theme.primary)
                        theme.secondary?.let { put(SECONDARY, it) }
                        theme.tertiary?.let { put(TERTIARY, it) }
                        theme.neutral?.let { put(NEUTRAL, it) }
                        put(STYLE, theme.style.name)
                    },
                )
            }
        }.toString()

        /** The custom themes in [value] - none, should it not read. */
        fun deserialize(value: String): List<CustomTheme> = try {
            (Json.parseToJsonElement(value) as? JsonArray).orEmpty().mapNotNull { element ->
                val json = element.jsonObject
                CustomTheme(
                    id = json.getValue(ID).jsonPrimitive.long,
                    name = json.getValue(NAME).jsonPrimitive.content,
                    primary = json.getValue(PRIMARY).jsonPrimitive.int,
                    secondary = json.intOrNull(SECONDARY),
                    tertiary = json.intOrNull(TERTIARY),
                    neutral = json.intOrNull(NEUTRAL),
                    style = json[STYLE]?.jsonPrimitive?.content
                        ?.let { name -> CustomThemeStyle.entries.firstOrNull { it.name == name } }
                        ?: CustomThemeStyle.BALANCED,
                )
            }
        } catch (_: Exception) {
            emptyList()
        }

        private fun JsonObject.intOrNull(key: String): Int? = this[key]?.jsonPrimitive?.intOrNull
    }
}

/** How a custom theme uses its colours. */
enum class CustomThemeStyle(val titleRes: StringResource) {
    /** Calm, with the main colour in its place: Material You's usual. */
    BALANCED(AYMR.strings.custom_theme_style_balanced),

    /** More colour throughout. */
    VIBRANT(AYMR.strings.custom_theme_style_vibrant),

    /** Playful: the colours shifted round for contrast. */
    EXPRESSIVE(AYMR.strings.custom_theme_style_expressive),

    /** As close to the colours picked as stays readable. */
    FAITHFUL(AYMR.strings.custom_theme_style_faithful),
}
