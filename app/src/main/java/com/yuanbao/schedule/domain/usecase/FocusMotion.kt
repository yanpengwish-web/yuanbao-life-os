package com.yuanbao.schedule.domain.usecase

data class FocusOffset(val x: Int, val y: Int) {
    companion object {
        val Zero = FocusOffset(0, 0)
    }
}

object FocusMotion {
    private val diamondDirections = listOf(
        -1 to 1,
        1 to 1,
        1 to -1,
        -1 to -1
    )

    fun calculate(
        elapsedSeconds: Int,
        totalSeconds: Int,
        horizontalStepPx: Int,
        verticalStepPx: Int,
        maxHorizontalOffsetPx: Int,
        maxVerticalOffsetPx: Int
    ): FocusOffset {
        if (elapsedSeconds < 60 || totalSeconds <= 0) return FocusOffset.Zero
        if (elapsedSeconds >= totalSeconds) return FocusOffset.Zero

        val minuteSteps = elapsedSeconds / 60
        val maxX = maxHorizontalOffsetPx.coerceAtLeast(horizontalStepPx)
        val maxY = maxVerticalOffsetPx.coerceAtLeast(verticalStepPx)
        var x = 0
        var y = 0
        var reverse = 1

        repeat(minuteSteps) { minute ->
            val phase = ((minute.toLong() * 60L * 4L) / totalSeconds)
                .toInt()
                .coerceIn(0, diamondDirections.lastIndex)
            val (horizontalDirection, verticalDirection) = diamondDirections[phase]
            val nextX = x + horizontalDirection * horizontalStepPx * reverse
            val nextY = y + verticalDirection * verticalStepPx * reverse

            if (nextX !in -maxX..maxX || nextY !in -maxY..maxY) {
                x = (-x).coerceIn(-maxX, maxX)
                reverse *= -1
            } else {
                x = nextX
                y = nextY
            }
        }
        return FocusOffset(x, y)
    }
}
