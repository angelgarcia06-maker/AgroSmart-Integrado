# Documentación técnica — AgroSmart Field 1.1.0

Este documento describe la arquitectura, los cambios de base de datos, el protocolo MQTT/Wokwi, la generación de reportes, las pruebas y las limitaciones conocidas de la versión `1.1.0` (`versionCode 8`).

---

## 1. Resumen de la versión

| Elemento | Valor |
|---|---|
| `applicationId` | `com.agrosmart.field` |
| `versionName` | `1.1.0` |
| `versionCode` | `8` |
| `minSdk` | 26 (Android 8.0) |
| `targetSdk` / `compileSdk` | 35 |
| Kotlin | 2.2.10 |
| AGP | 9.4.1 |
| Compose BOM | 2026.02.01 |
| Room | 2.8.5, esquema exportado en `app/schemas/` |
| JDK de Gradle | 21 |

La versión 1.1.0 conserva las correcciones de 1.0.6 y amplía la app con interfaz responsiva, herramientas de campo, reportes, ciclo de vida de alertas y el canal de escenarios Wokwi.

---

## 2. Arquitectura

La app sigue una separación por capas con un repositorio como fuente única de verdad.

```text
UI Compose (screens + components)
        │  StateFlow / callbacks
        ▼
AgroSmartViewModel
        │
        ▼
AgroSmartRepository ──────► DemoPreferences (DataStore)
        │
        ├──► Room (AgroSmartDatabase, DAOs, entidades)
        ├──► IrrigationRulesEngine (reglas puras)
        ├──► InsightsEngine (observaciones locales)
        ├──► ReportData + generadores PDF/XLSX/CSV
        └──► LocalTelemetrySimulator / WokwiTelemetrySource (MQTT)
```

### Responsabilidades

* **`data/local`**: entidades Room, DAOs reactivos (`Flow`) y preferencias locales.
* **`data/repository/AgroSmartRepository.kt`**: procesa lecturas, evalúa reglas, crea y actualiza alertas, registra eventos, gestiona respaldos, purgas y configuración de dispositivos.
* **`domain/rules/IrrigationRulesEngine.kt`**: lógica pura de umbrales, histéresis y persistencia; no depende de Android.
* **`domain/tools/WaterCalculator.kt`**: cálculo puro de volumen, m³/ha y costo; devuelve `null` si falta un dato.
* **`domain/tools/InsightsEngine.kt`**: observaciones explicables basadas en lecturas, umbrales, alertas y consumo.
* **`domain/reports`**: modelo del reporte y generadores sin servicios externos.
* **`simulation/WokwiTelemetrySource.kt`**: conexión MQTT, validación de telemetría, sesiones y comandos de escenario.
* **`presentation`**: pantallas Compose, navegación y ViewModel.
* **`ui`**: tema Material 3, componentes compartidos, gráficos Canvas, perfil de suelo y helpers responsivos.

### Flujo de una lectura

1. La fuente (simulador local o Wokwi) entrega una lectura validada.
2. El repositorio descarta mensajes con firma, revisión, parcela o valores inválidos.
3. Se persiste la lectura con su origen (`DEMO_SEED`, `LOCAL_SIMULATOR`, `WOKWI`, `MANUAL` o `PHYSICAL_SENSOR`).
4. El motor de reglas evalúa el umbral de la profundidad y la parcela.
5. Si corresponde, se crea o reutiliza una alerta activa y se registra el evento.
6. Las notificaciones se deduplican y respetan el ciclo de vida de la alerta.

---

## 3. Base de datos Room

### Versión y migración

* Versión anterior: **1**.
* Versión actual: **2**.
* Migración explícita: `AgroSmartDatabase.MIGRATION_1_2`.
* No se usa `fallbackToDestructiveMigration`.
* Las columnas nuevas son anulables para conservar datos existentes.
* Se añadieron índices para consultas por parcela, profundidad y fecha.
* El esquema exportado se encuentra en `app/schemas/com.agrosmart.field.data.local.AgroSmartDatabase/2.json`.

La migración:

* Añade metadatos de ubicación a `plots`.
* Añade metadatos de dispositivo y error a `sensors`.
* Añade origen y calidad a `sensor_readings`.
* Añade histéresis y persistencia a `irrigation_thresholds`.
* Añade ciclo de vida, recordatorios y trazabilidad a `irrigation_alerts`.
* Añade estado anterior/nuevo a `irrigation_actions`.
* Amplía `water_usage_records`, `fruit_discard_records` y `connectivity_incidents`.
* Crea `alert_events`, `calendar_events` y `telemetry_sessions`.
* Normaliza datos heredados: `updatedEpochMs`, `attendedEpochMs`, origen de lecturas y origen de consumo.

