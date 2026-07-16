package com.yuanbao.life.domain.model

enum class LifeCategory(val label: String) {
    WEIGHT("体重"),
    HEALTH("健康"),
    DIET("狗粮"),
    FOOTPRINT("足迹"),
    EVENT("事件")
}

enum class HealthAction(val label: String) {
    INNER_DEWORMING("内驱"),
    OUTER_DEWORMING("外驱"),
    VACCINE("疫苗"),
    TEETH_BRUSHING("刷牙")
}

enum class MealType(val label: String) {
    BREAKFAST("早餐"),
    LUNCH("午餐"),
    DINNER("晚餐"),
    SNACK("零食")
}
