package com.thumbmiles.app.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate

data class AppTotal(val packageName: String, val meters: Double, val reels: Int)
data class DayTotal(
    val day: LocalDate,
    val meters: Double,
    val reels: Int,
    val screenMillis: Long = 0,
    /** Time spent on reels, counted from one swipe to the next. */
    val reelMillis: Long = 0,
    val longestStreak: Int = 0,
)

/** Daily totals per app, and each day's screen time, reel time and longest streak. Individual scrolls are never stored. */
class ScrollDatabase(context: Context) : SQLiteOpenHelper(context, "scroll.db", null, 3) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE scroll (
                day TEXT NOT NULL,
                package TEXT NOT NULL,
                meters REAL NOT NULL,
                reels INTEGER NOT NULL,
                PRIMARY KEY (day, package)
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE TABLE screen (day TEXT PRIMARY KEY NOT NULL, millis INTEGER NOT NULL)")
        createStreakTable(db)
        createReelTimeTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) createStreakTable(db)
        if (oldVersion < 3) createReelTimeTable(db)
    }

    private fun createReelTimeTable(db: SQLiteDatabase) =
        db.execSQL("CREATE TABLE reel_time (day TEXT PRIMARY KEY NOT NULL, millis INTEGER NOT NULL)")

    private fun createStreakTable(db: SQLiteDatabase) =
        db.execSQL("CREATE TABLE streak (day TEXT PRIMARY KEY NOT NULL, reels INTEGER NOT NULL)")

    fun add(
        scroll: Map<ScrollKey, ScrollTally>,
        screenMillis: Map<LocalDate, Long>,
        reelMillis: Map<LocalDate, Long>,
        streaks: Map<LocalDate, Int>,
    ) {
        inTransaction { db ->
            for ((key, tally) in scroll) {
                val day = key.day.toString()
                db.insertWithOnConflict(
                    "scroll",
                    null,
                    ContentValues().apply {
                        put("day", day)
                        put("package", key.packageName)
                        put("meters", 0.0)
                        put("reels", 0)
                    },
                    SQLiteDatabase.CONFLICT_IGNORE,
                )
                db.execSQL(
                    "UPDATE scroll SET meters = meters + ?, reels = reels + ? WHERE day = ? AND package = ?",
                    arrayOf<Any>(tally.meters, tally.reels, day, key.packageName),
                )
            }
            addMillis(db, "screen", screenMillis)
            addMillis(db, "reel_time", reelMillis)
            for ((day, reels) in streaks) {
                if (reels <= longestStreakOn(day)) continue
                db.insertWithOnConflict(
                    "streak",
                    null,
                    ContentValues().apply {
                        put("day", day.toString())
                        put("reels", reels)
                    },
                    SQLiteDatabase.CONFLICT_REPLACE,
                )
            }
        }
    }

    private fun addMillis(db: SQLiteDatabase, table: String, byDay: Map<LocalDate, Long>) {
        for ((date, millis) in byDay) {
            val day = date.toString()
            db.insertWithOnConflict(
                table,
                null,
                ContentValues().apply {
                    put("day", day)
                    put("millis", 0L)
                },
                SQLiteDatabase.CONFLICT_IGNORE,
            )
            db.execSQL("UPDATE $table SET millis = millis + ? WHERE day = ?", arrayOf<Any>(millis, day))
        }
    }

    /** Totals from [from] to [to], including both, furthest first. */
    fun appsBetween(from: LocalDate, to: LocalDate): List<AppTotal> = readableDatabase.rawQuery(
        """
        SELECT package, SUM(meters) AS total, SUM(reels) FROM scroll
        WHERE day BETWEEN ? AND ? GROUP BY package ORDER BY total DESC
        """.trimIndent(),
        arrayOf(from.toString(), to.toString()),
    ).mapRows { AppTotal(it.getString(0), it.getDouble(1), it.getInt(2)) }

    /** Every day with any scrolling, oldest first. */
    fun days(): List<DayTotal> = readableDatabase.rawQuery(
        """
        SELECT s.day, SUM(s.meters), SUM(s.reels),
            (SELECT millis FROM screen WHERE day = s.day),
            (SELECT millis FROM reel_time WHERE day = s.day),
            (SELECT reels FROM streak WHERE day = s.day)
        FROM scroll s GROUP BY s.day ORDER BY s.day
        """.trimIndent(),
        null,
    ).mapRows { // A missing row reads as 0.
        DayTotal(
            LocalDate.parse(it.getString(0)), it.getDouble(1), it.getInt(2),
            screenMillis = it.getLong(3), reelMillis = it.getLong(4), longestStreak = it.getInt(5),
        )
    }

    fun reelMillisOn(day: LocalDate): Long = readableDatabase.rawQuery(
        "SELECT millis FROM reel_time WHERE day = ?",
        arrayOf(day.toString()),
    ).mapRows { it.getLong(0) }.firstOrNull() ?: 0

    private fun longestStreakOn(day: LocalDate): Int = readableDatabase.rawQuery(
        "SELECT reels FROM streak WHERE day = ?",
        arrayOf(day.toString()),
    ).mapRows { it.getInt(0) }.firstOrNull() ?: 0

    fun clear() = inTransaction { db ->
        db.delete("scroll", null, null)
        db.delete("screen", null, null)
        db.delete("reel_time", null, null)
        db.delete("streak", null, null)
    }

    private fun inTransaction(block: (SQLiteDatabase) -> Unit) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            block(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun <T> Cursor.mapRows(transform: (Cursor) -> T): List<T> = use {
        buildList { while (it.moveToNext()) add(transform(it)) }
    }
}