### Tablas

| Tabla | Propósito |
|---|---|
| `users` | Perfiles de productor y técnico con parcelas asignadas. |
| `plots` | Parcelas, cultivo, superficie, productor y ubicación opcional. |
| `sensors` | Sensores por profundidad, estado y última transmisión. |
| `sensor_readings` | Lecturas de humedad, ambiente opcional, origen y calidad. |
| `irrigation_thresholds` | Umbrales mínimo/máximo por parcela y profundidad. |
| `irrigation_alerts` | Alertas con ciclo de vida, recordatorios y trazabilidad. |
| `irrigation_actions` | Decisiones de riego y adherencia a 24 h. |
| `alert_events` | Línea de tiempo de cambios de estado de cada alerta. |
| `water_usage_records` | Volumen, m³/ha, costo, caudal y duración. |
| `fruit_discard_records` | Porcentaje de descarte, motivo y kilos opcionales. |
| `connectivity_incidents` | Caídas y recuperaciones de sensores. |
| `threshold_audit_logs` | Bitácora de cambios de umbrales. |
| `calendar_events` | Riegos, inspecciones, observaciones y recordatorios. |
| `telemetry_sessions` | Sesiones MQTT con mensajes válidos, inválidos y descartados. |

### Datos sembrados

La base se crea con dos usuarios, cinco parcelas, dos sensores por parcela, umbrales iniciales, lecturas de demostración, alertas de ejemplo, consumo de agua, descartes y eventos de calendario. Todo dato sembrado se marca como `DEMO_SEED` o se identifica como demostrativo en la interfaz.

No se siembran coordenadas. La ubicación solo se guarda cuando el usuario la registra desde el detalle de parcela.

---

## 4. Motor de reglas y alertas

### Evaluación

* Umbral mínimo y máximo por parcela/profundidad.
* Histéresis configurable para evitar oscilaciones.
* Persistencia de lecturas para confirmar una condición.
* Evaluación independiente a 30 cm y 60 cm.
* Mensajes prudentes que indican revisar la parcela antes de regar.

### Ciclo de vida

```text
DETECTED ──► PENDING ──► IN_REVIEW ──► ATTENDED
   │            │            │
   └────────────┴────────────┴──────► RECOVERED / CLOSED
```

* **Activas:** `DETECTED`, `PENDING`, `IN_REVIEW`.
* **Atendidas:** `ATTENDED` y el estado heredado `REVIEWED`.
* **Cerradas:** `RECOVERED`, `CLOSED` y el estado heredado `DISMISSED`.
* Cada transición registra un `AlertEventEntity` con usuario, fecha y observaciones.
* Las fechas de atención y cierre se escriben una sola vez y no se mutan al volver a guardar.
* Las notificaciones se deduplican por alerta y estado.
* Los recordatorios respetan el intervalo configurado y `lastReminderEpochMs`.

### Adherencia

La adherencia a 24 h solo considera decisiones decisivas (`IRRIGATED` o `NOT_IRRIGATED`). Las alertas en revisión no cuentan. El cálculo se documenta en el propio reporte.

---

## 5. Protocolo MQTT y Wokwi

### Topics

| Topic | Dirección | Contenido |
|---|---|---|
| `agrosmart/480870245162689537/config/v2` | App → firmware | Revisión, binding, parcela, umbrales y lecturas iniciales. |
| `agrosmart/480870245162689537/telemetry/v2` | Firmware → app | Lecturas, estado y confirmación de escenario. |
| `agrosmart/480870245162689537/scenario/v2` | App → firmware | Modo solicitado con identificador de comando. |

### Configuración

Formato separado por `|`:

```text
revision|binding|plotId|min30|max30|min60|max60|initial30|initial60
```

* `revision` y `binding` son hexadecimales de 32 caracteres.
* El firmware valida longitudes, rangos 0–100 y que el mínimo sea menor que el máximo.
* Si cambia la parcela o el binding, reinicia el modo manual y carga las lecturas iniciales.

### Telemetría

```json
{
  "station": "AGROSMART-DEMO-01",
  "simulated": true,
  "plotId": "P-01",
  "revision": "…",
  "h30": 31.2,
  "h60": 34.7,
  "state30": "NORMAL",
  "state60": "NORMAL",
  "mode": "MANUAL",
  "scenarioCommandId": "opcional-16-hex"
}
```

