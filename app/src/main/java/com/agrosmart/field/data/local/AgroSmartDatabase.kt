package com.agrosmart.field.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.agrosmart.field.data.local.dao.AlertEventDao
import com.agrosmart.field.data.local.dao.CalendarEventDao
import com.agrosmart.field.data.local.dao.ConnectivityIncidentDao
import com.agrosmart.field.data.local.dao.FruitDiscardDao
import com.agrosmart.field.data.local.dao.IrrigationActionDao
import com.agrosmart.field.data.local.dao.IrrigationAlertDao
import com.agrosmart.field.data.local.dao.IrrigationThresholdDao
import com.agrosmart.field.data.local.dao.PlotDao
import com.agrosmart.field.data.local.dao.SensorDao
import com.agrosmart.field.data.local.dao.SensorReadingDao
import com.agrosmart.field.data.local.dao.TelemetrySessionDao
import com.agrosmart.field.data.local.dao.ThresholdAuditLogDao
import com.agrosmart.field.data.local.dao.UserDao
import com.agrosmart.field.data.local.dao.WaterUsageDao
import com.agrosmart.field.data.local.entity.AlertEventEntity
import com.agrosmart.field.data.local.entity.CalendarEventEntity
import com.agrosmart.field.data.local.entity.ConnectivityIncidentEntity
import com.agrosmart.field.data.local.entity.FruitDiscardRecordEntity
import com.agrosmart.field.data.local.entity.IrrigationActionEntity
import com.agrosmart.field.data.local.entity.IrrigationAlertEntity
import com.agrosmart.field.data.local.entity.IrrigationThresholdEntity
import com.agrosmart.field.data.local.entity.PlotEntity
import com.agrosmart.field.data.local.entity.ReadingSource
import com.agrosmart.field.data.local.entity.SensorEntity
import com.agrosmart.field.data.local.entity.SensorReadingEntity
import com.agrosmart.field.data.local.entity.TelemetrySessionEntity
import com.agrosmart.field.data.local.entity.ThresholdAuditLogEntity
import com.agrosmart.field.data.local.entity.UserEntity
import com.agrosmart.field.data.local.entity.WaterSource
import com.agrosmart.field.data.local.entity.WaterUsageRecordEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserEntity::class,
        PlotEntity::class,
        SensorEntity::class,
        SensorReadingEntity::class,
        IrrigationThresholdEntity::class,
        IrrigationAlertEntity::class,
        AlertEventEntity::class,
        IrrigationActionEntity::class,
        WaterUsageRecordEntity::class,
        FruitDiscardRecordEntity::class,
        ConnectivityIncidentEntity::class,
        ThresholdAuditLogEntity::class,
        CalendarEventEntity::class,
        TelemetrySessionEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class AgroSmartDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun plotDao(): PlotDao
    abstract fun sensorDao(): SensorDao
    abstract fun sensorReadingDao(): SensorReadingDao
    abstract fun irrigationThresholdDao(): IrrigationThresholdDao
    abstract fun irrigationAlertDao(): IrrigationAlertDao
    abstract fun alertEventDao(): AlertEventDao
    abstract fun irrigationActionDao(): IrrigationActionDao
    abstract fun waterUsageDao(): WaterUsageDao
    abstract fun fruitDiscardDao(): FruitDiscardDao
    abstract fun connectivityIncidentDao(): ConnectivityIncidentDao
    abstract fun thresholdAuditLogDao(): ThresholdAuditLogDao
    abstract fun calendarEventDao(): CalendarEventDao
    abstract fun telemetrySessionDao(): TelemetrySessionDao

    companion object {
        const val DATABASE_VERSION = 2

        @Volatile
        private var INSTANCE: AgroSmartDatabase? = null

        /**
         * Migración explícita 1 -> 2. Añade metadatos de ciclo de vida de alertas,
         * origen de datos, campos opcionales de reportes y nuevas tablas.
         * Las columnas nuevas son NULL-able para conservar los registros existentes.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // plots
                db.execSQL("ALTER TABLE `plots` ADD COLUMN `latitude` REAL")
                db.execSQL("ALTER TABLE `plots` ADD COLUMN `longitude` REAL")
                db.execSQL("ALTER TABLE `plots` ADD COLUMN `photoPath` TEXT")
                db.execSQL("ALTER TABLE `plots` ADD COLUMN `notes` TEXT")
                db.execSQL("ALTER TABLE `plots` ADD COLUMN `locationSource` TEXT")

                // sensors
                db.execSQL("ALTER TABLE `sensors` ADD COLUMN `deviceType` TEXT")
                db.execSQL("ALTER TABLE `sensors` ADD COLUMN `stationId` TEXT")
                db.execSQL("ALTER TABLE `sensors` ADD COLUMN `lastErrorAtEpochMs` INTEGER")
                db.execSQL("ALTER TABLE `sensors` ADD COLUMN `lastErrorDetail` TEXT")

                // sensor_readings
                db.execSQL("ALTER TABLE `sensor_readings` ADD COLUMN `source` TEXT")
                db.execSQL("ALTER TABLE `sensor_readings` ADD COLUMN `quality` TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sensor_readings_plotId_depthCm_timestampEpochMs` ON `sensor_readings` (`plotId`, `depthCm`, `timestampEpochMs`)")

                // irrigation_thresholds
                db.execSQL("ALTER TABLE `irrigation_thresholds` ADD COLUMN `hysteresisPercent` REAL")
                db.execSQL("ALTER TABLE `irrigation_thresholds` ADD COLUMN `persistenceReadings` INTEGER")

                // irrigation_alerts
                db.execSQL("ALTER TABLE `irrigation_alerts` ADD COLUMN `updatedEpochMs` INTEGER")
                db.execSQL("ALTER TABLE `irrigation_alerts` ADD COLUMN `attendedEpochMs` INTEGER")
                db.execSQL("ALTER TABLE `irrigation_alerts` ADD COLUMN `closedEpochMs` INTEGER")
                db.execSQL("ALTER TABLE `irrigation_alerts` ADD COLUMN `responsible` TEXT")
                db.execSQL("ALTER TABLE `irrigation_alerts` ADD COLUMN `observations` TEXT")
                db.execSQL("ALTER TABLE `irrigation_alerts` ADD COLUMN `lastReadingEpochMs` INTEGER")
                db.execSQL("ALTER TABLE `irrigation_alerts` ADD COLUMN `statusReason` TEXT")
                db.execSQL("ALTER TABLE `irrigation_alerts` ADD COLUMN `readingSource` TEXT")
                db.execSQL("ALTER TABLE `irrigation_alerts` ADD COLUMN `groupKey` TEXT")
                db.execSQL("ALTER TABLE `irrigation_alerts` ADD COLUMN `reminderEnabled` INTEGER")
                db.execSQL("ALTER TABLE `irrigation_alerts` ADD COLUMN `reminderIntervalHours` INTEGER")
                db.execSQL("ALTER TABLE `irrigation_alerts` ADD COLUMN `lastReminderEpochMs` INTEGER")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_irrigation_alerts_plotId_depthCm_status` ON `irrigation_alerts` (`plotId`, `depthCm`, `status`)")

                // irrigation_actions
                db.execSQL("ALTER TABLE `irrigation_actions` ADD COLUMN `previousStatus` TEXT")
                db.execSQL("ALTER TABLE `irrigation_actions` ADD COLUMN `newStatus` TEXT")

                // water_usage_records
                db.execSQL("ALTER TABLE `water_usage_records` ADD COLUMN `source` TEXT")
                db.execSQL("ALTER TABLE `water_usage_records` ADD COLUMN `costPerM3` REAL")
                db.execSQL("ALTER TABLE `water_usage_records` ADD COLUMN `totalCost` REAL")
                db.execSQL("ALTER TABLE `water_usage_records` ADD COLUMN `flowRateM3h` REAL")
                db.execSQL("ALTER TABLE `water_usage_records` ADD COLUMN `durationHours` REAL")
                db.execSQL("ALTER TABLE `water_usage_records` ADD COLUMN `createdBy` TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_water_usage_records_dateEpochMs` ON `water_usage_records` (`dateEpochMs`)")

                // fruit_discard_records
                db.execSQL("ALTER TABLE `fruit_discard_records` ADD COLUMN `harvestedKg` REAL")
                db.execSQL("ALTER TABLE `fruit_discard_records` ADD COLUMN `discardedKg` REAL")
                db.execSQL("ALTER TABLE `fruit_discard_records` ADD COLUMN `responsible` TEXT")
                db.execSQL("ALTER TABLE `fruit_discard_records` ADD COLUMN `evidencePath` TEXT")
                db.execSQL("ALTER TABLE `fruit_discard_records` ADD COLUMN `createdAtEpochMs` INTEGER")
                db.execSQL("ALTER TABLE `fruit_discard_records` ADD COLUMN `updatedAtEpochMs` INTEGER")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_fruit_discard_records_dateEpochMs` ON `fruit_discard_records` (`dateEpochMs`)")

                // connectivity_incidents
                db.execSQL("ALTER TABLE `connectivity_incidents` ADD COLUMN `sensorDepthCm` INTEGER")
                db.execSQL("ALTER TABLE `connectivity_incidents` ADD COLUMN `cause` TEXT")

                // alert_events
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `alert_events` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`alertId` INTEGER NOT NULL, " +
                        "`fromStatus` TEXT, " +
                        "`toStatus` TEXT NOT NULL, " +
                        "`timestampEpochMs` INTEGER NOT NULL, " +
                        "`userId` TEXT, " +
                        "`userName` TEXT, " +
                        "`observations` TEXT NOT NULL, " +
                        "FOREIGN KEY(`alertId`) REFERENCES `irrigation_alerts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_alert_events_alertId` ON `alert_events` (`alertId`)")

                // calendar_events
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `calendar_events` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`plotId` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`type` TEXT NOT NULL, " +
                        "`dateEpochMs` INTEGER NOT NULL, " +
                        "`notes` TEXT NOT NULL, " +
                        "`status` TEXT NOT NULL, " +
                        "`createdEpochMs` INTEGER NOT NULL, " +
                        "`createdBy` TEXT NOT NULL, " +
                        "`reminderEpochMs` INTEGER, " +
                        "`notificationId` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`plotId`) REFERENCES `plots`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_calendar_events_plotId` ON `calendar_events` (`plotId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_calendar_events_dateEpochMs` ON `calendar_events` (`dateEpochMs`)")

                // telemetry_sessions
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `telemetry_sessions` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`plotId` TEXT NOT NULL, " +
                        "`sessionId` TEXT NOT NULL, " +
                        "`source` TEXT NOT NULL, " +
                        "`stationId` TEXT NOT NULL, " +
                        "`startedEpochMs` INTEGER NOT NULL, " +
                        "`endedEpochMs` INTEGER, " +
                        "`status` TEXT NOT NULL, " +
                        "`validMessages` INTEGER NOT NULL, " +
                        "`invalidMessages` INTEGER NOT NULL, " +
                        "`droppedMessages` INTEGER NOT NULL, " +
                        "`lastTelemetryEpochMs` INTEGER)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_telemetry_sessions_plotId` ON `telemetry_sessions` (`plotId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_telemetry_sessions_startedEpochMs` ON `telemetry_sessions` (`startedEpochMs`)")

                // Normaliza estados heredados y agrega fechas de actualización sin alterar la detección original.
                db.execSQL("UPDATE `irrigation_alerts` SET `updatedEpochMs` = COALESCE(`reviewedEpochMs`, `createdEpochMs`) WHERE `updatedEpochMs` IS NULL")
                db.execSQL("UPDATE `irrigation_alerts` SET `attendedEpochMs` = `reviewedEpochMs` WHERE `status` = 'REVIEWED' AND `attendedEpochMs` IS NULL")
                db.execSQL("UPDATE `sensor_readings` SET `source` = '${ReadingSource.DEMO_SEED}' WHERE `source` IS NULL")
                db.execSQL("UPDATE `water_usage_records` SET `source` = '${WaterSource.MANUAL}' WHERE `source` IS NULL")
            }
        }

        fun getDatabase(context: Context, scope: CoroutineScope): AgroSmartDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AgroSmartDatabase::class.java,
                    "agrosmart_field.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(DatabaseCallback(scope))
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        populateInitialPilotData(database)
                    }
                }
            }
        }

        suspend fun populateInitialPilotData(db: AgroSmartDatabase) {
            val now = System.currentTimeMillis()
            val hourMs = 3600_000L

            // 1. Users
            val users = listOf(
                UserEntity(
                    id = "USR-01",
                    name = "Don Manuel Ramos",
                    role = "PRODUCER",
                    organization = "Asoc. Productores Tambogrande",
                    phone = "+51 969 123 456",
                    assignedPlotsCsv = "P-01,P-02"
                ),
                UserEntity(
                    id = "USR-02",
                    name = "Ing. Carlos Mendoza",
                    role = "TECHNICIAN",
                    organization = "Junta de Usuarios San Lorenzo",
                    phone = "+51 973 789 012",
                    assignedPlotsCsv = "P-01,P-02,P-03,P-04,P-05"
                )
            )
            db.userDao().insertUsers(users)

            // 2. Pilot Plots (Tambogrande, Piura). Sin coordenadas inventadas.
            val plots = listOf(
                PlotEntity("P-01", "Parcela 01 - El Algarrobo", "Tambogrande, Valle San Lorenzo", "MANGO_KENT", 4.5, "DRIP", "USR-01", "Don Manuel Ramos", "ACTIVE", notes = "Piloto demostrativo. Ubicación pendiente de registro GPS en campo."),
                PlotEntity("P-02", "Parcela 02 - San Isidro", "Tambogrande, Malingas", "MANGO_KENT", 6.0, "GRAVITY", "USR-01", "Don Manuel Ramos", "ACTIVE", notes = "Piloto demostrativo. Ubicación pendiente de registro GPS en campo."),
                PlotEntity("P-03", "Parcela 03 - La Esperanza", "Tambogrande, CP3", "MANGO_EDWARD", 3.2, "DRIP", "USR-03", "Rosa Palacios", "ACTIVE", notes = "Piloto demostrativo. Ubicación pendiente de registro GPS en campo."),
                PlotEntity("P-04", "Parcela 04 - Santa Margarita", "Tambogrande, Tejedores", "MANGO_KENT", 7.8, "GRAVITY", "USR-04", "José Flores", "ACTIVE", notes = "Piloto demostrativo. Ubicación pendiente de registro GPS en campo."),
                PlotEntity("P-05", "Parcela 05 - Valle Hermoso", "Tambogrande, Hualtaco", "MANGO_EDWARD", 2.4, "DRIP", "USR-05", "Alberto Cruz", "ACTIVE", notes = "Piloto demostrativo. Ubicación pendiente de registro GPS en campo.")
            )
            db.plotDao().insertPlots(plots)

            // 3. Sensors (at 30 cm and 60 cm for each plot)
            val sensors = mutableListOf<SensorEntity>()
            plots.forEachIndexed { index, plot ->
                val s1Id = "SE-TB-${String.format("%02d", index * 2 + 1)}"
                val s2Id = "SE-TB-${String.format("%02d", index * 2 + 2)}"
                sensors.add(SensorEntity(s1Id, plot.id, 30, "ACTIVE", now - (5 * 60_000L), 30, 48, 47, deviceType = "SOIL_MOISTURE_DEMO", stationId = "AGROSMART-DEMO-01"))
                sensors.add(SensorEntity(s2Id, plot.id, 60, "ACTIVE", now - (5 * 60_000L), 30, 48, 48, deviceType = "SOIL_MOISTURE_DEMO", stationId = "AGROSMART-DEMO-01"))
            }
            db.sensorDao().insertSensors(sensors)

            // 4. Default thresholds per plot and depth
            val thresholds = mutableListOf<IrrigationThresholdEntity>()
            plots.forEach { plot ->
                thresholds.add(IrrigationThresholdEntity(
                    plotId = plot.id,
                    depthCm = 30,
                    minMoisturePercent = 28.0,
                    maxMoisturePercent = 42.0,
                    updatedEpochMs = now,
                    updatedBy = "Ing. Carlos Mendoza",
                    reason = "Configuración inicial piloto mango floración",
                    hysteresisPercent = 1.5,
                    persistenceReadings = 1
                ))
                thresholds.add(IrrigationThresholdEntity(
                    plotId = plot.id,
                    depthCm = 60,
                    minMoisturePercent = 26.0,
                    maxMoisturePercent = 40.0,
                    updatedEpochMs = now,
                    updatedBy = "Ing. Carlos Mendoza",
                    reason = "Configuración inicial estrato radicular profundo",
                    hysteresisPercent = 1.5,
                    persistenceReadings = 1
                ))
            }
            db.irrigationThresholdDao().insertThresholds(thresholds)

            // 5. Historical Sensor Readings (Last 24-48 hours of realistic demo data)
            val readings = mutableListOf<SensorReadingEntity>()
            plots.forEachIndexed { pIdx, plot ->
                for (i in 12 downTo 0) {
                    val t = now - (i * 2 * hourMs)
                    val baseMoisture30 = when (plot.id) {
                        "P-01" -> 31.2 - (i * 0.3)
                        "P-02" -> 27.4 + (i * 0.2)
                        "P-03" -> 33.5 - (i * 0.15)
                        "P-04" -> 29.8 + (i * 0.1)
                        else -> 32.0 + (i * 0.05)
                    }
                    val baseMoisture60 = baseMoisture30 + 3.5

                    readings.add(
                        SensorReadingEntity(
                            sensorId = "SE-TB-${String.format("%02d", pIdx * 2 + 1)}",
                            plotId = plot.id,
                            depthCm = 30,
                            soilMoisturePercent = (baseMoisture30 * 10).toInt() / 10.0,
                            ambientTempCelsius = 28.5 + (if (i % 2 == 0) 1.5 else -1.2),
                            ambientHumidityPercent = 58.0 + (if (i % 2 == 0) -4.0 else 5.0),
                            timestampEpochMs = t,
                            isSimulated = true,
                            source = ReadingSource.DEMO_SEED,
                            quality = "VALID"
                        )
                    )
                    readings.add(
                        SensorReadingEntity(
                            sensorId = "SE-TB-${String.format("%02d", pIdx * 2 + 2)}",
                            plotId = plot.id,
                            depthCm = 60,
                            soilMoisturePercent = (baseMoisture60 * 10).toInt() / 10.0,
                            ambientTempCelsius = 28.5 + (if (i % 2 == 0) 1.5 else -1.2),
                            ambientHumidityPercent = 58.0 + (if (i % 2 == 0) -4.0 else 5.0),
                            timestampEpochMs = t,
                            isSimulated = true,
                            source = ReadingSource.DEMO_SEED,
                            quality = "VALID"
                        )
                    )
                }
            }
            db.sensorReadingDao().insertReadings(readings)

            // 6. Initial Alert for Demo (e.g. Parcela 02 has low moisture)
            val alert = IrrigationAlertEntity(
                plotId = "P-02",
                plotName = "Parcela 02 - San Isidro",
                depthCm = 30,
                currentMoisturePercent = 25.4,
                thresholdPercent = 28.0,
                message = "Parcela 02: la humedad a 30 cm está por debajo del umbral configurado (25.4% vs 28.0%). Revise las condiciones del suelo antes de decidir el riego.",
                severity = "WARNING",
                status = "PENDING",
                createdEpochMs = now - (3 * hourMs),
                updatedEpochMs = now - (3 * hourMs),
                lastReadingEpochMs = now - (3 * hourMs),
                readingSource = ReadingSource.DEMO_SEED,
                groupKey = "P-02-30"
            )
            db.irrigationAlertDao().insertAlert(alert)

            // Past reviewed alert for history & adherence calculation
            val pastAlert = IrrigationAlertEntity(
                plotId = "P-01",
                plotName = "Parcela 01 - El Algarrobo",
                depthCm = 30,
                currentMoisturePercent = 26.8,
                thresholdPercent = 28.0,
                message = "Parcela 01: la humedad a 30 cm está por debajo del umbral configurado. Revise las condiciones del suelo.",
                severity = "WARNING",
                status = "ATTENDED",
                createdEpochMs = now - (20 * hourMs),
                reviewedEpochMs = now - (18 * hourMs),
                reviewedBy = "Don Manuel Ramos",
                updatedEpochMs = now - (18 * hourMs),
                attendedEpochMs = now - (18 * hourMs),
                responsible = "Don Manuel Ramos",
                lastReadingEpochMs = now - (20 * hourMs),
                readingSource = ReadingSource.DEMO_SEED,
                groupKey = "P-01-30"
            )
            val pastAlertId = db.irrigationAlertDao().insertAlert(pastAlert)
            db.alertEventDao().insertEvent(
                AlertEventEntity(
                    alertId = pastAlertId,
                    fromStatus = "PENDING",
                    toStatus = "ATTENDED",
                    timestampEpochMs = now - (18 * hourMs),
                    userId = "USR-01",
                    userName = "Don Manuel Ramos",
                    observations = "Riego por goteo aplicado."
                )
            )

            db.irrigationActionDao().insertAction(
                IrrigationActionEntity(
                    alertId = pastAlertId,
                    plotId = "P-01",
                    actionType = "IRRIGATED",
                    timestampEpochMs = now - (18 * hourMs),
                    userId = "USR-01",
                    userName = "Don Manuel Ramos",
                    observations = "Riego por goteo aplicado durante 3.5 horas según turno de agua.",
                    attendedWithin24h = true,
                    previousStatus = "PENDING",
                    newStatus = "ATTENDED"
                )
            )

            // 7. Initial Water Usage Records (m3/ha) - origen manual demostrativo
            val waterUsage = listOf(
                WaterUsageRecordEntity(plotId = "P-01", dateEpochMs = now - (7 * 24 * hourMs), volumeM3 = 1800.0, areaHectares = 4.5, m3PerHectare = 400.0, notes = "Riego goteo sector A", source = WaterSource.MANUAL, createdBy = "Don Manuel Ramos"),
                WaterUsageRecordEntity(plotId = "P-01", dateEpochMs = now - (14 * 24 * hourMs), volumeM3 = 1950.0, areaHectares = 4.5, m3PerHectare = 433.3, notes = "Riego goteo quincenal", source = WaterSource.MANUAL, createdBy = "Don Manuel Ramos"),
                WaterUsageRecordEntity(plotId = "P-02", dateEpochMs = now - (10 * 24 * hourMs), volumeM3 = 3600.0, areaHectares = 6.0, m3PerHectare = 600.0, notes = "Riego por gravedad canal lateral", source = WaterSource.MANUAL, createdBy = "Don Manuel Ramos")
            )
            db.waterUsageDao().insertRecords(waterUsage)

            // 8. Exploratory Fruit Discard Records
            val fruitDiscards = listOf(
                FruitDiscardRecordEntity(plotId = "P-01", dateEpochMs = now - (15 * 24 * hourMs), discardPercent = 7.5, reason = "WATER_STRESS", notes = "Monitoreo preliminar cuajado", responsible = "Don Manuel Ramos", createdAtEpochMs = now - (15 * 24 * hourMs)),
                FruitDiscardRecordEntity(plotId = "P-02", dateEpochMs = now - (12 * 24 * hourMs), discardPercent = 9.2, reason = "FRUIT_CRACKING", notes = "Rajado tras fluctuación de humedad", responsible = "Don Manuel Ramos", createdAtEpochMs = now - (12 * 24 * hourMs))
            )
            db.fruitDiscardDao().insertRecords(fruitDiscards)

            // 9. Example calendar events (demostrativos)
            db.calendarEventDao().insertEvent(
                CalendarEventEntity(
                    plotId = "P-01",
                    title = "Inspección de humedad y riego",
                    type = "INSPECTION",
                    dateEpochMs = now + (24 * hourMs),
                    notes = "Verificar tensiómetros y estado de goteros. Evento demostrativo.",
                    status = "SCHEDULED",
                    createdEpochMs = now,
                    createdBy = "Ing. Carlos Mendoza"
                )
            )
            db.calendarEventDao().insertEvent(
                CalendarEventEntity(
                    plotId = "P-02",
                    title = "Riego programado por gravedad",
                    type = "IRRIGATION",
                    dateEpochMs = now + (2 * 24 * hourMs),
                    notes = "Turno de agua demostrativo. Confirmar con la junta de usuarios.",
                    status = "SCHEDULED",
                    createdEpochMs = now,
                    createdBy = "Ing. Carlos Mendoza"
                )
            )
        }
    }
}
