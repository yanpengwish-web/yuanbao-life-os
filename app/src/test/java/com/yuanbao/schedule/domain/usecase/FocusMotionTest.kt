package com.yuanbao.schedule.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Test

class FocusMotionTest {
    @Test
    fun fortyMinuteSessionFollowsClosedDiamond() {
        val total = 40 * 60

        assertEquals(FocusOffset(-3, 10), position(60, total))
        assertEquals(FocusOffset(-30, 100), position(10 * 60, total))
        assertEquals(FocusOffset(0, 200), position(20 * 60, total))
        assertEquals(FocusOffset(30, 100), position(30 * 60, total))
        assertEquals(FocusOffset.Zero, position(total, total))
    }

    @Test
    fun lowerBoundaryMirrorsAcrossCenterAndReversesBothAxes() {
        val total = 120 * 60
        val boundary = FocusMotion.calculate(2 * 60, total, 3, 10, 100, 20)
        val mirrored = FocusMotion.calculate(3 * 60, total, 3, 10, 100, 20)
        val reversed = FocusMotion.calculate(4 * 60, total, 3, 10, 100, 20)

        assertEquals(FocusOffset(-6, 20), boundary)
        assertEquals(FocusOffset(6, 20), mirrored)
        assertEquals(FocusOffset(9, 10), reversed)
    }

    @Test
    fun landscapeTransposesMovementAmplitude() {
        val offset = FocusMotion.calculate(
            elapsedSeconds = 60,
            totalSeconds = 40 * 60,
            horizontalStepPx = 10,
            verticalStepPx = 3,
            maxHorizontalOffsetPx = 1_000,
            maxVerticalOffsetPx = 1_000
        )

        assertEquals(FocusOffset(-10, 3), offset)
    }

    private fun position(elapsedSeconds: Int, totalSeconds: Int): FocusOffset {
        return FocusMotion.calculate(
            elapsedSeconds = elapsedSeconds,
            totalSeconds = totalSeconds,
            horizontalStepPx = 3,
            verticalStepPx = 10,
            maxHorizontalOffsetPx = 10_000,
            maxVerticalOffsetPx = 10_000
        )
    }
}
