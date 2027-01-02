package ru.mathscroller.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Доступные темы приложения: динамическая (Material You), AMOLED и 10
 * seed-пресетов. [presetId] — ключ пары light/dark в [ThemePresets].
 * Выбор хранится в AppSettings (DataStore «app_settings»).
 */
enum class AppTheme(val label: String, val presetId: String? = null) {
    DYNAMIC("Material You"),
    AMOLED("AMOLED"),
    INDIGO("Indigo", "indigo"),
    OCEAN("Ocean", "ocean"),
    FOREST("Forest", "forest"),
    SUNSET("Sunset", "sunset"),
    ROSE("Rose", "rose"),
    LAVENDER("Lavender", "lavender"),
    MINT("Mint", "mint"),
    CHERRY("Cherry", "cherry"),
    SLATE("Slate", "slate"),
    SAND("Sand", "sand"),
}

/** Тема-пресет: seed и построенная пара светлая/тёмная. */
data class ThemePreset(
    val id: String,
    val label: String,
    val seed: Color,
    val light: ColorScheme,
    val dark: ColorScheme,
)

/**
 * 10 seed-пресетов и resolver ColorScheme. Палитры строятся [TonalPalette]
 * из seed: primary — сам seed, secondary — тот же оттенок с приглушённой
 * хроматикой, tertiary — сдвиг оттенка на +60°, поверхности — почти
 * нейтральные. Error-роли — стандартный красный M3 во всех темах:
 * семантика «верно/неверно» не должна зависеть от палитры.
 */
object ThemePresets {

    val all: List<ThemePreset> = listOf(
        preset("indigo", "Indigo", Color(0xFF6750A4)),
        preset("ocean", "Ocean", Color(0xFF006A6A)),
        preset("forest", "Forest", Color(0xFF386A20)),
        preset("sunset", "Sunset", Color(0xFF8B5000)),
        preset("rose", "Rose", Color(0xFF984061)),
        preset("lavender", "Lavender", Color(0xFF7D5260)),
        preset("mint", "Mint", Color(0xFF4CAF88)),
        preset("cherry", "Cherry", Color(0xFFB3261E)),
        preset("slate", "Slate", Color(0xFF4A5C92)),
        preset("sand", "Sand", Color(0xFF7A6A4F)),
    )

    fun byId(id: String): ThemePreset? = all.firstOrNull { it.id == id }

    /**
     * ColorScheme для выбранной темы. DYNAMIC — Material You (Android 12+),
     * ниже — fallback indigo. AMOLED — всегда тёмная с чёрными поверхностями.
     */
    fun colorSchemeFor(appTheme: AppTheme, context: Context, dark: Boolean): ColorScheme =
        when (appTheme) {
            AppTheme.DYNAMIC ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                } else {
                    all.first().let { if (dark) it.dark else it.light }
                }

            AppTheme.AMOLED -> amoledDark()

            else -> byId(appTheme.presetId ?: "indigo")
                ?.let { if (dark) it.dark else it.light }
                ?: all.first().let { if (dark) it.dark else it.light }
        }

    /**
     * AMOLED: чёрные поверхности (спека: surface/background — чёрный,
     * surfaceContainer — #0D0D0D). Текстовые роли — из тёмной базовой схемы.
     */
    private fun amoledDark(): ColorScheme = darkColorScheme().copy(
        surface = Color.Black,
        background = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF0A0A0A),
        surfaceContainer = Color(0xFF0D0D0D),
        surfaceContainerHigh = Color(0xFF141414),
        surfaceContainerHighest = Color(0xFF1A1A1A),
        surfaceDim = Color.Black,
        surfaceBright = Color(0xFF1A1A1A),
    )

    private fun preset(id: String, label: String, seed: Color): ThemePreset {
        val palette = TonalPalette.fromSeed(seed)
        return ThemePreset(id, label, seed, lightScheme(palette), darkScheme(palette))
    }

    private fun lightScheme(p: TonalPalette): ColorScheme {
        val secondary = p.derive(chromaFactor = 0.35f)
        val tertiary = p.derive(hueShiftDegrees = 60f, chromaFactor = 0.8f)
        val neutral = p.derive(chromaFactor = 0.06f)
        return lightColorScheme().copy(
            primary = p.tone(40),
            onPrimary = p.tone(100),
            primaryContainer = p.tone(90),
            onPrimaryContainer = p.tone(15),
            inversePrimary = p.tone(80),
            secondary = secondary.tone(40),
            onSecondary = secondary.tone(100),
            secondaryContainer = secondary.tone(90),
            onSecondaryContainer = secondary.tone(15),
            tertiary = tertiary.tone(40),
            onTertiary = tertiary.tone(100),
            tertiaryContainer = tertiary.tone(90),
            onTertiaryContainer = tertiary.tone(15),
            background = neutral.tone(98),
            onBackground = neutral.tone(10),
            surface = neutral.tone(98),
            onSurface = neutral.tone(10),
            surfaceVariant = neutral.tone(90),
            onSurfaceVariant = neutral.tone(30),
            surfaceContainerLowest = neutral.tone(100),
            surfaceContainerLow = neutral.tone(96),
            surfaceContainer = neutral.tone(93),
            surfaceContainerHigh = neutral.tone(90),
            surfaceContainerHighest = neutral.tone(88),
            surfaceDim = neutral.tone(87),
            surfaceBright = neutral.tone(98),
            outline = neutral.tone(50),
            outlineVariant = neutral.tone(80),
            inverseSurface = neutral.tone(20),
            inverseOnSurface = neutral.tone(95),
            scrim = Color.Black,
        )
    }

    private fun darkScheme(p: TonalPalette): ColorScheme {
        val secondary = p.derive(chromaFactor = 0.35f)
        val tertiary = p.derive(hueShiftDegrees = 60f, chromaFactor = 0.8f)
        val neutral = p.derive(chromaFactor = 0.06f)
        return darkColorScheme().copy(
            primary = p.tone(80),
            onPrimary = p.tone(20),
            primaryContainer = p.tone(30),
            onPrimaryContainer = p.tone(90),
            inversePrimary = p.tone(40),
            secondary = secondary.tone(80),
            onSecondary = secondary.tone(20),
            secondaryContainer = secondary.tone(30),
            onSecondaryContainer = secondary.tone(90),
            tertiary = tertiary.tone(80),
            onTertiary = tertiary.tone(20),
            tertiaryContainer = tertiary.tone(30),
            onTertiaryContainer = tertiary.tone(90),
            background = neutral.tone(10),
            onBackground = neutral.tone(90),
            surface = neutral.tone(10),
            onSurface = neutral.tone(90),
            surfaceVariant = neutral.tone(30),
            onSurfaceVariant = neutral.tone(80),
            surfaceContainerLowest = neutral.tone(6),
            surfaceContainerLow = neutral.tone(14),
            surfaceContainer = neutral.tone(16),
            surfaceContainerHigh = neutral.tone(20),
            surfaceContainerHighest = neutral.tone(24),
            surfaceDim = neutral.tone(6),
            surfaceBright = neutral.tone(24),
            outline = neutral.tone(60),
            outlineVariant = neutral.tone(30),
            inverseSurface = neutral.tone(90),
            inverseOnSurface = neutral.tone(20),
            scrim = Color.Black,
        )
    }
}
