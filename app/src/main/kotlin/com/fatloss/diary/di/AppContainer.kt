package com.fatloss.diary.di

import android.content.Context
import com.fatloss.diary.data.DiaryRepository
import com.fatloss.diary.data.GoalRepository
import com.fatloss.diary.data.PhotoStore
import com.fatloss.diary.data.VisionRepository
import com.fatloss.diary.data.ProfileRepository
import com.fatloss.diary.data.db.DiaryDbHelper

/**
 * 手动依赖装配。单模块小应用不需要 Hilt，省一层注解处理也让构建更快更稳。
 */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    private val dbHelper = DiaryDbHelper(appContext)
    val diary: DiaryRepository = DiaryRepository(dbHelper)
    val goals: GoalRepository = GoalRepository(dbHelper)
    val profile: ProfileRepository = ProfileRepository(dbHelper)
    val photos: PhotoStore = PhotoStore(appContext)
    val vision: VisionRepository = VisionRepository(appContext)
}
