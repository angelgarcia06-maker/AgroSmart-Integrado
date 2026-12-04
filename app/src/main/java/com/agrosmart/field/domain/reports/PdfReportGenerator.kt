package com.agrosmart.field.domain.reports

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.OutputStream

/**
 * Reporte PDF generado con android.graphics.pdf.PdfDocument. No usa servicios
 * externos ni librerías de terceros.
 */
object PdfReportGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f
    private const val LINE = 15f

    fun write(data: ReportData, output: OutputStream) {
        val document = PdfDocument()
        val writer = PageWriter(document)
        val title = Paint().apply {
            isAntiAlias = true
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = Color.rgb(22, 101, 52)
        }
        val heading = Paint().apply {
            isAntiAlias = true
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = Color.rgb(22, 101, 52)
        }
        val body = Paint().apply {
            isAntiAlias = true
            textSize = 10f
            color = Color.rgb(30, 41, 35)
        }
        val muted = Paint().apply {
            isAntiAlias = true
            textSize = 9f
            color = Color.rgb(71, 85, 105)
        }

        writer.draw(title, "AgroSmart Field · Reporte técnico")
        writer.draw(muted, "Rango: ${data.rangeLabel} · ${CsvReportGenerator.format(data.fromEpochMs)} a ${CsvReportGenerator.format(data.toEpochMs)}")
        writer.draw(muted, "Generado: ${CsvReportGenerator.format(data.generatedAtEpochMs)} · Fuentes: ${data.telemetrySources.joinToString(" / ").ifBlank { "sin datos" }}")
        writer.gap(10f)

        writer.draw(heading, "Resumen")
        writer.draw(body, "Humedad promedio de últimas lecturas: ${data.averageMoisture?.let { "$it%" } ?: "Sin datos"}")
        writer.draw(body, "Adherencia a decisiones < 24 h: ${data.adherencePercent}% (${data.decisiveActions.size} decisiones decisivas)")
        writer.draw(body, "Alertas registradas: ${data.alerts.size} · Activas: ${data.activeAlerts}")
        writer.draw(body, "Lecturas incluidas: ${data.readings.size} · Consumo registrado: ${data.totalWaterM3} m³")
        writer.draw(muted, "La adherencia solo considera decisiones 'Regué' o 'No regué'. Las alertas en revisión no cuentan.")
        writer.gap(10f)

        writer.draw(heading, "Parcelas")
        writer.tableHeader(body, listOf("Parcela", "Nombre", "ha", "30 cm", "60 cm"))
        data.plots.forEach { plot ->
            val r30 = data.latestReadings.firstOrNull { it.plotId == plot.id && it.depthCm == 30 }
            val r60 = data.latestReadings.firstOrNull { it.plotId == plot.id && it.depthCm == 60 }
            writer.tableRow(
                body,
                listOf(
                    plot.id,
                    plot.name,
                    plot.areaHectares.toString(),
                    r30?.let { "${it.soilMoisturePercent}%" } ?: "Sin dato",
                    r60?.let { "${it.soilMoisturePercent}%" } ?: "Sin dato"
                )
            )
        }
        writer.gap(8f)

        writer.draw(heading, "Alertas del período")
        if (data.alerts.isEmpty()) {
            writer.draw(body, "Sin alertas registradas en el rango seleccionado.")
        } else {
            writer.tableHeader(body, listOf("Parcela", "cm", "Humedad", "Estado", "Fecha"))
            data.alerts.take(80).forEach { alert ->
                writer.tableRow(
                    body,
                    listOf(
                        alert.plotId,
                        alert.depthCm.toString(),
                        "${alert.currentMoisturePercent}%",
                        alert.status,
                        CsvReportGenerator.format(alert.createdEpochMs)
                    )
                )
            }
            if (data.alerts.size > 80) writer.draw(muted, "Se muestran 80 de ${data.alerts.size} alertas. Use XLSX/CSV para el detalle completo.")
        }
        writer.gap(8f)

        writer.draw(heading, "Decisiones registradas")
        if (data.actions.isEmpty()) {
            writer.draw(body, "Sin decisiones registradas en el rango.")
        } else {
            writer.tableHeader(body, listOf("Parcela", "Acción", "Usuario", "<24 h", "Fecha"))
            data.actions.take(80).forEach { action ->
                val label = when (action.actionType) {
                    "IRRIGATED" -> "Regué"
                    "NOT_IRRIGATED" -> "No regué"
                    else -> "Revisión"
                }
                writer.tableRow(
                    body,
                    listOf(
                        action.plotId,
                        label,
                        action.userName,
                        if (action.attendedWithin24h) "Sí" else "No",
                        CsvReportGenerator.format(action.timestampEpochMs)
                    )
                )
            }
        }
        writer.gap(8f)

        writer.draw(heading, "Consumo de agua y descarte")
        if (data.waterUsage.isEmpty()) {
            writer.draw(body, "Sin registros de consumo de agua en el rango.")
        } else {
            writer.tableHeader(body, listOf("Parcela", "Fecha", "m³", "m³/ha", "Costo"))
            data.waterUsage.take(40).forEach { water ->
                writer.tableRow(
                    body,
                    listOf(
                        water.plotId,
                        CsvReportGenerator.format(water.dateEpochMs),
                        water.volumeM3.toString(),
                        water.m3PerHectare.toString(),
                        water.totalCost?.toString() ?: "Sin dato"
                    )
                )
            }
        }
        if (data.discards.isEmpty()) {
            writer.draw(body, "Sin registros de descarte de fruta en el rango.")
        } else {
            writer.gap(6f)
            writer.tableHeader(body, listOf("Parcela", "Fecha", "% descarte", "Motivo"))
            data.discards.take(40).forEach { discard ->
                writer.tableRow(
                    body,
                    listOf(
                        discard.plotId,
                        CsvReportGenerator.format(discard.dateEpochMs),
                        "${discard.discardPercent}%",
                        if (discard.reason == "WATER_STRESS") "Estrés hídrico" else if (discard.reason == "FRUIT_CRACKING") "Rajado" else discard.reason
                    )
                )
            }
        }
        writer.gap(10f)
        writer.draw(muted, "Datos demostrativos/simulados. No constituyen recomendación agronómica validada. Verifique en campo antes de decidir el riego.")

        writer.finish()
        document.writeTo(output)
        document.close()
    }

    private class PageWriter(private val document: PdfDocument) {
        private var page: PdfDocument.Page = makePage()
        private var canvas = page.canvas
        private var y = MARGIN

        fun draw(paint: Paint, text: String) {
            val lines = wrap(text, paint, PAGE_WIDTH - MARGIN * 2)
            lines.forEach { line ->
                if (y > PAGE_HEIGHT - MARGIN - 20) advancePage()
                canvas.drawText(line, MARGIN, y, paint)
                y += LINE
            }
        }

        fun gap(size: Float) {
            y += size
        }

        fun tableHeader(paint: Paint, cells: List<String>) {
            tableRow(paint, cells)
        }

        fun tableRow(paint: Paint, cells: List<String>) {
            if (y > PAGE_HEIGHT - MARGIN - 20) advancePage()
            val widths = floatArrayOf(0.13f, 0.34f, 0.16f, 0.16f, 0.21f)
            var x = MARGIN
            cells.take(5).forEachIndexed { index, cell ->
                val width = (PAGE_WIDTH - MARGIN * 2) * widths[index]
                val text = ellipsize(cell, paint, width - 4f)
                canvas.drawText(text, x, y, paint)
                x += width
            }
            y += LINE
        }

        fun finish() {
            document.finishPage(page)
        }

        private fun advancePage() {
            document.finishPage(page)
            page = makePage()
            canvas = page.canvas
            y = MARGIN
        }

        private fun makePage(): PdfDocument.Page = document.startPage(
            PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, document.pages.size + 1).create()
        )

        private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
            if (text.isEmpty()) return listOf("")
            val words = text.split(' ')
            val lines = mutableListOf<String>()
            val current = StringBuilder()
            words.forEach { word ->
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    current.clear().append(candidate)
                } else {
                    if (current.isNotEmpty()) lines += current.toString()
                    current.clear().append(word)
                }
            }
            if (current.isNotEmpty()) lines += current.toString()
            return lines.ifEmpty { listOf("") }
        }

        private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
            if (paint.measureText(text) <= maxWidth) return text
            var cut = text
            while (cut.isNotEmpty() && paint.measureText("$cut…") > maxWidth) {
                cut = cut.dropLast(1)
            }
            return "$cut…"
        }
    }
}
