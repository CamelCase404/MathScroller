# MathScroller ProGuard rules (R8, release-сборка).
# Библиотеки Coil и kotlinx.serialization поставляют собственные consumer-правила,
# здесь только то, что они не покрывают.

# Атрибуты, нужные serialization-плагину (имена классов/полей для сериализаторов).
-keepattributes *Annotation*, InnerClasses, Signature

# DTO tasks.json: имена полей важны для kotlinx.serialization.
-keepclassmembers class ru.mathscroller.data.mock.** {
    @kotlinx.serialization.SerialName <fields>;
}

# JS-мост KatexView: методы @JavascriptInterface вызываются из JavaScript
# по имени — R8 не должен их переименовывать или удалять.
-keepclassmembers class ru.mathscroller.ui.reader.components.** {
    @android.webkit.JavascriptInterface <methods>;
}
