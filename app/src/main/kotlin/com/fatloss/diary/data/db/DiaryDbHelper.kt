package com.fatloss.diary.data.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.fatloss.diary.domain.model.DiaryDay
import com.fatloss.diary.domain.model.Goal
import com.fatloss.diary.domain.model.Profile
import com.fatloss.diary.domain.model.WeightUnit
import java.time.LocalDate

/**
 * 单表存储。选 SQLiteOpenHelper 而不是 Room，是为了不引 KSP 与 Kotlin 版本的强耦合，
 * 这个 App 只有一张表，手写 SQL 完全够用。
 */
class DiaryDbHelper(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        createDailyLog(db)
        createGoal(db)
        createProfile(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // v1 只有 daily_log；v2 增加 goal。只补建缺失的表，不动已有记录。
        if (oldVersion < 2) createGoal(db)
        // v3 增加 profile（身高、体重单位）
        if (oldVersion < 3) createProfile(db)
        // v4 给已存在的 profile 表补提醒相关列
        if (oldVersion >= 3 && oldVersion < 4) addReminderColumns(db)
    }

    private fun createDailyLog(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE (
                $COL_DATE        TEXT PRIMARY KEY NOT NULL,
                $COL_WEIGHT      REAL,
                $COL_BREAKFAST   TEXT NOT NULL DEFAULT '',
                $COL_LUNCH       TEXT NOT NULL DEFAULT '',
                $COL_DINNER      TEXT NOT NULL DEFAULT '',
                $COL_SNACK       TEXT NOT NULL DEFAULT '',
                $COL_SUMMARY     TEXT NOT NULL DEFAULT '',
                $COL_UPDATED_AT  INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
    }

    private fun createGoal(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_GOAL (
                $COL_GOAL_ID          INTEGER PRIMARY KEY CHECK ($COL_GOAL_ID = 1),
                $COL_GOAL_START       REAL NOT NULL,
                $COL_GOAL_TARGET      REAL NOT NULL,
                $COL_GOAL_START_DATE  TEXT NOT NULL,
                $COL_GOAL_TARGET_DATE TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    private fun createProfile(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_PROFILE (
                $COL_PROFILE_ID       INTEGER PRIMARY KEY CHECK ($COL_PROFILE_ID = 1),
                $COL_HEIGHT_CM        REAL,
                $COL_WEIGHT_UNIT      TEXT NOT NULL DEFAULT 'KG',
                $COL_REMINDER_ON      INTEGER NOT NULL DEFAULT 0,
                $COL_REMINDER_HOUR    INTEGER NOT NULL DEFAULT 20,
                $COL_REMINDER_MINUTE  INTEGER NOT NULL DEFAULT 30
            )
            """.trimIndent()
        )
    }

    private fun addReminderColumns(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE $TABLE_PROFILE ADD COLUMN $COL_REMINDER_ON INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE $TABLE_PROFILE ADD COLUMN $COL_REMINDER_HOUR INTEGER NOT NULL DEFAULT 20")
        db.execSQL("ALTER TABLE $TABLE_PROFILE ADD COLUMN $COL_REMINDER_MINUTE INTEGER NOT NULL DEFAULT 30")
    }

    fun readAll(): List<DiaryDay> {
        val result = ArrayList<DiaryDay>()
        readableDatabase.query(TABLE, null, null, null, null, null, "$COL_DATE DESC").use { c ->
            val iDate = c.getColumnIndexOrThrow(COL_DATE)
            val iWeight = c.getColumnIndexOrThrow(COL_WEIGHT)
            val iBreakfast = c.getColumnIndexOrThrow(COL_BREAKFAST)
            val iLunch = c.getColumnIndexOrThrow(COL_LUNCH)
            val iDinner = c.getColumnIndexOrThrow(COL_DINNER)
            val iSnack = c.getColumnIndexOrThrow(COL_SNACK)
            val iSummary = c.getColumnIndexOrThrow(COL_SUMMARY)
            val iUpdated = c.getColumnIndexOrThrow(COL_UPDATED_AT)
            while (c.moveToNext()) {
                result += DiaryDay(
                    date = LocalDate.parse(c.getString(iDate)),
                    weightKg = if (c.isNull(iWeight)) null else c.getDouble(iWeight),
                    breakfast = c.getString(iBreakfast),
                    lunch = c.getString(iLunch),
                    dinner = c.getString(iDinner),
                    snack = c.getString(iSnack),
                    summary = c.getString(iSummary),
                    updatedAt = c.getLong(iUpdated),
                )
            }
        }
        return result
    }

    fun upsert(day: DiaryDay) {
        val values = ContentValues().apply {
            put(COL_DATE, day.date.toString())
            if (day.weightKg == null) putNull(COL_WEIGHT) else put(COL_WEIGHT, day.weightKg)
            put(COL_BREAKFAST, day.breakfast)
            put(COL_LUNCH, day.lunch)
            put(COL_DINNER, day.dinner)
            put(COL_SNACK, day.snack)
            put(COL_SUMMARY, day.summary)
            put(COL_UPDATED_AT, day.updatedAt)
        }
        writableDatabase.insertWithOnConflict(TABLE, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun delete(date: LocalDate) {
        writableDatabase.delete(TABLE, "$COL_DATE = ?", arrayOf(date.toString()))
    }

    fun clearAll() {
        writableDatabase.delete(TABLE, null, null)
    }

    fun readGoal(): Goal? {
        readableDatabase.query(TABLE_GOAL, null, null, null, null, null, null).use { c ->
            if (!c.moveToFirst()) return null
            return Goal(
                startWeightKg = c.getDouble(c.getColumnIndexOrThrow(COL_GOAL_START)),
                goalWeightKg = c.getDouble(c.getColumnIndexOrThrow(COL_GOAL_TARGET)),
                startDate = LocalDate.parse(c.getString(c.getColumnIndexOrThrow(COL_GOAL_START_DATE))),
                targetDate = LocalDate.parse(c.getString(c.getColumnIndexOrThrow(COL_GOAL_TARGET_DATE))),
            )
        }
    }

    fun saveGoal(goal: Goal) {
        val values = ContentValues().apply {
            put(COL_GOAL_ID, 1)
            put(COL_GOAL_START, goal.startWeightKg)
            put(COL_GOAL_TARGET, goal.goalWeightKg)
            put(COL_GOAL_START_DATE, goal.startDate.toString())
            put(COL_GOAL_TARGET_DATE, goal.targetDate.toString())
        }
        writableDatabase.insertWithOnConflict(TABLE_GOAL, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun readProfile(): Profile {
        readableDatabase.query(TABLE_PROFILE, null, null, null, null, null, null).use { c ->
            if (!c.moveToFirst()) return Profile()
            val heightIndex = c.getColumnIndexOrThrow(COL_HEIGHT_CM)
            return Profile(
                heightCm = if (c.isNull(heightIndex)) null else c.getDouble(heightIndex),
                unit = WeightUnit.fromName(c.getString(c.getColumnIndexOrThrow(COL_WEIGHT_UNIT))),
                reminderEnabled = c.getInt(c.getColumnIndexOrThrow(COL_REMINDER_ON)) != 0,
                reminderHour = c.getInt(c.getColumnIndexOrThrow(COL_REMINDER_HOUR)),
                reminderMinute = c.getInt(c.getColumnIndexOrThrow(COL_REMINDER_MINUTE)),
            )
        }
    }

    fun saveProfile(profile: Profile) {
        val values = ContentValues().apply {
            put(COL_PROFILE_ID, 1)
            if (profile.heightCm == null) putNull(COL_HEIGHT_CM) else put(COL_HEIGHT_CM, profile.heightCm)
            put(COL_WEIGHT_UNIT, profile.unit.name)
            put(COL_REMINDER_ON, if (profile.reminderEnabled) 1 else 0)
            put(COL_REMINDER_HOUR, profile.reminderHour)
            put(COL_REMINDER_MINUTE, profile.reminderMinute)
        }
        writableDatabase.insertWithOnConflict(TABLE_PROFILE, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private companion object {
        const val DB_NAME = "fatloss.db"
        const val DB_VERSION = 4
        const val TABLE = "daily_log"
        const val COL_DATE = "date"
        const val COL_WEIGHT = "weight_kg"
        const val COL_BREAKFAST = "breakfast"
        const val COL_LUNCH = "lunch"
        const val COL_DINNER = "dinner"
        const val COL_SNACK = "snack"
        const val COL_SUMMARY = "summary"
        const val COL_UPDATED_AT = "updated_at"

        const val TABLE_PROFILE = "profile"
        const val COL_PROFILE_ID = "id"
        const val COL_HEIGHT_CM = "height_cm"
        const val COL_WEIGHT_UNIT = "weight_unit"
        const val COL_REMINDER_ON = "reminder_enabled"
        const val COL_REMINDER_HOUR = "reminder_hour"
        const val COL_REMINDER_MINUTE = "reminder_minute"

        const val TABLE_GOAL = "goal"
        const val COL_GOAL_ID = "id"
        const val COL_GOAL_START = "start_weight"
        const val COL_GOAL_TARGET = "goal_weight"
        const val COL_GOAL_START_DATE = "start_date"
        const val COL_GOAL_TARGET_DATE = "target_date"
    }
}
