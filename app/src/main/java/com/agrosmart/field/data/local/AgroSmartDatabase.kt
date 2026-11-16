package com.agrosmart.field.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.agrosmart.field.data.local.dao.ConnectivityIncidentDao
import com.agrosmart.field.data.local.dao.FruitDiscardDao
import com.agrosmart.field.data.local.dao.IrrigationActionDao
import com.agrosmart.field.data.local.dao.IrrigationAlertDao
import com.agrosmart.field.data.local.dao.IrrigationThresholdDao
import com.agrosmart.field.data.local.dao.PlotDao
import com.agrosmart.field.data.local.dao.SensorDao
import com.agrosmart.field.data.local.dao.SensorReadingDao
import com.agrosmart.field.data.local.dao.ThresholdAuditLogDao
import com.agrosmart.field.data.local.dao.UserDao
import com.agrosmart.field.data.local.dao.WaterUsageDao
import com.agrosmart.field.data.local.entity.ConnectivityIncidentEntity
import com.agrosmart.field.data.local.entity.FruitDiscardRecordEntity
import com.agrosmart.field.data.local.entity.IrrigationActionEntity
import com.agrosmart.field.data.local.entity.IrrigationAlertEntity
import com.agrosmart.field.data.local.entity.IrrigationThresholdEntity
import com.agrosmart.field.data.local.entity.PlotEntity
import com.agrosmart.field.data.local.entity.SensorEntity
import com.agrosmart.field.data.local.entity.SensorReadingEntity
import com.agrosmart.field.data.local.entity.ThresholdAuditLogEntity
import com.agrosmart.field.data.local.entity.UserEntity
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
        IrrigationActionEntity::class,
        WaterUsageRecordEntity::class,
        FruitDiscardRecordEntity::class,
        ConnectivityIncidentEntity::class,
        ThresholdAuditLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AgroSmartDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun plotDao(): PlotDao
    abstract fun sensorDao(): SensorDao
    abstract fun sensorReadingDao(): SensorReadingDao
    abstract fun irrigationThresholdDao(): IrrigationThresholdDao
    abstract fun irrigationAlertDao(): IrrigationAlertDao
    abstract fun irrigationActionDao(): IrrigationActionDao
    abstract fun waterUsageDao(): WaterUsageDao
    abstract fun fruitDiscardDao(): FruitDiscardDao
    abstract fun connectivityIncidentDao(): ConnectivityIncidentDao
    abstract fun thresholdAuditLogDao(): ThresholdAuditLogDao

    companion object {
        @Volatile
        private var INSTANCE: AgroSmartDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AgroSmartDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AgroSmartDatabase::class.java,
                    "agrosmart_field.db"
                )
                    .fallbackToDestructiveMigration()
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

            // 2. Pilot Plots (Tambogrande, Piura)
            val plots = listOf(
                PlotEntity("P-01", "Parcela 01 - El Algarrobo", "Tambogrande, Valle San Lorenzo", "MANGO_KENT", 4.5, "DRIP", "USR-01", "Don Manuel Ramos", "ACTIVE"),
                PlotEntity("P-02", "Parcela 02 - San Isidro", "Tambogrande, Malingas", "MANGO_KENT", 6.0, "GRAVITY", "USR-01", "Don Manuel Ramos", "ACTIVE"),
                PlotEntity("P-03", "Parcela 03 - La Esperanza", "Tambogrande, CP3", "MANGO_EDWARD", 3.2, "DRIP", "USR-03", "Rosa Palacios", "ACTIVE"),
                PlotEntity("P-04", "Parcela 04 - Santa Margarita", "Tambogrande, Tejedores", "MANGO_KENT", 7.8, "GRAVITY", "USR-04", "José Flores", "ACTIVE"),
                PlotEntity("P-05", "Parcela 05 - Valle Hermoso", "Tambogrande, Hualtaco", "MANGO_EDWARD", 2.4, "DRIP", "USR-05", "Alberto Cruz", "ACTIVE")
            )
            db.plotDao().insertPlots(plots)

            // 3. Sensors (at 30 cm and 60 cm for each plot)
            val sensors = mutableListOf<SensorEntity>()
            plots.forEachIndexed { index, plot ->
                val s1Id = "SE-TB-${String.format("%02d", index * 2 + 1)}"
                val s2Id = "SE-TB-${String.format("%02d", index * 2 + 2)}"
                sensors.add(SensorEntity(s1Id, plot.id, 30, "ACTIVE", now - (5 * 60_000L), 30, 48, 47))
                sensors.add(SensorEntity(s2Id, plot.id, 60, "ACTIVE", now - (5 * 60_000L), 30, 48, 48))
            }
            db.sensorDao().insertSensors(sensors)

            // 4. Default thresholds per plot and depth
            val thresholds = mutableListOf<IrrigationThresholdEntity>()
            plots.forEach { plot ->
                // Mango Kent / Edward in sandy-loam Piura soil: 30cm min ~28%, 60cm min ~26%
                thresholds.add(IrrigationThresholdEntity(
                    plotId = plot.id,
                    depthCm = 30,
                    minMoisturePercent = 28.0,
                    maxMoisturePercent = 42.0,
                    updatedEpochMs = now,
                    updatedBy = "Ing. Carlos Mendoza",
                    reason = "Configuración inicial piloto mango floración"
                ))
                thresholds.add(IrrigationThresholdEntity(
                    plotId = plot.id,
                    depthCm = 60,
                    minMoisturePercent = 26.0,
                    maxMoisturePercent = 40.0,
                    updatedEpochMs = now,
                    updatedBy = "Ing. Carlos Mendoza",
                    reason = "Configuración inicial estrato radicular profundo"
                ))
            }
            db.irrigationThresholdDao().insertThresholds(thresholds)

            // 5. Historical Sensor Readings (Last 24-48 hours of realistic data)
            val readings = mutableListOf<SensorReadingEntity>()
            plots.forEachIndexed { pIdx, plot ->
                for (i in 12 downTo 0) {
                    val t = now - (i * 2 * hourMs)
                    val baseMoisture30 = when (plot.id) {
                        "P-01" -> 31.2 - (i * 0.3)
                        "P-02" -> 27.4 + (i * 0.2) // below threshold in recent hours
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
                            isSimulated = true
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
                            isSimulated = true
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
                createdEpochMs = now - (3 * hourMs)
            )
            val alertId = db.irrigationAlertDao().insertAlert(alert)

            // Past reviewed alert for history & adherence calculation
            val pastAlert = IrrigationAlertEntity(
                plotId = "P-01",
                plotName = "Parcela 01 - El Algarrobo",
                depthCm = 30,
                currentMoisturePercent = 26.8,
                thresholdPercent = 28.0,
                message = "Parcela 01: la humedad a 30 cm está por debajo del umbral configurado. Revise las condiciones del suelo.",
                severity = "WARNING",
                status = "REVIEWED",
                createdEpochMs = now - (20 * hourMs),
                reviewedEpochMs = now - (18 * hourMs),
                reviewedBy = "Don Manuel Ramos"
            )
            val pastAlertId = db.irrigationAlertDao().insertAlert(pastAlert)

            db.irrigationActionDao().insertAction(
                IrrigationActionEntity(
                    alertId = pastAlertId,
                    plotId = "P-01",
                    actionType = "IRRIGATED",
                    timestampEpochMs = now - (18 * hourMs),
                    userId = "USR-01",
                    userName = "Don Manuel Ramos",
                    observations = "Riego por goteo aplicado durante 3.5 horas según turno de agua.",
                    attendedWithin24h = true
                )
            )

            // 7. Initial Water Usage Records (m3/ha)
            val waterUsage = listOf(
                WaterUsageRecordEntity(plotId = "P-01", dateEpochMs = now - (7 * 24 * hourMs), volumeM3 = 1800.0, areaHectares = 4.5, m3PerHectare = 400.0, notes = "Riego goteo sector A"),
                WaterUsageRecordEntity(plotId = "P-01", dateEpochMs = now - (14 * 24 * hourMs), volumeM3 = 1950.0, areaHectares = 4.5, m3PerHectare = 433.3, notes = "Riego goteo quincenal"),
                WaterUsageRecordEntity(plotId = "P-02", dateEpochMs = now - (10 * 24 * hourMs), volumeM3 = 3600.0, areaHectares = 6.0, m3PerHectare = 600.0, notes = "Riego por gravedad canal lateral")
            )
            db.waterUsageDao().insertRecords(waterUsage)

            // 8. Exploratory Fruit Discard Records
            val fruitDiscards = listOf(
                FruitDiscardRecordEntity(plotId = "P-01", dateEpochMs = now - (15 * 24 * hourMs), discardPercent = 7.5, reason = "WATER_STRESS", notes = "Monitoreo preliminar cuajado"),
                FruitDiscardRecordEntity(plotId = "P-02", dateEpochMs = now - (12 * 24 * hourMs), discardPercent = 9.2, reason = "FRUIT_CRACKING", notes = "Rajado tras fluctuación de humedad")
            )
            db.fruitDiscardDao().insertRecords(fruitDiscards)
        }
    }
}