La app descarta mensajes retenidos, con estación distinta, `simulated` falso, revisión o parcela que no coincidan, o valores fuera de 0–100. Las lecturas inválidas se contabilizan en la sesión de telemetría sin bloquear el callback MQTT.

### Escenarios

Formato:

```text
revision|binding|plotId|MODE|commandId
```

* `MODE` ∈ `MANUAL`, `NORMAL`, `BAJA`, `CRITICA`.
* `commandId` es un hexadecimal de 16 caracteres generado por la app.
* El firmware solo acepta el comando si revisión, binding y parcela coinciden.
* El comando se aplica y la telemetría siguiente incluye `scenarioCommandId`.
* La app marca `CONFIRMADO` solo si el `commandId` y el modo coinciden con la telemetría válida.
* Si pasan 20 s sin confirmación, el estado pasa a `SIN ACK`.

### Broker y TLS

* Broker por defecto: `tcp://broker.hivemq.com:1883`.
* Alternativa TLS: `ssl://broker.hivemq.com:8883`.
* Usuario y contraseña son opcionales.
* La configuración se guarda en DataStore.
* **Limitación:** la contraseña no se cifra con una clave adicional; se recomienda TLS y un broker de prueba.

### Firmware de referencia

`prototype/wokwi/sketch.ino` se suscribe a configuración y escenarios, valida los mensajes, aplica el modo y publica la confirmación. El proyecto remoto de Wokwi no se modifica desde este repositorio: para probar el circuito completo hay que actualizar el sketch en Wokwi.

---

## 6. Reportes

### Datos

`ReportData` reúne parcelas, lecturas, alertas, decisiones, consumo de agua, descartes, cambios de umbral y fuentes de telemetría.

* Humedad promedio: `null` si no hay lecturas válidas; nunca se sustituye por cero.
* Consumo total: suma de registros realmente almacenados.
* No existe una meta arbitraria de 400 m³/ha.
* La selección de parcelas no está limitada a cuatro.

### Formatos

* **PDF:** `android.graphics.pdf.PdfDocument`, A4, con paginación y tablas. Limita la tabla a 80 alertas/decisiones y 40 registros de agua/descarte; el detalle completo está en XLSX/CSV.
* **XLSX:** ZIP/XML generado sin dependencias externas, con hojas de resumen, lecturas, alertas, acciones, agua, descartes y auditoría.
* **CSV:** texto UTF-8 generado en Kotlin puro.

### Guardado y compartición

* La vista previa es un resumen dentro de la app.
* El guardado usa `ActivityResultContracts.CreateDocument` (SAF).
* La compartición usa `FileProvider` con autoridad `${applicationId}.fileprovider` y rutas de caché en `res/xml/file_paths.xml`.
* Los archivos temporales se escriben en `cacheDir/reportes`.

---

## 7. Herramientas de campo

### Calculadora de agua

```text
volumen = caudal (m³/h) × duración (h)
m³/ha   = volumen / superficie (ha)
costo   = costo por m³ × volumen (opcional)
```

Rechaza valores nulos, no finitos, negativos o cero en caudal, duración y superficie. Acepta coma o punto decimal.

### Descarte de fruta

Registra porcentaje, motivo (`WATER_STRESS`, `FRUIT_CRACKING`, `OTHER`), notas y kilos opcionales. Los kilos no informados quedan `null`, no `0`.

### Calendario

Eventos por parcela con tipo, fecha, estado y recordatorio opcional. Se pueden marcar como realizados o cancelar/eliminar.

### Observaciones locales

`InsightsEngine` genera mensajes explicables por parcela y profundidad:

* Sin lectura: indica ausencia de datos y aclara que no se asume 0 %.
* Sin umbral: advierte que no se puede evaluar.
* Humedad crítica o baja: muestra lectura y umbral.
* Humedad alta: sugiere evitar riegos innecesarios.
* Alertas activas y consumo medio: resumen con evidencia.

No usa modelos remotos ni datos inventados.

### Ubicación

* Permisos `ACCESS_FINE_LOCATION` y `ACCESS_COARSE_LOCATION`.
* Captura GPS solo tras una acción explícita del usuario.
* Alternativa de coordenadas manuales validadas.
* Apertura de la ubicación con una intención externa.
* No se incluyen mosaicos de mapas ni MapLibre.

---

## 8. Interfaz responsiva y accesibilidad

