package com.agrosmart.field.domain.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaterCalculatorTest {

    @Test
    fun calculatesVolumePerHectareAndCost() {
        val result = WaterCalculator.calculate(
            flowRateM3h = 12.5,
            durationHours = 4.0,
            areaHectares = 2.0,
            costPerM3 = 0.8
        )
        assertEquals(50.0, result?.volumeM3 ?: 0.0, 0.001)
        assertEquals(25.0, result?.m3PerHectare ?: 0.0, 0.001)
        assertEquals(40.0, result?.totalCost ?: 0.0, 0.001)
    }

    @Test
    fun missingOrInvalidValuesReturnNull() {
        assertNull(WaterCalculator.calculate(null, 4.0, 2.0))
        assertNull(WaterCalculator.calculate(0.0, 4.0, 2.0))
        assertNull(WaterCalculator.calculate(10.0, -1.0, 2.0))
        assertNull(WaterCalculator.calculate(10.0, 4.0, 0.0))
        assertNull(WaterCalculator.calculate(10.0, 4.0, 2.0, -0.5))
    }

    @Test
    fun parsesCommaDecimalSeparator() {
        assertEquals(12.5, WaterCalculator.parseDecimal(" 12,5 ") ?: 0.0, 0.0001)
        assertTrue(WaterCalculator.parseDecimal("abc") == null)
    }
}
