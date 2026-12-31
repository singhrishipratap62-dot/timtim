package app.glow.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import app.glow.core.DaySummary
import java.time.LocalDate

/** One row per day. Small enough that plain SQLite is simpler than a database library. */
class History(context: Context) : SQLiteOpenHelper(context, "history.db", null, 1) {
    data class Day(val day: LocalDate, val usedMs: Long, val budgetMinutes: Int, val tracked: Boolean, val sessions: Int, val breaks: Int)

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE day(day INTEGER PRIMARY KEY, used INTEGER NOT NULL DEFAULT 0, budget INTEGER NOT NULL DEFAULT 0, tracked INTEGER NOT NULL DEFAULT 0, sessions INTEGER NOT NULL DEFAULT 0, breaks INTEGER NOT NULL DEFAULT 0)")
    }

    override fun onUpgrade(db: SQLiteDatabase, from: Int, to: Int) = Unit

    private fun ensure(day: LocalDate) {
        writableDatabase.insertWithOnConflict("day", null, ContentValues().apply { put("day", day.toEpochDay()) }, SQLiteDatabase.CONFLICT_IGNORE)
    }

    @Synchronized
    fun saveUsage(day: LocalDate, usedMs: Long, budgetMinutes: Int, tracked: Boolean) {
        ensure(day)
        val v = ContentValues().apply { put("used", usedMs); put("budget", budgetMinutes); put("tracked", if (tracked) 1 else 0) }
        writableDatabase.update("day", v, "day=?", arrayOf(day.toEpochDay().toString()))
    }

    @Synchronized
    fun addSession(day: LocalDate) {
        ensure(day)
        writableDatabase.execSQL("UPDATE day SET sessions=sessions+1 WHERE day=?", arrayOf<Any>(day.toEpochDay()))
    }

    @Synchronized
    fun addBreak(day: LocalDate) {
        ensure(day)
        writableDatabase.execSQL("UPDATE day SET breaks=breaks+1 WHERE day=?", arrayOf<Any>(day.toEpochDay()))
    }

    @Synchronized
    fun all(): List<Day> = readableDatabase.rawQuery("SELECT day,used,budget,tracked,sessions,breaks FROM day ORDER BY day", null).use { c ->
        buildList { while (c.moveToNext()) add(Day(LocalDate.ofEpochDay(c.getLong(0)), c.getLong(1), c.getInt(2), c.getInt(3) == 1, c.getInt(4), c.getInt(5))) }
    }

    @Synchronized
    fun clear() { writableDatabase.delete("day", null, null) }
}

/** A day whose budget was never written cannot be judged, so it counts as untracked. */
fun History.Day.summary() = DaySummary(day, usedMs, budgetMinutes, tracked && budgetMinutes > 0)
