# AgroSmart Field (v1.0.6)

[![Android Version](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-brightgreen.svg)](https://developer.android.com)
[![Target SDK](https://img.shields.io/badge/Target%20SDK-35%20(Android%2015)-blue.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-purple.svg)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-darkgreen.svg)](https://developer.android.com/jetpack/compose)
[![Architecture](https://img.shields.io/badge/Architecture-MVVM%20%2B%20Clean-orange.svg)]()
[![Status](https://img.shields.io/badge/Build-Success-success.svg)]()

> AplicaciÃ³n mÃ³vil nativa en Android para la optimizaciÃ³n y toma de decisiones de riego en parcelas piloto de cultivo de mango (variedades Kent y Edward) en Tambogrande, Valle San Lorenzo, Piura.

---

## APK de prueba

Descarga [AgroSmart Field 1.0.6 para Android](./AgroSmart-Field-debug.apk). Es el APK de depuraciÃ³n (build 7) que incluye la integraciÃ³n MQTT con Wokwi y el reinicio al cambiar de parcela.

Si compilas el cÃ³digo en Android Studio, el APK se genera en `app/build/outputs/apk/debug/app-debug.apk`.

---

## ðŸŒ¿ VisiÃ³n General del Proyecto

**AgroSmart Field** es una herramienta agronÃ³mica orientada tanto al **pequeÃ±o productor agrÃ­cola** como al **tÃ©cnico de asociaciÃ³n de regantes**. Su objetivo es transformar las lecturas de humedad del suelo en dos estratos crÃ­ticos (30 cm y 60 cm) en recomendaciones accionables de riego, reduciendo el desperdicio de agua y previniendo el estrÃ©s hÃ­drico o rajado de fruta.

### Identidad Visual y Experiencia de Usuario
DiseÃ±ada siguiendo los lineamientos de accesibilidad WCAG y Material Design 3 con contraste optimizado:
* **Verde bosque principal (`#166534`):** Identidad agronÃ³mica sobria y profesional.
* **Verde hoja secundario (`#2E7D32`):** Estados Ã³ptimos y de confirmaciÃ³n.
* **Fondo crema (`#F7F8F4`):** ReducciÃ³n de fatiga visual bajo luz solar en campo.
* **Naranja preventivo (`#D97706`):** Alertas de humedad baja antes de alcanzar marchitez.
* **Rojo crÃ­tico (`#B91C1C`):** Alertas crÃ­ticas y caÃ­das de conectividad.
* **Superficies tÃ¡ctiles (`>= 48 dp`):** Botones e interruptores adaptados para uso cÃ³modo con guantes o en campo.

---

## ðŸš€ Funcionalidades Principales

### 1. Perfiles de DemostraciÃ³n Locales
* **Productor AgrÃ­cola:** Visualiza sus parcelas asignadas (ej. Parcela 01 Â«El AlgarroboÂ» y Parcela 02 Â«Los MangosÂ») con interfaz simplificada de acciÃ³n inmediata.
* **TÃ©cnico de la AsociaciÃ³n:** Acceso al piloto completo de 5 parcelas de Tambogrande, ajuste tÃ©cnico de umbrales con bitÃ¡cora de auditorÃ­a y monitoreo de telemetrÃ­a LoRaWAN.

### 2. Dashboard Operativo (Â«Mis parcelasÂ»)
* Saludo personalizado, resumen del estado hÃ­drico global y fecha de Ãºltima transmisiÃ³n.
* **PriorizaciÃ³n de urgencia:** Las parcelas que requieren atenciÃ³n aparecen primero en la lista.
* Acceso rÃ¡pido a alertas pendientes con tarjeta de recomendaciÃ³n de acciÃ³n.

### 3. Detalle de Parcela y Monitoreo Estratificado
* **Estrato Superficial (30 cm):** Zona de absorciÃ³n activa donde las raÃ­ces de mango absorben agua rÃ¡pidamente.
* **Estrato Profundo (60 cm):** Reserva hÃ­drica del perfil de suelo que evita el lavado de nutrientes.
* Contexto microclimÃ¡tico ambiental (temperatura, humedad relativa y viento) con nota explÃ­cita de no diagnÃ³stico de enfermedades.
* GrÃ¡fico de histÃ³rico de humedad de 24-48 horas con lÃ­nea de umbral objetivo rotulada.

### 4. Laboratorio de Pruebas (Simulador de TelemetrÃ­a)
* Generador de lecturas sintÃ©ticas integrado sin depender de hardware fÃ­sico ni internet.
* Presets rÃ¡pidos para demostraciÃ³n en video y evaluaciÃ³n tÃ©cnica:
  * `20%` (Simular humedad bajo umbral -> Alerta inmediata).
  * `25%` (Humedad preventiva).
  * `40%` (Rango Ã³ptimo posterior al riego).
  * `65%` (Capacidad de campo alta).
* Control deslizante (*slider*) para simular valores arbitrarios en 30 cm o 60 cm.
* SimulaciÃ³n de caÃ­da y reconexiÃ³n de enlaces de red de sensores.

### 5. Motor de Reglas y Alertas de Riego
* EvaluaciÃ³n automÃ¡tica segÃºn umbrales mÃ­nimos configurados por parcela y profundidad.
* Mensaje estandarizado con redacciÃ³n prudente:
  > *Â«Humedad baja â€” Parcela 01. El suelo registra 25.4% a 30 cm; mÃ­nimo configurado: 28.0%. Revisa las condiciones de la parcela antes de decidir si corresponde regar.Â»*
* PrevenciÃ³n de alertas duplicadas mientras exista una alerta pendiente activa.

### 6. Registro de Decisiones de Riego
* Registro formal de la decisiÃ³n del agricultor:
  * **ReguÃ©:** Se aplicÃ³ el turno o ciclo de riego.
  * **No reguÃ©:** DecisiÃ³n deliberada (ej. lluvias previstas, suelo hÃºmedo en profundidad).
  * **Pendiente de revisiÃ³n:** En espera de inspecciÃ³n visual en campo.
* CÃ¡lculo en tiempo real de la **Adherencia a tiempo (< 24 horas)**.
* Historial persistente en base de datos local con fecha, hora, usuario y notas.

### 7. Indicadores y Reportes de Piloto
* **Adherencia < 24 h:** `(Alertas atendidas a tiempo / Total alertas) Ã— 100` (Meta propuesta: â‰¥ 70%).
* **Disponibilidad de TelemetrÃ­a:** `(Lecturas recibidas / Lecturas esperadas) Ã— 100` (Meta propuesta: â‰¥ 95%).
* **Consumo de Agua (mÂ³/ha):** Registro y grÃ¡fica de volumen de agua aplicado por hectÃ¡rea (Meta propuesta: reducciÃ³n del 15%).
* **Descarte de Fruta Exploratorio:** Seguimiento exploratorio de pÃ©rdidas por estrÃ©s hÃ­drico o rajado de fruto (Meta propuesta: -10%).
* **Aviso de LÃ­nea Base:** IndicaciÃ³n honesta de datos insuficientes para comparaciÃ³n con campaÃ±as previas.

### 8. AuditorÃ­a y Ajustes
* BitÃ¡cora inmutable de modificaciones de umbrales con usuario, fecha, valores anteriores/nuevos y motivo agronÃ³mico obligatorio.
* Bandeja de SMS simulada localmente (canal mÃ­nimo para zonas rurales sin conectividad de datos).
* BotÃ³n de **Â«Restablecer Datos DemoÂ»** para reiniciar la base de datos a su estado inicial limpio y repetir tomas de grabaciÃ³n sin inconsistencias.

---

## ðŸ› ï¸ TecnologÃ­as y Arquitectura

La aplicaciÃ³n estÃ¡ construida siguiendo las mejores prÃ¡cticas de desarrollo Android moderno:

```
app/src/main/java/com/agrosmart/field/
â”œâ”€â”€ data/
â”‚   â”œâ”€â”€ local/
â”‚   â”‚   â”œâ”€â”€ dao/             # Room DAOs con consultas reactivas Flow
â”‚   â”‚   â”œâ”€â”€ entity/          # Entidades SQLite (Plot, Sensor, Reading, Alert, etc.)
â”‚   â”‚   â”œâ”€â”€ preferences/     # DataStore Preferences para usuario activo y estado simulador
â”‚   â”‚   â””â”€â”€ AgroSmartDatabase.kt
â”‚   â””â”€â”€ repository/          # Repositorio Ãºnico como fuente de verdad
â”œâ”€â”€ domain/
â”‚   â”œâ”€â”€ model/               # Modelos de dominio puros y enums (ActionType, UserRole)
â”‚   â””â”€â”€ rules/               # Motor de alertas puro (IrrigationRulesEngine) con pruebas unitarias
â”œâ”€â”€ notification/            # Notificaciones nativas Android (NotificationManager)
â”œâ”€â”€ presentation/
â”‚   â”œâ”€â”€ navigation/          # Navigation Compose con 4 tabs principales y rutas secundarias
â”‚   â”œâ”€â”€ screens/             # Composables (Dashboard, Plots, PlotDetail, Alerts, Reports, etc.)
â”‚   â””â”€â”€ viewmodel/           # AgroSmartViewModel (StateFlow reactivo con combine)
â”œâ”€â”€ simulation/              # ITelemetrySource y LocalTelemetrySimulator
â””â”€â”€ ui/
    â”œâ”€â”€ components/          # Componentes reutilizables, gauges y grÃ¡ficos Canvas
    â””â”€â”€ theme/               # Color.kt, Type.kt y Theme.kt (Material 3)
```

* **Lenguaje:** Kotlin 2.2.10 (Gradle Kotlin DSL).
* **UI:** Jetpack Compose con Material Design 3.
* **Persistencia:** Room 2.8.5 con KSP (Kotlin Symbol Processing).
* **Concurrencia:** Kotlin Coroutines y StateFlow reactivos.
* **Pruebas:** JUnit 4 con cobertura completa de lÃ³gica de negocio y cÃ¡lculo de mÃ©tricas en `IrrigationRulesEngineTest`.

---

## ðŸ’» CompilaciÃ³n y EjecuciÃ³n desde CÃ³digo

### Requisitos

- JDK 21 para Gradle, segÃºn `gradle/gradle-daemon-jvm.properties`.
- Android SDK Platform 35 y Build-Tools 36.0.0. InstÃ¡lalos desde SDK Manager en Android Studio.
- Emulador o dispositivo con Android 8.0 o superior (API 26+).

### Compilar en Windows

Abre la carpeta del repositorio en Android Studio y sincroniza Gradle. Desde PowerShell, en la raÃ­z:

```powershell
git clone https://github.com/angelgarcia06-maker/AgroSmart-Integrado.git
Set-Location AgroSmart-Integrado
.\gradlew.bat testDebugUnitTest assembleDebug
```

En Linux o macOS, usa `./gradlew testDebugUnitTest assembleDebug`. Para instalar la compilaciÃ³n generada en el emulador, arrastra el APK de `app/build/outputs/apk/debug/` a su ventana. Si antes se instalÃ³ un APK firmado con otra clave, usa un emulador separado para conservar los datos de esa instalaciÃ³n.

### Probar Wokwi

1. Inicia el [proyecto de simulaciÃ³n](https://wokwi.com/projects/482062333302806529). El firmware que acompaÃ±a al cÃ³digo Android estÃ¡ en [prototype/wokwi/sketch.ino](./prototype/wokwi/sketch.ino).
2. En la app, toca el icono del perfil para abrir **Ajustes**. En **Wokwi por MQTT**, elige una **Parcela vinculada** y activa el interruptor.
3. Espera que aparezca **Umbrales sincronizados**. Prueba un escenario con los botones de Wokwi.
4. Cambia de parcela. El LCD debe mostrar el nuevo ID, cargar sus Ãºltimas lecturas guardadas y volver a modo manual.
5. Como tÃ©cnico, edita un umbral en el detalle de la parcela vinculada. Comprueba el nuevo rango en el LCD.

### Hacer cambios

Actualiza `main`, crea una rama para tu correcciÃ³n, ejecuta las pruebas y abre un pull request hacia `main`.
---

## ðŸ“‹ Parcelas Piloto de Tambogrande (Datos Demostrativos)

| ID | Nombre de Parcela | Sector | Cultivo | Superficie | Riego | Productor |
|---|---|---|---|---|---|---|
| `P-01` | Parcela 01 - El Algarrobo | Sector Malingas | Mango Kent | 4.5 ha | Goteo | Don Pedro Yovera |
| `P-02` | Parcela 02 - Los Mangos | Sector Cruceta | Mango Kent | 6.0 ha | Gravedad | Don Pedro Yovera |
| `P-03` | Parcela 03 - San Isidro | Sector Pedregal | Mango Edward | 3.2 ha | Goteo | DoÃ±a MarÃ­a Villegas |
| `P-04` | Parcela 04 - La Esperanza | Sector Tejedores | Mango Kent | 8.0 ha | Gravedad | Don Juan Sandoval |
| `P-05` | Parcela 05 - Santa Rosa | Sector Curumuy | Mango Edward | 2.5 ha | Goteo | DoÃ±a Rosa Carmen |

---

## âš–ï¸ Descargo AgronÃ³mico y MetodolÃ³gico

> **Aviso Importante:** Los valores de telemetrÃ­a y umbrales provistos en esta aplicaciÃ³n corresponden a un entorno de **demostraciÃ³n y simulaciÃ³n tÃ©cnica** para validar la usabilidad y flujo operativo del MVP. No deben utilizarse como recomendaciones agronÃ³micas validadas para la toma de decisiones crÃ­ticas en campo real sin la supervisiÃ³n previa de un ingeniero agrÃ³nomo especialista en riego.

