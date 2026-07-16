package com.yuanbao.schedule.domain.model

enum class TodoRepeatType(val label: String) {
    OFF("关闭"),
    DAILY("每日"),
    WORKDAYS_CHINA("工作日"),
    WEEKLY("每周"),
    MONTHLY("每月"),
    YEARLY("每年")
}
