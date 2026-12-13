package com.fatloss.diary.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class ReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            ReminderNotifier.show(applicationContext)
            Result.success()
        } catch (e: SecurityException) {
            // 用户没给通知权限，不算失败，下次也别重试
            Result.success()
        }
    }
}
