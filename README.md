# AgroSmart Field (v1.1.0)

[![Android Version](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-brightgreen.svg)](https://developer.android.com)
[![Target SDK](https://img.shields.io/badge/Target%20SDK-35%20(Android%2015)-blue.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-purple.svg)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-darkgreen.svg)](https://developer.android.com/jetpack/compose)
[![Architecture](https://img.shields.io/badge/Architecture-MVVM%20%2B%20Clean-orange.svg)]()

> Aplicación móvil nativa en Android para la optimización y toma de decisiones de riego en parcelas piloto de cultivo de mango (variedades Kent y Edward) en Tambogrande, Valle San Lorenzo, Piura.

---

## APK de prueba

Descarga [AgroSmart Field 1.1.0 para Android](./AgroSmart-Field-debug.apk). Es el APK de depuración (`versionCode 8`) con la interfaz responsiva, el centro de reportes PDF/XLSX/CSV, el ciclo de vida de alertas, el centro de dispositivos MQTT/Wokwi y las herramientas de campo.

Si compilas el código en Android Studio, el APK se genera en `app/build/outputs/apk/debug/app-debug.apk`.

---

## Visión general

**AgroSmart Field** transforma las lecturas de humedad del suelo en dos estratos críticos (30 cm y 60 cm) en recomendaciones accionables de riego, reduciendo el desperdicio de agua y previniendo el estrés hídrico o el rajado de fruta. La app diferencia siempre entre **dato ausente** y **valor cero**: si no hay lectura válida, la interfaz lo indica y no inventa porcentajes, coordenadas ni condiciones meteorológicas.

### Perfiles de demostración

* **Productor agrícola (`USR-01`):** parcela 01 y parcela 02, con interfaz simplificada de acción inmediata.
* **Técnico de la asociación (`USR-02`):** las cinco parcelas del piloto, ajuste de umbrales con bitácora de auditoría y monitoreo de telemetría.

Los datos sembrados son demostrativos y se identifican con el origen `DEMO_SEED`.

---

## Funcionalidades principales

### 1. Dashboard operativo

* Saludo personalizado, resumen del estado hídrico y fecha de la última transmisión real.
* Priorización de parcelas y alertas activas por severidad y antigüedad.
* Accesos rápidos responsivos a alertas, historial, herramientas y reportes.
* Mini-gráfica construida con lecturas almacenadas (sin valores decorativos).
* Tarjetas de sensor con el origen real del dato: semilla demo, simulador local o Wokwi.

### 2. Detalle de parcela y monitoreo estratificado

* **Estrato superficial (30 cm):** zona de absorción activa.
* **Estrato profundo (60 cm):** reserva hídrica del perfil de suelo.
* Perfil de suelo interactivo con las dos profundidades y sus umbrales.
* Historial de **24 h, 7 días, 30 días, 90 días y todo**, ordenado por marca de tiempo.
* Valores ambientales opcionales: si no existen, se muestran como no disponibles.
* Registro de ubicación **solo con acción explícita** del usuario (GPS o coordenadas manuales). No se generan coordenadas de ejemplo.
* Enlace a la ubicación guardada mediante una intención de mapa; la app no incluye mosaicos de mapas.

### 3. Motor de reglas y alertas

* Evaluación automática por umbral mínimo, profundidad y parcela.
* Histéresis y persistencia configurables para evitar alertas por ruido.
* Ciclo de vida explícito: `DETECTED` → `PENDING` → `IN_REVIEW` → `ATTENDED` / `RECOVERED` / `CLOSED`.
* Filtros de alertas activas, atendidas, cerradas y todas; línea de tiempo de eventos.
* Registro de decisión (**Regué**, **No regué**, **Pendiente de revisión**) con notas y adherencia a 24 h.
* Recordatorios locales configurables y deduplicación de notificaciones.
* Compatibilidad de lectura con estados heredados `REVIEWED` y `DISMISSED`.

### 4. Centro de reportes

* Rangos: hoy, 7, 30, 90 días y todo el historial.
* Selección de cualquier cantidad de parcelas visibles (sin límite de cuatro).
* Formatos **PDF**, **XLSX** y **CSV** generados en el dispositivo.
* Vista previa resumen antes de exportar.
* Guardado mediante Storage Access Framework o compartición con `FileProvider`.
* Sin línea base arbitraria de 400 m³/ha: solo se muestran metas y datos realmente registrados.
* El reporte incluye lecturas, alertas, decisiones, consumo de agua, descartes, cambios de umbral y fuentes de telemetría.

### 5. Herramientas de campo

* **Calculadora de agua:** caudal, duración, superficie y costo; acepta coma o punto decimal y rechaza valores inválidos.
* **Descarte de fruta:** porcentaje, motivo, kilos opcionales y notas. Los kilos no informados quedan nulos, no en cero.
* **Calendario:** riegos, inspecciones, observaciones y recordatorios por parcela.
* **Observaciones locales:** reglas explicables basadas en los datos almacenados, con evidencia y sin modelos remotos.
* **Parcelas y ubicación:** listado según el perfil activo y registro manual/GPS de coordenadas.

### 6. Centro de dispositivos y Wokwi

* Configuración local del broker MQTT, TLS opcional y credenciales opcionales.
* Activación de Wokwi por parcela y visualización de sesiones de telemetría (válidas, inválidas y descartadas).
* Escenarios **MANUAL**, **NORMAL**, **BAJA** y **CRÍTICA** enviados por MQTT con identificador de comando.
* Estado del comando: `ENVIANDO`, `CONFIRMADO` o `SIN ACK`; la confirmación solo se acepta por telemetría válida con la misma revisión y parcela.
* El firmware de `prototype/wokwi/sketch.ino` incluye el canal de escenarios y responde en la telemetría siguiente.

### 7. Ajustes y datos

* Selector de tema: sistema, claro u oscuro.
* Exportación de respaldo JSON de solo lectura con todas las tablas.
* Purga de lecturas antiguas conservando el historial reciente.
* Restablecimiento de datos demo.
* Versión visible `1.1.0` (build 8).

### 8. Interfaz responsiva y accesible

* Diseño probado en anchos de 320, 360, 393, 412 y 600+ dp.
* Soporte de escala de fuente hasta 200 %, orientación horizontal y modo oscuro.
* Objetivos táctiles de al menos 48 dp y formularios desplazables con ajuste de teclado.
* Uso de colores de `MaterialTheme` y respeto de insets del sistema.

---

## Tecnologías y arquitectura

```text
app/src/main/java/com/agrosmart/field/
├── data/
│   ├── local/
│   │   ├── dao/             # DAOs Room con consultas reactivas Flow
│   │   ├── entity/          # Entidades SQLite y constantes de estado
│   │   ├── preferences/     # DataStore: usuario, tema, MQTT, Wokwi y simulador
│   │   └── AgroSmartDatabase.kt
│   └── repository/          # Fuente única de verdad y procesamiento de telemetría
├── domain/
│   ├── model/               # Modelos de dominio puros
│   ├── reports/             # Datos, CSV, XLSX y PDF sin dependencias externas
│   ├── rules/               # Motor de alertas puro y testeable
│   └── tools/               # Calculadora de agua y motor de observaciones
├── notification/            # Notificaciones y recordatorios nativos
├── presentation/
│   ├── navigation/          # Navigation Compose
│   ├── screens/             # Dashboard, parcelas, alertas, reportes, ajustes, etc.
│   └── viewmodel/           # AgroSmartViewModel con StateFlow
├── simulation/              # Simulador local y fuente MQTT/Wokwi
└── ui/
    ├── components/          # Gráficos Canvas, perfil de suelo y componentes comunes
    ├── theme/               # Esquemas claro/oscuro Material 3
    └── Responsive.kt        # Breakpoints y tamaños adaptativos
```

* **Lenguaje:** Kotlin 2.2.10 con Gradle Kotlin DSL.
* **UI:** Jetpack Compose + Material 3.
* **Persistencia:** Room 2.8.5 con KSP, esquema exportado en `app/schemas/` y migración explícita 1 → 2.
* **Concurrencia:** corrutinas y `StateFlow`.
* **Red:** Eclipse Paho MQTT 1.2.5 sobre TCP o TLS.
* **Pruebas:** JUnit 4 (16 pruebas unitarias).

---

## Compilación y ejecución

### Requisitos

* JDK 21 para Gradle, según `gradle/gradle-daemon-jvm.properties`.
* Android SDK Platform 35 y Build-Tools 36.0.0.
* Emulador o dispositivo con Android 8.0 o superior (API 26+).

### Compilar en Windows

```powershell
git clone https://github.com/angelgarcia06-maker/AgroSmart-Integrado.git
Set-Location AgroSmart-Integrado
.\gradlew.bat testDebugUnitTest assembleDebug
```

En Linux o macOS usa `./gradlew testDebugUnitTest assembleDebug`. El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

### Ejecutar pruebas

```powershell
.\gradlew.bat testDebugUnitTest --console=plain
```

Las pruebas cubren el motor de reglas, la calculadora de agua y el motor de observaciones. No hay pruebas instrumentadas en este repositorio.

### Probar Wokwi

1. Inicia el [proyecto de simulación](https://wokwi.com/projects/482062333302806529). El firmware de referencia está en [prototype/wokwi/sketch.ino](./prototype/wokwi/sketch.ino).
2. Abre **Ajustes → Centro de dispositivos**, elige la parcela vinculada y activa Wokwi.
3. Espera la sincronización de umbrales y prueba un escenario. La app solo mostrará **CONFIRMADO** cuando reciba telemetría válida con el identificador del comando.
4. Si actualizas el firmware en el proyecto remoto de Wokwi, el canal de escenarios funcionará de extremo a extremo. El repositorio incluye el sketch, pero **no puede modificar el proyecto remoto**.

### Hacer cambios

Actualiza `main`, crea una rama para tu corrección, ejecuta las pruebas y abre un pull request hacia `main`.

---

## Parcelas piloto de Tambogrande (datos demostrativos)

| ID | Nombre | Sector | Cultivo | Superficie | Riego |
|---|---|---|---|---|---|
| `P-01` | Parcela 01 - El Algarrobo | Tambogrande, Valle San Lorenzo | Mango Kent | 4.5 ha | Goteo |
| `P-02` | Parcela 02 - San Isidro | Tambogrande, Malingas | Mango Kent | 6.0 ha | Gravedad |
| `P-03` | Parcela 03 - La Esperanza | Tambogrande, CP3 | Mango Edward | 3.2 ha | Goteo |
| `P-04` | Parcela 04 - Santa Margarita | Tambogrande, Tejedores | Mango Kent | 7.8 ha | Gravedad |
| `P-05` | Parcela 05 - Valle Hermoso | Tambogrande, Hualtaco | Mango Edward | 2.4 ha | Goteo |

Las coordenadas no vienen sembradas. Se registran desde la app cuando el usuario lo decide.

---

## Documentación adicional

* [CHANGELOG.md](./CHANGELOG.md): cambios de la versión 1.1.0 frente a 1.0.6.
* [docs/DOCUMENTACION_TECNICA.md](./docs/DOCUMENTACION_TECNICA.md): arquitectura, base de datos, protocolo MQTT, reportes, pruebas y limitaciones.

---

## Descargo agronómico y metodológico

> **Aviso importante:** Los valores de telemetría, umbrales y registros incluidos corresponden a un entorno de **demostración y simulación técnica** para validar la usabilidad y el flujo operativo del MVP. No deben utilizarse como recomendaciones agronómicas validadas para decisiones críticas en campo real sin la supervisión previa de un ingeniero agrónomo especialista en riego.
