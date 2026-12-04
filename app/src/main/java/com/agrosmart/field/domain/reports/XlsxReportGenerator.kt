package com.agrosmart.field.domain.reports

import com.agrosmart.field.domain.model.ActionType
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generador XLSX mínimo basado en el estándar OpenXML (ZIP + XML), sin
 * dependencias externas. Produce hojas de cálculo con encabezados y texto.
 */
object XlsxReportGenerator {

    private data class Sheet(val name: String, val rows: List<List<Any?>>)

    fun write(data: ReportData, output: OutputStream) {
        val sheets = buildSheets(data)
        ZipOutputStream(output).use { zip ->
            zip.entry("[Content_Types].xml", contentTypes(sheets.size))
            zip.entry("_rels/.rels", rootRels())
            zip.entry("docProps/app.xml", appProps())
            zip.entry("docProps/core.xml", coreProps())
            zip.entry("xl/workbook.xml", workbook(sheets))
            zip.entry("xl/_rels/workbook.xml.rels", workbookRels(sheets.size))
            zip.entry("xl/styles.xml", styles())
            sheets.forEachIndexed { index, sheet ->
                zip.entry("xl/worksheets/sheet${index + 1}.xml", worksheet(sheet))
            }
        }
    }

    private fun buildSheets(data: ReportData): List<Sheet> {
        val summaryRows = mutableListOf<List<Any?>>()
        summaryRows += listOf("AgroSmart Field", "Reporte técnico")
        summaryRows += listOf("Rango", data.rangeLabel)
        summaryRows += listOf("Desde", CsvReportGenerator.format(data.fromEpochMs))
        summaryRows += listOf("Hasta", CsvReportGenerator.format(data.toEpochMs))
        summaryRows += listOf("Generado", CsvReportGenerator.format(data.generatedAtEpochMs))
        summaryRows += listOf("Fuentes", data.telemetrySources.joinToString(" / "))
        summaryRows += listOf("Humedad promedio (%)", data.averageMoisture ?: "Sin datos")
        summaryRows += listOf("Adherencia < 24 h (%)", data.adherencePercent)
        summaryRows += listOf("Alertas activas", data.activeAlerts)
        summaryRows += listOf("Consumo total (m³)", data.totalWaterM3)
        summaryRows += emptyList<Any?>()
        summaryRows += listOf("Parcela", "Nombre", "Cultivo", "Área ha", "Humedad 30 cm", "Humedad 60 cm", "Alertas activas")
        data.plots.forEach { plot ->
            val r30 = data.latestReadings.firstOrNull { it.plotId == plot.id && it.depthCm == 30 }
            val r60 = data.latestReadings.firstOrNull { it.plotId == plot.id && it.depthCm == 60 }
            summaryRows += listOf(
                plot.id, plot.name, plot.cropType, plot.areaHectares,
                r30?.soilMoisturePercent ?: "Sin dato",
                r60?.soilMoisturePercent ?: "Sin dato",
                data.alerts.count { it.plotId == plot.id && it.status in ACTIVE }
            )
        }

        val plotRows = mutableListOf<List<Any?>>(
            listOf("Parcela", "Nombre", "Sector", "Cultivo", "ha", "Riego", "Productor", "Estado", "Latitud", "Longitud")
        )
        data.plots.forEach { p ->
            plotRows += listOf(
                p.id, p.name, p.sector, p.cropType, p.areaHectares, p.irrigationType,
                p.producerName, p.monitoringStatus,
                p.latitude ?: "Sin registrar", p.longitude ?: "Sin registrar"
            )
        }

        val readingRows = mutableListOf<List<Any?>>(
            listOf("Parcela", "Profundidad cm", "Humedad %", "Temp. °C", "HR %", "Fecha", "Origen", "Calidad")
        )
        data.readings.forEach { r ->
            readingRows += listOf(
                r.plotId, r.depthCm, r.soilMoisturePercent, r.ambientTempCelsius,
                r.ambientHumidityPercent, CsvReportGenerator.format(r.timestampEpochMs),
                r.source ?: "DEMO_SEED", r.quality ?: ""
            )
        }

        val alertRows = mutableListOf<List<Any?>>(
            listOf("Parcela", "Profundidad cm", "Humedad %", "Umbral %", "Severidad", "Estado", "Creada", "Atendida", "Responsable", "Observaciones")
        )
        data.alerts.forEach { a ->
            alertRows += listOf(
                a.plotId, a.depthCm, a.currentMoisturePercent, a.thresholdPercent,
                a.severity, a.status, CsvReportGenerator.format(a.createdEpochMs),
                CsvReportGenerator.format(a.attendedEpochMs), a.responsible ?: "",
                a.observations ?: a.statusReason ?: ""
            )
        }

        val actionRows = mutableListOf<List<Any?>>(
            listOf("Parcela", "Acción", "Fecha", "Usuario", "Dentro de 24 h", "Observaciones")
        )
        data.actions.forEach { a ->
            val label = runCatching { ActionType.valueOf(a.actionType).label }.getOrDefault(a.actionType)
            actionRows += listOf(
                a.plotId, label, CsvReportGenerator.format(a.timestampEpochMs), a.userName,
                if (a.attendedWithin24h) "Sí" else "No", a.observations
            )
        }

        val waterRows = mutableListOf<List<Any?>>(
            listOf("Parcela", "Fecha", "Volumen m³", "Área ha", "m³/ha", "Costo total", "Origen", "Notas")
        )
        data.waterUsage.forEach { w ->
            waterRows += listOf(
                w.plotId, CsvReportGenerator.format(w.dateEpochMs), w.volumeM3, w.areaHectares,
                w.m3PerHectare, w.totalCost ?: "Sin dato", w.source ?: "", w.notes
            )
        }

        val discardRows = mutableListOf<List<Any?>>(
            listOf("Parcela", "Fecha", "Descarte %", "Motivo", "kg cosechados", "kg descartados", "Responsable", "Notas")
        )
        data.discards.forEach { d ->
            discardRows += listOf(
                d.plotId, CsvReportGenerator.format(d.dateEpochMs), d.discardPercent, d.reason,
                d.harvestedKg ?: "Sin dato", d.discardedKg ?: "Sin dato", d.responsible ?: "", d.notes
            )
        }

        val thresholdRows = mutableListOf<List<Any?>>(
            listOf("Parcela", "Profundidad cm", "Mín. anterior", "Mín. nuevo", "Máx. anterior", "Máx. nuevo", "Motivo", "Usuario", "Fecha")
        )
        data.thresholdChanges.forEach { t ->
            thresholdRows += listOf(
                t.plotId, t.depthCm, t.oldMin, t.newMin, t.oldMax, t.newMax,
                t.reason, t.changedBy, CsvReportGenerator.format(t.timestampEpochMs)
            )
        }

        return listOf(
            Sheet("Resumen", summaryRows),
            Sheet("Parcelas", plotRows),
            Sheet("Lecturas", readingRows),
            Sheet("Alertas", alertRows),
            Sheet("Decisiones", actionRows),
            Sheet("Agua", waterRows),
            Sheet("Descarte", discardRows),
            Sheet("Umbrales", thresholdRows)
        )
    }