* Breakpoints y helpers en `ui/Responsive.kt`.
* Anchuras objetivo: 320, 360, 393, 412 y 600+ dp.
* Escala de fuente hasta 200 %.
* Orientación horizontal y modo oscuro.
* Objetivos táctiles mínimos de 48 dp.
* Formularios con desplazamiento y ajuste ante el teclado.
* Uso de `WindowInsets` para barras del sistema.
* Colores mediante tokens de `MaterialTheme`; los colores estáticos se reservan para Canvas.

---

## 9. Seguridad y privacidad

* No se versionan credenciales MQTT ni `local.properties`.
* La configuración MQTT se guarda localmente en DataStore.
* El respaldo JSON es de solo lectura y se exporta mediante SAF; no hay restauración automática.
* `FileProvider` no está exportado y solo comparte rutas de caché declaradas.
* La app no solicita ubicación en segundo plano.
* Las notificaciones requieren el permiso `POST_NOTIFICATIONS` en Android 13+.
* Limitación: la contraseña MQTT no tiene cifrado adicional más allá del almacenamiento privado de la app.

---

## 10. Pruebas

### Ejecutadas en el entorno de desarrollo

```powershell
.\gradlew.bat :app:compileDebugKotlin --console=plain
.\gradlew.bat testDebugUnitTest --console=plain
```

Resultado: **16 pruebas unitarias aprobadas**.

| Archivo | Pruebas | Cobertura |
|---|---:|---|
| `IrrigationRulesEngineTest.kt` | 9 | Umbrales, severidad, histéresis, persistencia, deduplicación y mensajes. |
| `WaterCalculatorTest.kt` | 3 | Volumen, m³/ha, costo, valores inválidos y coma decimal. |
| `InsightsEngineTest.kt` | 4 | Datos ausentes, lectura crítica, alerta activa y consumo. |

### Pruebas pendientes

* Pruebas instrumentadas de Room y migración 1 → 2 en dispositivo/emulador.
* Pruebas de interfaz para 320 dp, 200 % de fuente, horizontal y modo oscuro.
* Prueba de extremo a extremo con el sketch actualizado en el proyecto remoto de Wokwi.
* Validación en un dispositivo físico con GPS y almacenamiento externo.

No se declaran como ejecutadas las pruebas que no se pudieron correr.

---

## 11. Compilación y verificación

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug --console=plain
```

Salidas:

* APK de depuración: `app/build/outputs/apk/debug/app-debug.apk`.
* Copia de entrega en la raíz: `AgroSmart-Field-debug.apk`.
* Esquema Room: `app/schemas/com.agrosmart.field.data.local.AgroSmartDatabase/2.json`.

Verificación de versión:

```powershell
Select-String -Path app\build.gradle.kts -Pattern 'versionCode|versionName'
```

Debe mostrar `versionCode = 8` y `versionName = "1.1.0"`.

---

## 12. Limitaciones conocidas

1. El proyecto remoto de Wokwi no puede actualizarse desde el repositorio; solo se entrega el sketch de referencia.
2. La contraseña MQTT se almacena en DataStore sin cifrado adicional.
3. No se añadieron mapas ni mosaicos; la ubicación se abre en una app externa.
4. El reporte PDF limita las tablas largas; XLSX y CSV contienen el detalle completo.
5. El respaldo JSON no tiene restauración automática.
6. No se ejecutaron pruebas instrumentadas ni de interfaz por falta de emulador/ADB.
7. Los datos sembrados son demostrativos y no constituyen una recomendación agronómica validada.

---

## 13. Solución de problemas

| Síntoma | Revisión |
|---|---|
| Wokwi no confirma un escenario | Verificar que el sketch remoto incluya la suscripción a `scenario/v2`; revisar revisión, binding y parcela. |
| MQTT no conecta | Comprobar URI, puerto, TLS y credenciales en el centro de dispositivos. |
| No aparecen lecturas | Confirmar que el firmware publique en `telemetry/v2` con la estación, revisión y parcela correctas. |
| El reporte no se guarda | Verificar que el selector SAF tenga permiso sobre la carpeta destino. |
| No se comparte el archivo | Confirmar que `FileProvider` esté instalado y que exista el archivo en caché. |
| La migración falla | No usar builds con otra firma sobre la misma instalación; revisar el esquema exportado y los logs de Room. |

---

## 14. Descargo

Los valores, umbrales y registros incluidos son demostrativos o simulados. No sustituyen una evaluación agronómica profesional ni deben usarse para decisiones críticas de riego sin verificación en campo.
