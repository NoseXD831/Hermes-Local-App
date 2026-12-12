package com.hermeslocal.app.ui.common

import android.widget.TextView
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import io.noties.markwon.Markwon
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.html.HtmlPlugin

/**
 * Renderiza Markdown usando Markwon, el mismo enfoque que RikkaHub usa para su chat (ver
 * ARCHITECTURE.md §1). Se usa AndroidView porque Markwon trabaja sobre un TextView
 * clásico; no existe (aún) un renderer de Markdown puro-Compose igual de completo.
 *
 * Nota: el resaltado de sintaxis de bloques de código (vía Prism4j) requiere un paso de
 * generación de código con un procesador de anotaciones aparte; se deja como mejora
 * futura documentada en CHANGELOG.md. Por ahora los bloques de código se ven con el
 * estilo monoespaciado por defecto de Markwon, que ya distingue visualmente el código
 * del texto normal.
 */
@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
) {
    val context = LocalContext.current
    val markwon = remember(context) {
        Markwon.builder(context)
            .usePlugin(HtmlPlugin.create())
            .usePlugin(TablePlugin.create(context))
            .build()
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx -> TextView(ctx).apply { setTextColor(color.toArgb()) } },
        update = { textView ->
            textView.setTextColor(color.toArgb())
            markwon.setMarkdown(textView, markdown)
        },
    )
}
