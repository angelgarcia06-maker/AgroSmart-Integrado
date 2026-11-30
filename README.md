# AgroSmart Field (v1.0.5)

[![Android Version](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-brightgreen.svg)](https://developer.android.com)
[![Target SDK](https://img.shields.io/badge/Target%20SDK-35%20(Android%2015)-blue.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-purple.svg)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-darkgreen.svg)](https://developer.android.com/jetpack/compose)
[![Architecture](https://img.shields.io/badge/Architecture-MVVM%20%2B%20Clean-orange.svg)]()
[![Status](https://img.shields.io/badge/Build-Success-success.svg)]()

> Aplicación móvil nativa en Android para la optimización y toma de decisiones de riego en parcelas piloto de cultivo de mango (variedades Kent y Edward) en Tambogrande, Valle San Lorenzo, Piura.

---

## APK de prueba

Descarga [AgroSmart Field 1.0.5 para Android](./AgroSmart-Field-debug.apk). Es el APK de depuración (build 6) que incluye la integración MQTT con Wokwi y el reinicio al cambiar de parcela.

Si compilas el código en Android Studio, el APK se genera en `app/build/outputs/apk/debug/app-debug.apk`.

---

## 🌿 Visión General del Proyecto

**AgroSmart Field** es una herramienta agronómica orientada tanto al **pequeño productor agrícola** como al **técnico de asociación de regantes**. Su objetivo es transformar las lecturas de humedad del suelo en dos estratos críticos (30 cm y 60 cm) en recomendaciones accionables de riego, reduciendo el desperdicio de agua y previniendo el estrés hídrico o rajado de fruta.

### Identidad Visual y Experiencia de Usuario
Diseñada siguiendo los lineamientos de accesibilidad WCAG y Material Design 3 con contraste optimizado:
* **Verde bosque principal (`#166534`):** Identidad agronómica sobria y profesional.
* **Verde hoja secundario (`#2E7D32`):** Estados óptimos y de confirmación.
* **Fondo crema (`#F7F8F4`):** Reducción de fatiga visual bajo luz solar en campo.
* **Naranja preventivo (`#D97706`):** Alertas de humedad baja antes de alcanzar marchitez.
* **Rojo crítico (`#B91C1C`):** Alertas críticas y caídas de conectividad.
* **Superficies táctiles (`>= 48 dp`):** Botones e interruptores adaptados para uso cómodo con guantes o en campo.

---

## 🚀 Funcionalidades Principales

### 1. Perfiles de Demostración Locales
* **Productor Agrícola:** Visualiza sus parcelas asignadas (ej. Parcela 01 «El Algarrobo» y Parcela 02 «Los Mangos») con interfaz simplificada de acción inmediata.
* **Técnico de la Asociación:** Acceso al piloto completo de 5 parcelas de Tambogrande, ajuste técnico de umbrales con bitácora de auditoría y monitoreo de telemetría LoRaWAN.

### 2. Dashboard Operativo («Mis parcelas»)
* Saludo personalizado, resumen del estado hídrico global y fecha de última transmisión.
* **Priorización de urgencia:** Las parcelas que requieren atención aparecen primero en la lista.
* Acceso rápido a alertas pendientes con tarjeta de recomendación de acción.

### 3. Detalle de Parcela y Monitoreo Estratificado
* **Estrato Superficial (30 cm):** Zona de absorción activa donde las raíces de mango absorben agua rápidamente.
* **Estrato Profundo (60 cm):** Reserva hídrica del perfil de suelo que evita el lavado de nutrientes.
* Contexto microclimático ambiental (temperatura, humedad relativa y viento) con nota explícita de no diagnóstico de enfermedades.
* Gráfico de histórico de humedad de 24-48 horas con línea de umbral objetivo rotulada.

### 4. Laboratorio de Pruebas (Simulador de Telemetría)
* Generador de lecturas sintéticas integrado sin depender de hardware físico ni internet.
* Presets rápidos para demostración en video y evaluación técnica:
  * `20%` (Simular humedad bajo umbral -> Alerta inmediata).
  * `25%` (Humedad preventiva).
  * `40%` (Rango óptimo posterior al riego).
  * `65%` (Capacidad de campo alta).
* Control deslizante (*slider*) para simular valores arbitrarios en 30 cm o 60 cm.
* Simulación de caída y reconexión de enlaces de red de sensores.

### 5. Motor de Reglas y Alertas de Riego
* Evaluación automática según umbrales mínimos configurados por parcela y profundidad.
* Mensaje estandarizado con redacción prudente:
  > *«Humedad baja — Parcela 01. El suelo registra 25.4% a 30 cm; mínimo configurado: 28.0%. Revisa las condiciones de la parcela antes de decidir si corresponde regar.»*
* Prevención de alertas duplicadas mientras exista una alerta pendiente activa.

### 6. Registro de Decisiones de Riego
* Registro formal de la decisión del agricultor:
  * **Regué:** Se aplicó el turno o ciclo de riego.
  * **No regué:** Decisión deliberada (ej. lluvias previstas, suelo húmedo en profundidad).
  * **Pendiente de revisión:** En espera de inspección visual en campo.
* Cálculo en tiempo real de la **Adherencia a tiempo (< 24 horas)**.
* Historial persistente en base de datos local con fecha, hora, usuario y notas.

### 7. Indicadores y Reportes de Piloto
* **Adherencia < 24 h:** `(Alertas atendidas a tiempo / Total alertas) × 100` (Meta propuesta: ≥ 70%).
* **Disponibilidad de Telemetría:** `(Lecturas recibidas / Lecturas esperadas) × 100` (Meta propuesta: ≥ 95%).
* **Consumo de Agua (m³/ha):** Registro y gráfica de volumen de agua aplicado por hectárea (Meta propuesta: reducción del 15%).
* **Descarte de Fruta Exploratorio:** Seguimiento exploratorio de pérdidas por estrés hídrico o rajado de fruto (Meta propuesta: -10%).
* **Aviso de Línea Base:** Indicación honesta de datos insuficientes para comparación con campañas previas.

### 8. Auditoría y Ajustes
* Bitácora inmutable de modificaciones de umbrales con usuario, fecha, valores anteriores/nuevos y motivo agronómico obligatorio.
* Bandeja de SMS simulada localmente (canal mínimo para zonas rurales sin conectividad de datos).
* Botón de **«Restablecer Datos Demo»** para reiniciar la base de datos a su estado inicial limpio y repetir tomas de grabación sin inconsistencias.

---

## 🛠️ Tecnologías y Arquitectura

La aplicación está construida siguiendo las mejores prácticas de desarrollo Android moderno:

```
app/src/main/java/com/agrosmart/field/
├── data/
│   ├── local/
│   │   ├── dao/             # Room DAOs con consultas reactivas Flow
│   │   ├── entity/          # Entidades SQLite (Plot, Sensor, Reading, Alert, etc.)
│   │   ├── preferences/     # DataStore Preferences para usuario activo y estado simulador
│   │   └── AgroSmartDatabase.kt
│   └── repository/          # Repositorio único como fuente de verdad
├── domain/
│   ├── model/               # Modelos de dominio puros y enums (ActionType, UserRole)
│   └── rules/               # Motor de alertas puro (IrrigationRulesEngine) con pruebas unitarias
├── notification/            # Notificaciones nativas Android (NotificationManager)
├── presentation/
│   ├── navigation/          # Navigation Compose con 4 tabs principales y rutas secundarias
│   ├── screens/             # Composables (Dashboard, Plots, PlotDetail, Alerts, Reports, etc.)
│   └── viewmodel/           # AgroSmartViewModel (StateFlow reactivo con combine)
├── simulation/              # ITelemetrySource y LocalTelemetrySimulator
└── ui/
    ├── components/          # Componentes reutilizables, gauges y gráficos Canvas
    └── theme/               # Color.kt, Type.kt y Theme.kt (Material 3)
```

* **Lenguaje:** Kotlin 2.2.10 (Gradle Kotlin DSL).
* **UI:** Jetpack Compose con Material Design 3.
* **Persistencia:** Room 2.8.5 con KSP (Kotlin Symbol Processing).
* **Concurrencia:** Kotlin Coroutines y StateFlow reactivos.
* **Pruebas:** JUnit 4 con cobertura completa de lógica de negocio y cálculo de métricas en `IrrigationRulesEngineTest`.

---

## 💻 Compilación y Ejecución desde Código

### Requisitos

- JDK 21 para Gradle, según `gradle/gradle-daemon-jvm.properties`.
- Android SDK Platform 35 y Build-Tools 36.0.0. Instálalos desde SDK Manager en Android Studio.
- Emulador o dispositivo con Android 8.0 o superior (API 26+).

### Compilar en Windows

Abre la carpeta del repositorio en Android Studio y sincroniza Gradle. Desde PowerShell, en la raíz:

```powershell
git clone https://github.com/angelgarcia06-maker/AgroSmart-Integrado.git
Set-Location AgroSmart-Integrado
.\gradlew.bat testDebugUnitTest assembleDebug
```

En Linux o macOS, usa `./gradlew testDebugUnitTest assembleDebug`. Para instalar la compilación generada en el emulador, arrastra el APK de `app/build/outputs/apk/debug/` a su ventana. Si antes se instaló un APK firmado con otra clave, usa un emulador separado para conservar los datos de esa instalación.

### Probar Wokwi

1. Inicia el [proyecto de simulación](https://wokwi.com/projects/482062333302806529). El firmware que acompaña al código Android está en [prototype/wokwi/sketch.ino](./prototype/wokwi/sketch.ino).
2. En la app, toca el icono del perfil para abrir **Ajustes**. En **Wokwi por MQTT**, elige una **Parcela vinculada** y activa el interruptor.
3. Espera que aparezca **Umbrales sincronizados**. Prueba un escenario con los botones de Wokwi.
4. Cambia de parcela. El LCD debe mostrar el nuevo ID, cargar sus últimas lecturas guardadas y volver a modo manual.
5. Como técnico, edita un umbral en el detalle de la parcela vinculada. Comprueba el nuevo rango en el LCD.

### Hacer cambios

Actualiza `main`, crea una rama para tu corrección, ejecuta las pruebas y abre un pull request hacia `main`.
---

## 📋 Parcelas Piloto de Tambogrande (Datos Demostrativos)

| ID | Nombre de Parcela | Sector | Cultivo | Superficie | Riego | Productor |
|---|---|---|---|---|---|---|
| `P-01` | Parcela 01 - El Algarrobo | Sector Malingas | Mango Kent | 4.5 ha | Goteo | Don Pedro Yovera |
| `P-02` | Parcela 02 - Los Mangos | Sector Cruceta | Mango Kent | 6.0 ha | Gravedad | Don Pedro Yovera |
| `P-03` | Parcela 03 - San Isidro | Sector Pedregal | Mango Edward | 3.2 ha | Goteo | Doña María Villegas |
| `P-04` | Parcela 04 - La Esperanza | Sector Tejedores | Mango Kent | 8.0 ha | Gravedad | Don Juan Sandoval |
| `P-05` | Parcela 05 - Santa Rosa | Sector Curumuy | Mango Edward | 2.5 ha | Goteo | Doña Rosa Carmen |

---

## ⚖️ Descargo Agronómico y Metodológico

> **Aviso Importante:** Los valores de telemetría y umbrales provistos en esta aplicación corresponden a un entorno de **demostración y simulación técnica** para validar la usabilidad y flujo operativo del MVP. No deben utilizarse como recomendaciones agronómicas validadas para la toma de decisiones críticas en campo real sin la supervisión previa de un ingeniero agrónomo especialista en riego.
