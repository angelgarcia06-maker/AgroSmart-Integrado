package com.agrosmart.field.domain.tools

/**
 * Cálculo puro de volumen de riego. No conoce Android para poder probarse con JUnit.
 * Devuelve null cuando falta un dato o no es válido; nunca inventa valores.
 */
object WaterCalculator {

    data class Result(
        val volumeM3: Double,
        val m3PerHectare: Double,
        val totalCost: Double?
    )

    fun calculate(
        flowRateM3h: Double?,
        durationHours: Double?,
        areaHectares: Double?,
        costPerM3: Double? = null
    ): Result? {
        if (flowRateM3h == null || durationHours == null || areaHectares == null) return null
        if (!flowRateM3h.isFinite() || !durationHours.isFinite() || !areaHectares.isFinite()) return null
        if (flowRateM3h <= 0.0 || durationHours <= 0.0 || areaHectares <= 0.0) return null
        if (costPerM3 != null && (!costPerM3.isFinite() || costPerM3 < 0.0)) return null

        val volume = flowRateM3h * durationHours
        val perHectare = volume / areaHectares
        val cost = costPerM3?.let { it * volume }
        return Result(
            volumeM3 = roundTwo(volume),
            m3PerHectare = roundTwo(perHectare),
            totalCost = cost?.let { roundTwo(it) }
        )
    }

    fun parseDecimal(raw: String): Double? = raw.trim().replace(',', '.').toDoubleOrNull()

    private fun roundTwo(value: Double): Double = (value * 100.0).toInt() / 100.0
}
