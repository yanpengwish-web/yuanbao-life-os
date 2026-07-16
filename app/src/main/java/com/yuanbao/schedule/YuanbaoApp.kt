package com.yuanbao.schedule

import android.app.Application
import com.yuanbao.schedule.notification.NotificationHelper
import com.yuanbao.schedule.worker.RolloverWorker

class YuanbaoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppGraph.init(this)
        NotificationHelper.createChannel(this)
        RolloverWorker.scheduleDaily(this)
    }
}
