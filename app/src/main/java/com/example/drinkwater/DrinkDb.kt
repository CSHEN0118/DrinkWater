package com.example.drinkwater

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Drink(val id: Long, val ts: Long, val ml: Int)

class DrinkDb private constructor(ctx: Context) :
    SQLiteOpenHelper(ctx, "drink.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE drinks(id INTEGER PRIMARY KEY AUTOINCREMENT, ts INTEGER NOT NULL, ml INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX idx_drinks_ts ON drinks(ts)")
        // 每天的目标快照：修改目标不影响历史达标判断
        db.execSQL("CREATE TABLE day_goal(day TEXT PRIMARY KEY, goal INTEGER NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    fun add(ml: Int, ts: Long = System.currentTimeMillis()): Long {
        val cv = ContentValues().apply {
            put("ts", ts)
            put("ml", ml)
        }
        return writableDatabase.insert("drinks", null, cv)
    }

    fun delete(id: Long) {
        writableDatabase.delete("drinks", "id=?", arrayOf(id.toString()))
    }

    /** [from, to) 区间内的记录，按时间倒序 */
    fun records(from: Long, to: Long): List<Drink> {
        val list = ArrayList<Drink>()
        readableDatabase.rawQuery(
            "SELECT id, ts, ml FROM drinks WHERE ts>=? AND ts<? ORDER BY ts DESC",
            arrayOf(from.toString(), to.toString())
        ).use { c ->
            while (c.moveToNext()) list.add(Drink(c.getLong(0), c.getLong(1), c.getInt(2)))
        }
        return list
    }

    fun total(from: Long, to: Long): Int {
        readableDatabase.rawQuery(
            "SELECT COALESCE(SUM(ml),0) FROM drinks WHERE ts>=? AND ts<?",
            arrayOf(from.toString(), to.toString())
        ).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    fun firstTs(): Long? {
        readableDatabase.rawQuery("SELECT MIN(ts) FROM drinks", null).use { c ->
            return if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null
        }
    }

    fun saveGoal(day: String, goal: Int) {
        val cv = ContentValues().apply {
            put("day", day)
            put("goal", goal)
        }
        writableDatabase.insertWithOnConflict("day_goal", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun goals(): Map<String, Int> {
        val map = HashMap<String, Int>()
        readableDatabase.rawQuery("SELECT day, goal FROM day_goal", null).use { c ->
            while (c.moveToNext()) map[c.getString(0)] = c.getInt(1)
        }
        return map
    }

    companion object {
        @Volatile
        private var inst: DrinkDb? = null

        fun get(c: Context): DrinkDb =
            inst ?: synchronized(this) {
                inst ?: DrinkDb(c.applicationContext).also { inst = it }
            }
    }
}
