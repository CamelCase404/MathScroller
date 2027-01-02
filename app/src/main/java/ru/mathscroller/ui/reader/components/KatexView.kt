package ru.mathscroller.ui.reader.components

import android.annotation.SuppressLint
import android.content.Context
import android.view.MotionEvent
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Рендер условия задачи: текст + LaTeX (\( ... \), \[ ... \]) и MathML
 * через KaTeX, лежащий в assets/katex. Всё офлайн, без сети.
 *
 * WebView не скроллит и не потребляет касания — вертикальные свайпы
 * остаются у VerticalPager. Высота сообщается из JS (document.body.scrollHeight).
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun KatexView(
    content: String,
    textColor: Color,
    modifier: Modifier = Modifier,
    minHeight: Dp = 24.dp,
    /** Кегль условия в CSS-пикселях; задаётся настройкой «Размер текста». */
    fontSizePx: Int = 16,
) {
    var heightPx by remember(content) { mutableStateOf<Int?>(null) }
    val html = remember(content, textColor, fontSizePx) {
        buildConditionHtml(content, textColor, fontSizePx)
    }

    val sizedModifier = modifier.then(
        if (heightPx != null) {
            Modifier.height(heightPx!!.dp)
        } else {
            Modifier.defaultMinSize(minHeight = minHeight)
        },
    )

    AndroidView(
        modifier = sizedModifier,
        factory = { context ->
            FormulaWebView(context).apply {
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                overScrollMode = android.view.View.OVER_SCROLL_NEVER
                isVerticalScrollBarEnabled = false
                settings.javaScriptEnabled = true
                settings.allowFileAccess = true
                settings.allowContentAccess = false
                // Высота сообщается из JS сразу после renderMathInElement — без
                // ожидания onPageFinished, иначе при быстрых свайпах карточка
                // пустеет на время рендера формулы.
                addJavascriptInterface(
                    HeightBridge { height -> post { heightPx = height } },
                    HEIGHT_BRIDGE_NAME,
                )
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView, url: String) {
                        view.evaluateJavascript("document.body ? document.body.scrollHeight : 0") { value ->
                            heightPx = value.trim().trim('"').toIntOrNull()
                        }
                    }
                }
            }
        },
        update = { view ->
            if (view.tag != html) {
                view.tag = html
                view.loadDataWithBaseURL(KATEX_BASE_URL, html, "text/html", "UTF-8", null)
            }
        },
    )
}

/** WebView, который не потребляет касания: свайпы листают pager, а не скроллят формулу. */
private class FormulaWebView(context: Context) : WebView(context) {
    override fun onTouchEvent(event: MotionEvent): Boolean = false
}

/**
 * JS-мост для сообщения высоты отрендеренной формулы. Колбэк приходит из
 * WebView-потока — вызывающая сторона переносит его в главный (post).
 */
private class HeightBridge(private val onHeight: (Int) -> Unit) {
    @JavascriptInterface
    fun postHeight(height: Int) {
        onHeight(height)
    }
}

private const val KATEX_BASE_URL = "file:///android_asset/katex/"
private const val HEIGHT_BRIDGE_NAME = "MathScrollerHeight"

private fun buildConditionHtml(content: String, textColor: Color, fontSizePx: Int): String {
    val colorString = String.format(
        "#%02X%02X%02X",
        (textColor.red * 255).toInt(),
        (textColor.green * 255).toInt(),
        (textColor.blue * 255).toInt(),
    )

    return """
        <!DOCTYPE html>
        <html lang="ru">
        <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <link rel="stylesheet" href="katex.min.css">
            <style>
                html, body { margin: 0; padding: 0; background: transparent; }
                body { color: $colorString; font-size: ${fontSizePx}px; line-height: 1.5; word-break: break-word; }
                .katex-display { margin: 8px 0; }
            </style>
        </head>
        <body>
            <div id="condition">${escapeHtml(content)}</div>
            <script src="katex.min.js"></script>
            <script src="contrib/auto-render.min.js"></script>
            <script>
                document.addEventListener("DOMContentLoaded", function () {
                    renderMathInElement(document.getElementById("condition"), {
                        delimiters: [
                            {left: "\\[", right: "\\]", display: true},
                            {left: "\\(", right: "\\)", inline: true}
                        ],
                        throwOnError: false
                    });
                    if (window.${HEIGHT_BRIDGE_NAME}) {
                        window.${HEIGHT_BRIDGE_NAME}.postHeight(document.body.scrollHeight);
                    }
                });
            </script>
        </body>
        </html>
    """.trimIndent()
}

private fun escapeHtml(value: String): String = value
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
