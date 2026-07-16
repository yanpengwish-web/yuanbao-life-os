package com.yuanbao.life

import android.app.Application

class YuanbaoLifeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppGraph.init(this)
    }
}
