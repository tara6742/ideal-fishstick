package com.nova.cerebro

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.File

class Hit(val title: String, val text: String, val score: Double, val coverage: Double)

/** Um trecho e, se existir, o trecho seguinte do mesmo artigo. Usado para treinar a camada extra da rede neural. */
class PairRow(val title: String, val a: String, val b: String?)

/** Banco do cérebro: trechos de texto com busca rápida (FTS), lista de assuntos para estudar e controle de repetidos. */
class BrainDb private constructor(ctx: Context) : SQLiteOpenHelper(ctx.applicationContext, "cerebro.db", null, 1) {

    companion object {
        @Volatile
        private var inst: BrainDb? = null

        fun get(ctx: Context): BrainDb = inst ?: synchronized(this) { inst ?: BrainDb(ctx).also { inst = it } }
    }

    private val dfCache = HashMap<String, Int>()
    private var nCache = 0
    private var nCacheAt = 0L

    override fun onCreate(db: SQLiteDatabase) {
        try {
            db.execSQL("CREATE VIRTUAL TABLE kb USING fts4(title, text, tokenize=unicode61 \"remove_diacritics=1\")")
        } catch (e: Exception) {
            db.execSQL("CREATE VIRTUAL TABLE kb USING fts4(title, text)")
        }
        db.execSQL("CREATE TABLE pages(title TEXT PRIMARY KEY, src TEXT, ts INTEGER)")
        db.execSQL("CREATE TABLE queue(title TEXT PRIMARY KEY, depth INTEGER, state INTEGER)")
        db.execSQL("CREATE TABLE seen(h INTEGER PRIMARY KEY)")
    }

    override fun onUpgrade(db: SQLiteDatabase, o: Int, n: Int) {}

    private fun scalar(sql: String, args: Array<String>? = null): Long {
        val c = readableDatabase.rawQuery(sql, args)
        return try { if (c.moveToFirst()) c.getLong(0) else 0L } finally { c.close() }
    }

    fun passages(): Int = scalar("SELECT count(*) FROM kb").toInt()
    fun pages(): Int = scalar("SELECT count(*) FROM pages").toInt()
    fun pending(): Int = scalar("SELECT count(*) FROM queue WHERE state=0").toInt()
    fun hasPage(title: String): Boolean = scalar("SELECT count(*) FROM pages WHERE title=?", arrayOf(title)) > 0
    fun bytes(): Long = try { File(readableDatabase.path).length() } catch (e: Exception) { 0L }

