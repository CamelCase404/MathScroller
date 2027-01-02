package ru.mathscroller.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

/**
 * Упрощённый генератор tonal-палитры из seed-цвета — аналог TonalPalette из
 * Material Color Utilities, но на OKLab вместо HCT (без внешних зависимостей).
 *
 * Тон — шкала светлоты M3 0..100 (0 — чёрный, 100 — белый). Оттенок seed
 * сохраняется на всех тонах; хроматика гасится у краёв шкалы и при выходе
 * из sRGB-гаммуты (итеративное уменьшение до попадания в гаммуту).
 */
class TonalPalette private constructor(
    private val hueAngle: Float,
    private val chroma: Float,
) {
    /** Цвет на тоне M3 t (0 — чёрный, 100 — белый). */
    fun tone(t: Int): Color {
        val targetL = t.coerceIn(0, 100) / 100f
        var c = chroma * edgeChromaScale(targetL)
        repeat(GAMUT_RETRIES) {
            oklabToColor(targetL, c * cos(hueAngle), c * sin(hueAngle))
                ?.let { return it }
            c *= GAMUT_SHRINK
        }
        // Хроматику не удалось уместить в гаммуту — ахроматический серый:
        // OKLab(L, 0, 0) всегда в гаммуте и даёт r = g = b = L³ (в линеарном).
        val gray = linearToSrgb(targetL * targetL * targetL)
        return Color(gray, gray, gray)
    }

    /**
     * Производная палитра: сдвиг оттенка (градусы) и коэффициент хроматики —
     * так строятся secondary (приглушённый), tertiary (+60°) и neutral.
     */
    fun derive(hueShiftDegrees: Float = 0f, chromaFactor: Float = 1f): TonalPalette =
        TonalPalette(
            hueAngle = hueAngle + hueShiftDegrees * DEGREES_TO_RADIANS,
            chroma = chroma * chromaFactor,
        )

    companion object {
        private const val GAMUT_RETRIES = 12
        private const val GAMUT_SHRINK = 0.8f
        private const val DEGREES_TO_RADIANS = 0.017453292f

        fun fromSeed(seed: Color): TonalPalette {
            val (_, a, b) = colorToOklab(seed)
            return TonalPalette(atan2(b, a), hypot(a, b))
        }

        /** Хроматика гасится у краёв шкалы: тон 0/100 обязан быть чёрным/белым. */
        private fun edgeChromaScale(targetL: Float): Float {
            val distanceFromMiddle = abs(targetL - 0.5f) * 2f
            return ((1f - distanceFromMiddle) * 4f).coerceIn(0.05f, 1f)
        }
    }
}

// --- Конверсии OKLab <-> sRGB (матрицы Оттоссона) ---

private const val GAMUT_MARGIN = 0.002f

private fun colorToOklab(color: Color): Triple<Float, Float, Float> {
    val r = srgbToLinear(color.red)
    val g = srgbToLinear(color.green)
    val b = srgbToLinear(color.blue)
    val l = 0.4122214708f * r + 0.5363325363f * g + 0.0514459929f * b
    val m = 0.2119034982f * r + 0.6806995451f * g + 0.1073969566f * b
    val s = 0.0883024619f * r + 0.2817188376f * g + 0.6299787005f * b
    val l_ = cbrt(l)
    val m_ = cbrt(m)
    val s_ = cbrt(s)
    return Triple(
        0.2104542553f * l_ + 0.7936177850f * m_ - 0.0040720468f * s_,
        1.9779984977f * l_ - 2.4285922050f * m_ + 0.4505937073f * s_,
        0.0259040371f * l_ + 0.7827717662f * m_ - 0.8086757660f * s_,
    )
}

/** Возвращает null, если цвет не помещается в sRGB-гаммуту. */
private fun oklabToColor(l: Float, a: Float, b: Float): Color? {
    val l_ = l + 0.3963377774f * a + 0.2158037573f * b
    val m_ = l - 0.1055613458f * a - 0.0638541728f * b
    val s_ = l - 0.0894841775f * a - 1.2914855480f * b
    val lc = l_ * l_ * l_
    val mc = m_ * m_ * m_
    val sc = s_ * s_ * s_
    val r = 4.0767416621f * lc - 3.3077115913f * mc + 0.2309699292f * sc
    val g = -1.2684380046f * lc + 2.6097574011f * mc - 0.3413193965f * sc
    val b2 = -0.0041960863f * lc - 0.7034186344f * mc + 1.7076147010f * sc
    if (r < -GAMUT_MARGIN || r > 1f + GAMUT_MARGIN ||
        g < -GAMUT_MARGIN || g > 1f + GAMUT_MARGIN ||
        b2 < -GAMUT_MARGIN || b2 > 1f + GAMUT_MARGIN
    ) {
        return null
    }
    return Color(
        linearToSrgb(r.coerceIn(0f, 1f)),
        linearToSrgb(g.coerceIn(0f, 1f)),
        linearToSrgb(b2.coerceIn(0f, 1f)),
    )
}

private fun srgbToLinear(channel: Float): Float {
    val c = channel.coerceIn(0f, 1f)
    return if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
}

private fun linearToSrgb(channel: Float): Float {
    val c = channel.coerceIn(0f, 1f)
    return if (c <= 0.0031308f) 12.92f * c else 1.055f * c.pow(1f / 2.4f) - 0.055f
}

private fun cbrt(value: Float): Float = Math.cbrt(value.toDouble()).toFloat()
