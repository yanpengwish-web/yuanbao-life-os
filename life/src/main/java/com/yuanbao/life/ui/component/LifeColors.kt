package com.yuanbao.life.ui.component

import androidx.compose.ui.graphics.Color
import com.yuanbao.life.domain.model.LifeCategory

fun categoryColor(category: LifeCategory): Color {
    return when (category) {
        LifeCategory.WEIGHT -> Color(0xFFDDEEFF)
        LifeCategory.HEALTH -> Color(0xFFFFE6E1)
        LifeCategory.DIET -> Color(0xFFFFF0C8)
        LifeCategory.FOOTPRINT -> Color(0xFFE2F3D6)
        LifeCategory.EVENT -> Color(0xFFECE5F7)
    }
}

fun categoryHeaderColor(category: LifeCategory): Color {
    return when (category) {
        LifeCategory.WEIGHT -> Color(0xFFC5E1F6)
        LifeCategory.HEALTH -> Color(0xFFFFCEC4)
        LifeCategory.DIET -> Color(0xFFFFDEA3)
        LifeCategory.FOOTPRINT -> Color(0xFFC7E6B8)
        LifeCategory.EVENT -> Color(0xFFDCD0F0)
    }
}