    /** Guarda trechos novos (ignora os repetidos). Devolve quantos entraram. */
    @Synchronized
    fun addPassages(title: String, src: String, list: List<String>): Int {
        val db = writableDatabase
        var n = 0
        db.beginTransaction()
        try {
            val seen = db.compileStatement("INSERT OR IGNORE INTO seen(h) VALUES(?)")
            for (p in list) {
                if (p.length < 25) continue
                seen.clearBindings()
                seen.bindLong(1, p.hashCode().toLong() * 31L + p.length)
                if (seen.executeUpdateDelete() == 0) continue
                val cv = ContentValues()
                cv.put("title", title)
                cv.put("text", p)
                db.insert("kb", null, cv)
                n++
            }
            db.execSQL("INSERT OR REPLACE INTO pages(title, src, ts) VALUES(?,?,?)", arrayOf<Any>(title, src, System.currentTimeMillis()))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return n
    }

    @Synchronized
    fun enqueue(titles: List<String>, depth: Int) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (t in titles) {
                val s = t.trim()
                if (s.isEmpty()) continue
                db.execSQL("INSERT OR IGNORE INTO queue(title, depth, state) SELECT ?, ?, 0 WHERE NOT EXISTS (SELECT 1 FROM pages WHERE title=?)", arrayOf<Any>(s, depth, s))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun nextQueued(): Pair<String, Int>? {
        val c = readableDatabase.rawQuery("SELECT title, depth FROM queue WHERE state=0 ORDER BY depth, rowid LIMIT 1", null)
        return try { if (c.moveToFirst()) Pair(c.getString(0), c.getInt(1)) else null } finally { c.close() }
    }

    fun done(title: String, state: Int) {
        writableDatabase.execSQL("UPDATE queue SET state=? WHERE title=?", arrayOf<Any>(state, title))
    }

    /** Trechos sorteados com o trecho seguinte do mesmo artigo (quando tem). */
    fun samplePairs(limit: Int): List<PairRow> {
        val out = ArrayList<PairRow>()
        val c = readableDatabase.rawQuery(
            "SELECT a.title, a.text, (SELECT b.text FROM kb b WHERE b.docid = a.docid + 1 AND b.title = a.title) FROM kb a ORDER BY random() LIMIT $limit", null)
        try {
            while (c.moveToNext()) out.add(PairRow(c.getString(0), c.getString(1), if (c.isNull(2)) null else c.getString(2)))
        } finally { c.close() }
        return out
    }

    /** Textos para treinar a rede neural. */
    fun sample(limit: Int): List<String> {
        val out = ArrayList<String>()
        val c = readableDatabase.rawQuery("SELECT text FROM kb ORDER BY random() LIMIT $limit", null)
        try { while (c.moveToNext()) out.add(c.getString(0)) } finally { c.close() }
        return out
    }

    @Synchronized
    fun clear() {
        val db = writableDatabase
        db.execSQL("DELETE FROM kb")
        db.execSQL("DELETE FROM pages")
        db.execSQL("DELETE FROM queue")
        db.execSQL("DELETE FROM seen")
        dfCache.clear()
        try { db.execSQL("VACUUM") } catch (e: Exception) { }
    }

    private fun totalN(): Int {
        val now = System.currentTimeMillis()
        if (now - nCacheAt > 30_000) { nCache = passages().coerceAtLeast(1); nCacheAt = now }
        return nCache
    }

    private fun df(t: String): Int = dfCache.getOrPut(t) {
        val q = if (t.length >= 4) "$t*" else t
        scalar("SELECT count(*) FROM (SELECT 1 FROM kb WHERE kb MATCH ? LIMIT 5000)", arrayOf(q)).toInt()
    }

    private fun candidates(match: String, limit: Int): List<Pair<String, String>> {
        val out = ArrayList<Pair<String, String>>()
        val c = try { readableDatabase.rawQuery("SELECT title, text FROM kb WHERE kb MATCH ? LIMIT $limit", arrayOf(match)) } catch (e: Exception) { return out }
        try { while (c.moveToNext()) out.add(Pair(c.getString(0), c.getString(1))) } finally { c.close() }
        return out
    }

    /** Busca por palavras-chave (parte "clássica"). A rede neural refina depois, em Search.kt. */
    fun keywordSearch(question: String, limit: Int): List<Hit> {
        val qs = Txt.tokens(question).distinct().take(8)
        if (qs.isEmpty()) return emptyList()
        fun q(op: String) = qs.joinToString(" $op ") { if (it.length >= 4) "$it*" else it }
        var cand = candidates(q("AND"), 120)
        if (cand.size < 12) cand = (cand + candidates(q("OR"), 250)).distinctBy { it.second }
        if (cand.isEmpty()) return emptyList()
        val n = totalN().toDouble()
        val idf = HashMap<String, Double>()
        for (t in qs) idf[t] = Math.log(1.0 + n / (1.0 + df(t)))
        val total = idf.values.sum()
        val hits = ArrayList<Hit>()
        for ((title, text) in cand) {
            val tokens = Txt.tokens(text).toHashSet()
            val titleTokens = Txt.tokens(title).toHashSet()
            fun has(set: Set<String>, t: String) = t in set || (t.length >= 4 && set.any { it.startsWith(t) })
            var s = 0.0
            var m = 0
            for (t in qs) if (has(tokens, t) || has(titleTokens, t)) { s += idf[t] ?: 0.0; m++ }
            if (m == 0) continue
            val cov = s / total
            val bonus = if (qs.any { has(titleTokens, it) }) 1.0 else 0.0
            val ok = if (qs.size == 1) bonus > 0 else m >= 2
            hits.add(Hit(title, text, s + bonus, if (ok) cov else 0.0))
        }
        return hits.sortedByDescending { it.score }.take(limit)
    }
}
