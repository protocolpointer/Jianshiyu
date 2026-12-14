package com.fatloss.diary.data.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.fatloss.diary.domain.model.DiaryDay
import com.fatloss.diary.domain.model.Goal
import com.fatloss.diary.domain.model.ActivityLevel
import com.fatloss.diary.domain.model.Profile
import com.fatloss.diary.domain.model.Sex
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
        // v5 增加性别年龄与每餐热量
        if (oldVersion < 5) addKcalAndBodyColumns(db, oldVersion)
        // v6 增加活动水平
        if (oldVersion < 6) addActivityColumn(db, oldVersion)
        // v7 活动水平改为按天存
        if (oldVersion < 7) db.execSQL("ALTER TABLE $TABLE ADD COLUMN $COL_DAY_ACTIVITY TEXT")
        // v8 增加称重时间
        if (oldVersion < 8) db.execSQL("ALTER TABLE $TABLE ADD COLUMN $COL_WEIGHT_TIME TEXT")
        // v9 餐次照片
        if (oldVersion < 9) {
            db.execSQL("ALTER TABLE $TABLE ADD COLUMN $COL_BREAKFAST_PHOTO TEXT")
            db.execSQL("ALTER TABLE $TABLE ADD COLUMN $COL_LUNCH_PHOTO TEXT")
            db.execSQL("ALTER TABLE $TABLE ADD COLUMN $COL_DINNER_PHOTO TEXT")
            db.execSQL("ALTER TABLE $TABLE ADD COLUMN $COL_SNACK_PHOTO TEXT")
        }
        // v10 锻炼记录
        if (oldVersion < 10) {
            db.execSQL("ALTER TABLE $TABLE ADD COLUMN $COL_EXERCISE TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE $TABLE ADD COLUMN $COL_EXERCISE_KCAL INTEGER")
        }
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
                $COL_UPDATED_AT  INTEGER NOT NULL DEFAULT 0,
                $COL_BREAKFAST_KCAL INTEGER,
                $COL_LUNCH_KCAL     INTEGER,
                $COL_DINNER_KCAL    INTEGER,
                $COL_SNACK_KCAL     INTEGER,
                $COL_DAY_ACTIVITY   TEXT,
                $COL_WEIGHT_TIME    TEXT,
                $COL_BREAKFAST_PHOTO TEXT,
                $COL_LUNCH_PHOTO     TEXT,
                $COL_DINNER_PHOTO    TEXT,
                $COL_SNACK_PHOTO     TEXT,
                $COL_EXERCISE        TEXT NOT NULL DEFAULT '',
                $COL_EXERCISE_KCAL   INTEGER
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
                $COL_REMINDER_MINUTE  INTEGER NOT NULL DEFAULT 30,
                $COL_SEX              TEXT,
                $COL_AGE              INTEGER,
                $COL_ACTIVITY         TEXT
            )
            """.trimIndent()
        )
    }

    private fun addReminderColumns(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE $TABLE_PROFILE ADD COLUMN $COL_REMINDER_ON INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE $TABLE_PROFILE ADD COLUMN $COL_REMINDER_HOUR INTEGER NOT NULL DEFAULT 20")
        db.execSQL("ALTER TABLE $TABLE_PROFILE ADD COLUMN $COL_REMINDER_MINUTE INTEGER NOT NULL DEFAULT 30")
    }

    private fun addKcalAndBodyColumns(db: SQLiteDatabase, oldVersion: Int) {
        // daily_log 的热量列
        db.execSQL("ALTER TABLE $TABLE ADD COLUMN $COL_BREAKFAST_KCAL INTEGER")
        db.execSQL("ALTER TABLE $TABLE ADD COLUMN $COL_LUNCH_KCAL INTEGER")
        db.execSQL("ALTER TABLE $TABLE ADD COLUMN $COL_DINNER_KCAL INTEGER")
        db.execSQL("ALTER TABLE $TABLE ADD COLUMN $COL_SNACK_KCAL INTEGER")
        // profile 的性别年龄：v3 之前表刚建（已含新列），只有 v3/v4 需要补
        if (oldVersion >= 3) {
            db.execSQL("ALTER TABLE $TABLE_PROFILE ADD COLUMN $COL_SEX TEXT")
            db.execSQL("ALTER TABLE $TABLE_PROFILE ADD COLUMN $COL_AGE INTEGER")
        }
    }

    private fun addActivityColumn(db: SQLiteDatabase, oldVersion: Int) {
        // v3 之前 profile 表是本次新建的（已含新列），无需再加
        if (oldVersion >= 3) {
            db.execSQL("ALTER TABLE $TABLE_PROFILE ADD COLUMN $COL_ACTIVITY TEXT")
        }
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
            val iBk = c.getColumnIndexOrThrow(COL_BREAKFAST_KCAL)
            val iLk = c.getColumnIndexOrThrow(COL_LUNCH_KCAL)
            val iDk = c.getColumnIndexOrThrow(COL_DINNER_KCAL)
            val iSk = c.getColumnIndexOrThrow(COL_SNACK_KCAL)
            val iAct = c.getColumnIndexOrThrow(COL_DAY_ACTIVITY)
            val iWt = c.getColumnIndexOrThrow(COL_WEIGHT_TIME)
            val iBp = c.getColumnIndexOrThrow(COL_BREAKFAST_PHOTO)
            val iLp = c.getColumnIndexOrThrow(COL_LUNCH_PHOTO)
            val iDp = c.getColumnIndexOrThrow(COL_DINNER_PHOTO)
            val iSp = c.getColumnIndexOrThrow(COL_SNACK_PHOTO)
            val iEx = c.getColumnIndexOrThrow(COL_EXERCISE)
            val iEk = c.getColumnIndexOrThrow(COL_EXERCISE_KCAL)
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
                    breakfastKcal = if (c.isNull(iBk)) null else c.getInt(iBk),
                    lunchKcal = if (c.isNull(iLk)) null else c.getInt(iLk),
                    dinnerKcal = if (c.isNull(iDk)) null else c.getInt(iDk),
                    snackKcal = if (c.isNull(iSk)) null else c.getInt(iSk),
                    weightTime = if (c.isNull(iWt)) null else c.getString(iWt),
                    breakfastPhoto = if (c.isNull(iBp)) null else c.getString(iBp),
                    lunchPhoto = if (c.isNull(iLp)) null else c.getString(iLp),
                    dinnerPhoto = if (c.isNull(iDp)) null else c.getString(iDp),
                    snackPhoto = if (c.isNull(iSp)) null else c.getString(iSp),
                    exercise = c.getString(iEx),
                    exerciseKcal = if (c.isNull(iEk)) null else c.getInt(iEk),
                    activityLevel = ActivityLevel.fromName(
                        if (c.isNull(iAct)) null else c.getString(iAct),
                    ),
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
            if (day.breakfastKcal == null) putNull(COL_BREAKFAST_KCAL) else put(COL_BREAKFAST_KCAL, day.breakfastKcal)
            if (day.lunchKcal == null) putNull(COL_LUNCH_KCAL) else put(COL_LUNCH_KCAL, day.lunchKcal)
            if (day.dinnerKcal == null) putNull(COL_DINNER_KCAL) else put(COL_DINNER_KCAL, day.dinnerKcal)
            if (day.snackKcal == null) putNull(COL_SNACK_KCAL) else put(COL_SNACK_KCAL, day.snackKcal)
            if (day.weightTime == null) putNull(COL_WEIGHT_TIME) else put(COL_WEIGHT_TIME, day.weightTime)
            if (day.breakfastPhoto == null) putNull(COL_BREAKFAST_PHOTO) else put(COL_BREAKFAST_PHOTO, day.breakfastPhoto)
            if (day.lunchPhoto == null) putNull(COL_LUNCH_PHOTO) else put(COL_LUNCH_PHOTO, day.lunchPhoto)
            if (day.dinnerPhoto == null) putNull(COL_DINNER_PHOTO) else put(COL_DINNER_PHOTO, day.dinnerPhoto)
            if (day.snackPhoto == null) putNull(COL_SNACK_PHOTO) else put(COL_SNACK_PHOTO, day.snackPhoto)
            put(COL_EXERCISE, day.exercise)
            if (day.exerciseKcal == null) putNull(COL_EXERCISE_KCAL) else put(COL_EXERCISE_KCAL, day.exerciseKcal)
            if (day.activityLevel == null) putNull(COL_DAY_ACTIVITY)
            else put(COL_DAY_ACTIVITY, day.activityLevel.name)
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
                sex = c.getString(c.getColumnIndexOrThrow(COL_SEX))
                    ?.let { name -> Sex.entries.firstOrNull { it.name == name } },
                age = c.getInt(c.getColumnIndexOrThrow(COL_AGE)).takeIf { it > 0 },
                activityLevel = ActivityLevel.fromName(
                    c.getString(c.getColumnIndexOrThrow(COL_ACTIVITY)),
                ),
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
            if (profile.sex == null) putNull(COL_SEX) else put(COL_SEX, profile.sex.name)
            if (profile.age == null) putNull(COL_AGE) else put(COL_AGE, profile.age)
            if (profile.activityLevel == null) putNull(COL_ACTIVITY)
            else put(COL_ACTIVITY, profile.activityLevel.name)
        }
        writableDatabase.insertWithOnConflict(TABLE_PROFILE, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private companion object {
        const val DB_NAME = "fatloss.db"
    const val DB_VERSION = 10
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
        const val COL_SEX = "sex"
        const val COL_AGE = "age"
        const val COL_ACTIVITY = "activity_level"
        const val COL_BREAKFAST_KCAL = "breakfast_kcal"
        const val COL_LUNCH_KCAL = "lunch_kcal"
        const val COL_DINNER_KCAL = "dinner_kcal"
        const val COL_SNACK_KCAL = "snack_kcal"
        const val COL_DAY_ACTIVITY = "activity_level"
        const val COL_WEIGHT_TIME = "weight_time"
        const val COL_BREAKFAST_PHOTO = "breakfast_photo"
        const val COL_LUNCH_PHOTO = "lunch_photo"
        const val COL_DINNER_PHOTO = "dinner_photo"
        const val COL_SNACK_PHOTO = "snack_photo"
        const val COL_EXERCISE = "exercise"
        const val COL_EXERCISE_KCAL = "exercise_kcal"

        const val TABLE_GOAL = "goal"
        const val COL_GOAL_ID = "id"
        const val COL_GOAL_START = "start_weight"
        const val COL_GOAL_TARGET = "goal_weight"
        const val COL_GOAL_START_DATE = "start_date"
        const val COL_GOAL_TARGET_DATE = "target_date"
    }
}
