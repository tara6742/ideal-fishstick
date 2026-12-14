package com.nova.cerebro

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri

/** Entrega trechos para a Nova. Só apps assinados com a mesma chave podem ler (permissão de assinatura). */
class BrainProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? {
        val ctx = context ?: return null
        return when (uri.lastPathSegment) {
            "search" -> {
                val q = selectionArgs?.getOrNull(0) ?: return null
                val k = (selectionArgs.getOrNull(1)?.toIntOrNull() ?: 3).coerceIn(1, 10)
                val c = MatrixCursor(arrayOf("title", "text", "score", "coverage"))
                val hits = Search.search(ctx, q, k)
                if (hits.none { it.coverage >= 0.5 }) Doubts.add(ctx, q)
                for (h in hits) c.addRow(arrayOf<Any>(h.title, h.text, h.score, h.coverage))
                c
            }
            "research" -> {
                val q = selectionArgs?.getOrNull(0) ?: return null
                val k = (selectionArgs.getOrNull(1)?.toIntOrNull() ?: 3).coerceIn(1, 10)
                val c = MatrixCursor(arrayOf("title", "text", "score", "coverage"))
                for (h in Research.answer(ctx, q, k)) c.addRow(arrayOf<Any>(h.title, h.text, h.score, h.coverage))
                c
            }
            "stats" -> {
                val db = BrainDb.get(ctx)
                val c = MatrixCursor(arrayOf("passages", "pages", "pending", "bytes", "vocab"))
                c.addRow(arrayOf<Any>(db.passages(), db.pages(), db.pending(), db.bytes(), Neural.vocabSize(ctx)))
                c
            }
            else -> null
        }
    }

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
