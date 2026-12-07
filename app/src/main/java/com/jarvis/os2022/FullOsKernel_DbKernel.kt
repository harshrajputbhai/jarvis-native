package com.jarvis.os2022

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Debug
import android.os.StatFs
import java.io.File

class JarvisFtsDbHelper(ctx: Context) : SQLiteOpenHelper(ctx, "jarvis_2022_fts_kernel.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS fts_docs USING fts4(tag, title, body, tokenize=unicode61)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS fts_docs")
        onCreate(db)
    }
}

object FullOsKernelDbKernel {
    @Volatile private var helper: JarvisFtsDbHelper? = null

    private fun db(ctx: Context): JarvisFtsDbHelper {
        val existing = helper
        if (existing != null) return existing
        val created = JarvisFtsDbHelper(ctx.applicationContext)
        helper = created
        return created
    }

    fun dbPut(ctx: Context, tag: String, title: String, body: String): String {
        val t = tag.trim().ifEmpty { "note" }
        val ttl = title.trim().ifEmpty { "untitled" }
        val b = body.trim()
        if (b.isEmpty()) return "Usage: db put <tag> | <title> | <body>"
        val wdb = db(ctx).writableDatabase
        val cv = ContentValues().apply {
            put("tag", t)
            put("title", ttl)
            put("body", b)
        }
        val rowId = wdb.insert("fts_docs", null, cv)
        return "[SQLite FTS Kernel] Indexed rowid=$rowId | tag=$t | title=$ttl (${b.length} chars)"
    }

    fun dbSearch(ctx: Context, query: String): String {
        val q = query.trim()
        if (q.isEmpty()) return "Usage: db search <fts_query>"
        val rdb = db(ctx).readableDatabase
        val hits = mutableListOf<String>()
        val safeMatch = q.replace("\"", " ").trim()
        runCatching {
            rdb.rawQuery(
                "SELECT docid, tag, title, substr(body, 1, 140) FROM fts_docs WHERE fts_docs MATCH ? LIMIT 25",
                arrayOf(safeMatch)
            ).use { c ->
                while (c.moveToNext()) {
                    hits.add("#${c.getLong(0)} [${c.getString(1)}] ${c.getString(2)} -> ${c.getString(3)}")
                }
            }
        }
        if (hits.isEmpty()) {
            rdb.rawQuery(
                "SELECT docid, tag, title, substr(body, 1, 140) FROM fts_docs WHERE body LIKE ? OR title LIKE ? LIMIT 25",
                arrayOf("%$q%", "%$q%")
            ).use { c ->
                while (c.moveToNext()) {
                    hits.add("#${c.getLong(0)} [${c.getString(1)}] ${c.getString(2)} -> ${c.getString(3)}")
                }
            }
        }
        if (hits.isEmpty()) return "[SQLite FTS Search '$q'] 0 hits."
        return "[SQLite FTS Search '$q' (${hits.size} hits)]\n" + hits.joinToString("\n")
    }

    fun dbSyncWorkspace(ctx: Context): String {
        val ws = PowerOsEngine.localWorkspaceDir(ctx)
        val wdb = db(ctx).writableDatabase
        var indexed = 0
        wdb.beginTransaction()
        try {
            wdb.delete("fts_docs", "tag = ?", arrayOf("ws_sync"))
            ws.walkTopDown()
                .filter { it.isFile && it.length() in 1L..262144L }
                .take(500)
                .forEach { f ->
                    val content = runCatching { f.readText(Charsets.UTF_8) }.getOrNull()
                    if (!content.isNullOrBlank()) {
                        val cv = ContentValues().apply {
                            put("tag", "ws_sync")
                            put("title", f.relativeTo(ws).path)
                            put("body", content.take(16384))
                        }
                        wdb.insert("fts_docs", null, cv)
                        indexed++
                    }
                }
            wdb.setTransactionSuccessful()
        } finally {
            wdb.endTransaction()
        }
        return "[SQLite FTS Workspace Sync] Indexed $indexed workspace files into jarvis_2022_fts_kernel.db"
    }

    fun dbStats(ctx: Context): String {
        val rdb = db(ctx).readableDatabase
        var rows = 0L
        rdb.rawQuery("SELECT count(*) FROM fts_docs", null).use { c ->
            if (c.moveToFirst()) rows = c.getLong(0)
        }
        val dbFile = ctx.getDatabasePath("jarvis_2022_fts_kernel.db")
        val sz = if (dbFile.exists()) dbFile.length() else 0L
        return "[SQLite FTS Kernel Stats] indexed_docs=$rows | db_bytes=$sz | engine=FTS4_UNICODE61"
    }

    fun sysTop(ctx: Context): String {
        val rt = Runtime.getRuntime()
        val jvmUsedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)
        val jvmMaxMb = rt.maxMemory() / (1024 * 1024)
        val nativeMb = Debug.getNativeHeapAllocatedSize() / (1024 * 1024)
        val threads = Thread.activeCount()
        val ws: File = PowerOsEngine.localWorkspaceDir(ctx)
        val sf = StatFs(ws.absolutePath)
        val availGb = (sf.availableBytes.toDouble() / (1024.0 * 1024.0 * 1024.0))
        val totalGb = (sf.totalBytes.toDouble() / (1024.0 * 1024.0 * 1024.0))
        return """
[JARVIS 2022 REAL-TIME SYSTEM PROFILER (sys top)]
JVM Heap   : ${jvmUsedMb}MB / ${jvmMaxMb}MB | Native Heap: ${nativeMb}MB | Threads: $threads
Storage    : free=${"%.2f".format(availGb)}GB / total=${"%.2f".format(totalGb)}GB
1B King    : PRIMARY SOVEREIGN | Env=${EnvMatrixEngine.activeEnv(ctx)} | Master=${FullOsKernel.getMasterPower(ctx)}/100
${dbStats(ctx)}
""".trimIndent()
    }

    fun runBlueprint(ctx: Context, name: String): String {
        return when (name.trim().lowercase()) {
            "titan" -> {
                val c = FullOsKernelGlobalKing.kingCrown(ctx, "AUTO")
                val s = AtomConfig.seedMicroAtoms(ctx, "stark")
                val p = FullOsKernelEthSecPkg.pkgBootstrap(ctx)
                val d = dbSyncWorkspace(ctx)
                "[BLUEPRINT: TITAN ENGAGED]\n$c\n$s\n$p\n$d"
            }
            "kernel_dev" -> {
                val c = FullOsKernelGlobalKing.kingCrown(ctx, "PC")
                val s = AtomConfig.seedMicroAtoms(ctx, "pc")
                val d = dbSyncWorkspace(ctx)
                "[BLUEPRINT: KERNEL_DEV ENGAGED]\n$c\n$s\n$d"
            }
            "fortress" -> {
                val c = FullOsKernelGlobalKing.kingCrown(ctx, "AUTO")
                val a = FullOsKernel.secAudit(ctx)
                val h = FullOsKernelHyper.osHeal(ctx)
                "[BLUEPRINT: FORTRESS ENGAGED]\n$c\n$a\n$h"
            }
            else -> "Usage: blueprint <titan|kernel_dev|fortress>"
        }
    }
}