    private fun ZipOutputStream.entry(name: String, content: String) {
        putNextEntry(ZipEntry(name))
        write(content.toByteArray(Charsets.UTF_8))
        closeEntry()
    }

    private fun contentTypes(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        for (i in 1..sheetCount) {
            append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        }
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        append("""<Override PartName="/docProps/core.xml" ContentType="application/vnd.openxmlformats-package.core-properties+xml"/>""")
        append("""<Override PartName="/docProps/app.xml" ContentType="application/vnd.openxmlformats-officedocument.extended-properties+xml"/>""")
        append("</Types>")
    }

    private fun rootRels(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties" Target="docProps/core.xml"/>
<Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/extended-properties" Target="docProps/app.xml"/>
</Relationships>"""

    private fun workbook(sheets: List<Sheet>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>""")
        sheets.forEachIndexed { index, sheet ->
            append("""<sheet name="${xml(sheet.name)}" sheetId="${index + 1}" r:id="rId${index + 1}"/>""")
        }
        append("</sheets></workbook>")
    }

    private fun workbookRels(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (i in 1..sheetCount) {
            append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
        }
        append("""<Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("</Relationships>")
    }

    private fun styles(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
<fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font></fonts>
<fills count="3"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FF166534"/><bgColor indexed="64"/></patternFill></fill></fills>
<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
<cellXfs count="2"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/></cellXfs>
<cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>
</styleSheet>"""

    private fun worksheet(sheet: Sheet): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><cols><col min="1" max="12" width="26" customWidth="1"/></cols><sheetData>""")
        sheet.rows.forEachIndexed { rowIndex, values ->
            append("""<row r="${rowIndex + 1}">""")
            values.forEachIndexed { colIndex, value ->
                val ref = "${columnName(colIndex)}${rowIndex + 1}"
                if (value == null) return@forEachIndexed
                val style = if (rowIndex == 0) " s=\"1\"" else ""
                when (value) {
                    is Number -> append("""<c r="$ref"$style><v>$value</v></c>""")
                    else -> append("""<c r="$ref" t="inlineStr"$style><is><t xml:space="preserve">${xml(value.toString())}</t></is></c>""")
                }
            }
            append("</row>")
        }
        append("</sheetData></worksheet>")
    }

    private fun appProps(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Properties xmlns="http://schemas.openxmlformats.org/officeDocument/2006/extended-properties"><Application>AgroSmart Field</Application></Properties>"""

    private fun coreProps(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<cp:coreProperties xmlns:cp="http://schemas.openxmlformats.org/package/2006/metadata/core-properties" xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:creator>AgroSmart Field</dc:creator><dc:title>Reporte técnico</dc:title></cp:coreProperties>"""

    private fun columnName(index: Int): String {
        var n = index + 1
        val result = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            result.insert(0, ('A' + rem))
            n = (n - 1) / 26
        }
        return result.toString()
    }

    private fun xml(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private val ACTIVE = setOf("DETECTED", "PENDING", "IN_REVIEW")
}
