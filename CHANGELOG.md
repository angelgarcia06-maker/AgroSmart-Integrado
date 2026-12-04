# Changelog

Todos los cambios relevantes de AgroSmart Field se documentan en este archivo.

## [1.1.0] - 2026-12-03

Versión `versionCode 8`. Actualización integral de la app, la base de datos local y el protocolo de simulación.

### Añadido

* **Dashboard operativo** con prioridades, alertas activas, gráfica basada en lecturas reales y origen de cada dato.
* **Perfil de suelo interactivo** y selector de historial de 24 h, 7, 30, 90 días y todo.
* **Centro de reportes** con selección múltiple de parcelas, rangos, vista previa y exportación PDF, XLSX y CSV.
* **Guardado y compartición** de reportes con Storage Access Framework y `FileProvider`.
* **Centro de dispositivos** con configuración MQTT, TLS opcional, activación de Wokwi por parcela y sesiones de telemetría.
* **Escenarios Wokwi confirmados**: comandos con identificador, estado de envío y confirmación por telemetría válida.
* **Ciclo de vida ampliado de alertas** (`DETECTED`, `IN_REVIEW`, `ATTENDED`, `RECOVERED`, `CLOSED`) con filtros y línea de tiempo.
* **Recordatorios de alertas** configurables y deduplicados.
* **Herramientas de campo**: calculadora de agua, descarte de fruta, calendario, observaciones locales y registro de ubicación.
* **Observaciones locales explicables**, derivadas de lecturas, umbrales, alertas y consumo registrado.
* **Respaldo JSON de solo lectura** con todas las tablas y purga de lecturas antiguas.
* **Selector de tema** sistema/claro/oscuro y esquemas Material 3 completos.
* **Interfaz responsiva** para 320–600+ dp, escala de fuente hasta 200 %, horizontal, modo oscuro y objetivos táctiles de 48 dp.
* **Migración Room 1 → 2** explícita, con nuevas tablas, índices y conservación de datos existentes.
* **Pruebas unitarias** para la calculadora de agua y el motor de observaciones.
* Documentación técnica y este changelog.

### Corregido

* `ReportsScreen.kt` ya no limita los reportes a `visiblePlots.take(4)`.
* Se eliminó la línea base arbitraria de 400 m³/ha de los reportes.
* Se reparó el texto con codificación UTF-8 dañada (mojibake) en código y documentación.
* Se corrigió el ciclo de vida de las alertas: estados coherentes, fechas de atención/cierre sin mutaciones incorrectas y sin notificaciones duplicadas.
* Se validan los campos numéricos antes de guardar decisiones, umbrales, agua, descartes y calendario.
* Se evitan lecturas obsoletas de Wokwi al cambiar de parcela o revisión.
* Se distingue la ausencia de datos de un valor cero en dashboard, detalle, reportes y observaciones.
* Se eliminaron los valores ambientales, meteorológicos y de coordenadas inventados.
* Se corrigió el guardado de reportes para no actualizar la fecha de respaldo.
* Se corrigieron errores de compilación por argumentos nombrados en las tarjetas de profundidad.
* Se eliminaron colores estáticos innecesarios en favor de los tokens de `MaterialTheme`.
* Se mejoró la protección contra carreras al procesar telemetría y sesiones MQTT.

### Cambiado

* La app pasa de `1.0.6` (build 7) a `1.1.0` (build 8).
* La base de datos Room pasa de versión 1 a 2 con migración explícita y sin `fallbackToDestructiveMigration`.
* El protocolo MQTT se amplía con `agrosmart/480870245162689537/scenario/v2` y el campo `scenarioCommandId` en telemetría.
* El sketch de Wokwi se suscribe a escenarios, valida revisión/binding/parcela y confirma por telemetría.
* Los reportes se generan localmente con `PdfDocument`, un escritor XLSX ZIP/XML sin dependencias y CSV en Kotlin puro.
* El respaldo se expone como exportación JSON de solo lectura; no hay restauración automática.

### Seguridad y limitaciones conocidas

* Las credenciales MQTT se guardan en DataStore local sin cifrado adicional. Se recomienda TLS y un broker de prueba.
* El proyecto remoto de Wokwi no se actualiza desde este repositorio; solo se entrega el sketch de referencia.
* No se añadió MapLibre ni mosaicos de mapas; la ubicación se abre con una intención externa.
* No se ejecutaron pruebas instrumentadas ni de interfaz por falta de emulador/ADB en el entorno de compilación.

### Pruebas ejecutadas

* `.\gradlew.bat testDebugUnitTest --console=plain`: 16 pruebas aprobadas.
* `.\gradlew.bat :app:compileDebugKotlin --console=plain`: compilación correcta con advertencias de obsolescencia.
* `.\gradlew.bat testDebugUnitTest assembleDebug`: ejecutado al cierre de la versión; ver el informe de entrega para el resultado final y la ruta del APK.

## [1.0.6] - 2026-10-30

* Integración MQTT con Wokwi y reinicio al cambiar de parcela.
* Correcciones de alertas y ajustes de la versión anterior.
* APK de depuración build 7.
