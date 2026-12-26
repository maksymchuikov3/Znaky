package com.znaky.core.data

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.znaky.core.domain.exam.ExamClock
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class AndroidExamClock @Inject constructor(@ApplicationContext private val context: Context) : ExamClock {
    override fun elapsedMillis(): Long = SystemClock.elapsedRealtime()

    override fun wallMillis(): Long = System.currentTimeMillis()

    override fun bootId(): Int = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
}
