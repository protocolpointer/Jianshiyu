package com.fatloss.diary.di

import android.content.Context
import com.fatloss.diary.data.DiaryRepository
import com.fatloss.diary.data.GoalRepository
import com.fatloss.diary.data.ProfileRepository
import com.fatloss.diary.data.db.DiaryDbHelper

/**
 * 手动依赖装配。单模块小应用不需要 Hilt，省一层注解处理也让构建更快更稳。
 */
class AppContainer(context: Context) {
    private val dbHelper = DiaryDbHelper(context.applicationContext)
    val diary: DiaryRepository = DiaryRepository(dbHelper)
    val goals: GoalRepository = GoalRepository(dbHelper)
    val profile: ProfileRepository = ProfileRepository(dbHelper)
}
