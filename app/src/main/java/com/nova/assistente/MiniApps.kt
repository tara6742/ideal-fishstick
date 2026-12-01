package com.nova.assistente

import android.content.Context
import java.io.File
import java.text.Normalizer

/** Mini apps: páginas HTML que a Nova programa e que ficam salvas no aparelho. */
object MiniApps {

    private fun dir(ctx: Context): File = File(ctx.filesDir, "miniapps").apply { mkdirs() }

    fun safe(name: String): String =
        Normalizer.normalize(name.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifEmpty { "app" }
            .take(40)

    fun save(ctx: Context, name: String, html: String): String {
        val n = safe(name)
        File(dir(ctx), "$n.html").writeText(html)
        return n
    }

    fun list(ctx: Context): List<String> =
        dir(ctx).listFiles { f -> f.extension == "html" }
            ?.map { it.nameWithoutExtension }
            ?.sorted()
            ?: emptyList()

    fun read(ctx: Context, name: String): String? {
        val f = File(dir(ctx), safe(name) + ".html")
        return if (f.exists()) f.readText() else null
    }

    fun find(ctx: Context, spoken: String): String? {
        val q = safe(spoken)
        val all = list(ctx)
        return all.firstOrNull { it == q } ?: all.firstOrNull { it.contains(q) || q.contains(it) }
    }
}
