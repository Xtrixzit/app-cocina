# Recetario — Gestión de Cocina, Despensa, Costos de Producción y Asistente Culinario con IA

Aplicación nativa Android construida con **Kotlin**, **Jetpack Compose** y **Material 3** para administrar recetas, inventario de despensa, listas de compras, escalado de producción con cálculo de costos y precios de venta, temporizadores, comandos de voz, exportación para IA en Google Drive y asistencia culinaria multimodal impulsada por **Firebase AI Logic (Gemini)**.

> **Identificador de paquete (`applicationId`):** `com.aistudio.recetario.kpvxfz` · **Versión actual:** `1.1` (`versionCode = 14`) · **SDK:** `minSdk 24` / `targetSdk 35` / `compileSdk 36` · **APK compilado incluido:** `Recetario.apk`

---

## Tabla de contenidos

1. [Visión general y principio de inicio limpio](#1-visión-general-y-principio-de-inicio-limpio)
2. [Funcionalidades principales módulo por módulo](#2-funcionalidades-principales-módulo-por-módulo)
3. [Inteligencia Artificial (Firebase AI Logic + App Check)](#3-inteligencia-artificial-firebase-ai-logic--app-check)
4. [Sistema de 4 temas culinarios y tipografías](#4-sistema-de-4-temas-culinarios-y-tipografías)
5. [Conversión de unidades, costos y seguridad de datos](#5-conversión-de-unidades-costos-y-seguridad-de-datos)
6. [Persistencia dual, autenticación y sincronización con Google Drive](#6-persistencia-dual-autenticación-y-sincronización-con-google-drive)
7. [Idiomas, monedas, distribución, licencias y cumplimiento Google Play](#7-idiomas-monedas-distribución-licencias-y-cumplimiento-google-play)
8. [Arquitectura y estructura completa del proyecto](#8-arquitectura-y-estructura-completa-del-proyecto)
9. [Modelo de datos en Firestore y reglas Zero-Trust](#9-modelo-de-datos-en-firestore-y-reglas-zero-trust)
10. [Stack tecnológico y dependencias](#10-stack-tecnológico-y-dependencias)
11. [Configuración, compilación y pruebas](#11-configuración-compilación-y-pruebas)

---

## 1. Visión general y principio de inicio limpio

**Recetario** está diseñada tanto para cocina doméstica como para emprendimientos gastronómicos y cocinas de producción comercial:

- **Inicio 100% vacío (cero datos semilla):** La aplicación no precarga recetas ni ingredientes ficticios al crear una cuenta o iniciar en modo invitado. Adicionalmente, `CookingRepository` ejecuta una limpieza única por sesión (`hasCleanedLegacyStarters` / `markLegacyStartersCleaned`) para purgar registros de ejemplo sin modificar heredados de versiones antiguas.
- **Doble modo de operación:**
  - **Modo Invitado Local (`local_guest`):** Funciona completamente sin conexión usando SQLite a través de **Room v6**.
  - **Modo Nube con Google:** Autenticación real con **Google Sign-In (Jetpack Credential Manager)** + **Firebase Auth** + **Cloud Firestore** con caché persistente offline y sincronización en tiempo real entre dispositivos.
  - **Migración en un toque:** Los datos creados en Modo Invitado pueden migrarse directamente a la cuenta de Google desde Ajustes.

---

## 2. Funcionalidades principales módulo por módulo

La navegación principal se articula en **5 pestañas inferiores** (`NotebookBottomBar`) con animaciones tipo sello y badge dinámico de pendientes en compras:

### A. Recetario (`RecipesScreen`, `RecipeFormDialog`, `RecipeDetailScreen`)
- **Estado vacío guiado (`DashboardEmptyState`):** Cuando no hay recetas registradas, presenta accesos directos para crear la primera receta, cargar despensa o explorar la guía.
- **Búsqueda y filtrado avanzado:** Búsqueda en tiempo real por título o nombre de ingrediente y filtro por categoría.
- **Categorías integradas + personalizadas persistentes (`RecipeCategories` + `ManageRecipeCategoriesDialog`):**
  - 9 categorías base normalizadas y traducidas automáticamente: `Desayunos`, `Almuerzos`, `Comidas`, `Cenas`, `Pan`, `Postres`, `Snacks`, `Bebidas`, `Sopas` (más filtro `Todas`).
  - Creación, renombrado y eliminación de categorías personalizadas persistidas en preferencias y fusionadas sin duplicados diacríticos.
- **Ficha completa de receta:** Porciones base, tiempo de preparación, tiempo de cocción, dificultad, lista estructurada de ingredientes (cantidad, unidad, categoría, costo manual opcional si no existe en despensa), instrucciones paso a paso y notas.
- **Cruce automático con Despensa:**
  - Porcentaje de compatibilidad de ingredientes disponibles en cada tarjeta (`RecipeCard`).
  - Costo estimado total de la receta y costo por porción calculado con base en los precios reales de la despensa o costos manuales de respaldo.
  - Botón para enviar ingredientes faltantes directamente a la Lista de Compras.
- **Fotografías culinarias:** Selección sin permisos amplios mediante Android Photo Picker (`PickVisualMedia`), captura o generación/mejora con IA.

### B. Despensa e Inventario (`PantryScreen`, `PantryFormDialog`, `PantryItemCard`)
- **Control de stock:** Cantidad actual, stock mínimo de alerta, categoría de despensa, unidad de medida y fecha de caducidad opcional.
- **Indicadores visuales de estado:** Verde (suficiente), amarillo (stock bajo: `quantity <= minQuantity`), rojo (agotado: `quantity <= 0`), más chips de filtro rápido (todos, stock bajo/agotado, categorías).
- **Costeo inteligente por compra o por unidad:**
  - Permite registrar el precio total pagado por un paquete o lote en cualquier unidad compatible (por ejemplo, `$4.50` por `1 kg` mientras el inventario se lleva en `g`), calculando automáticamente el costo unitario y mostrando la referencia macro (costo por `kg`, `L` o `docena`).
- **Ajustes rápidos inteligentes:** Botones `-` / `+` con incrementos adaptativos según unidad y magnitud (`UnitConverter.quickAdjustStep`).
- **Reposición directa:** Envío en 1 toque a Lista de Compras cuando un insumo baja del mínimo.
- **Compartir / Transferir inventario (`ShareInventoryDialog` + `InventorySyncManager`):** Exportación e importación de inventario por token JSON para compartir entre dispositivos o equipos.

### C. Lista de Compras (`ShoppingListScreen`, `ShoppingItemCard`, `ShoppingItemEditDialog`)
- **Gestión por estado:** Pestañas separadas para artículos **Pendientes** y **Comprados**, con barra de adición rápida (nombre, cantidad y unidad).
- **Estimado de presupuesto:** Calcula el costo estimado total y el costo pendiente cruzando automáticamente cada artículo con los precios unitarios registrados en la despensa.
- **Integración con Despensa:** Al marcar artículos como comprados, permite transferirlos a la despensa sumando cantidades automáticamente mediante conversión dimensional de unidades compatible (por ejemplo, comprar `2 kg` y sumarlos a un ítem guardado en `g`).
- **Origen trazable:** Conserva `recipeSource` para saber qué receta generó la necesidad del insumo.

### D. Calculadora de Producción y Costos (`ProductionScreen`)
Diseñada para escalar recetas caseras o lotes comerciales con precisión:
- **3 modos de cálculo:**
  1. **Por porciones objetivo:** Escala automáticamente todos los ingredientes desde las porciones base hacia la meta deseada.
  2. **Por ingrediente clave disponible:** Permite ingresar cuánto hay de un ingrediente limitante (en cualquier unidad compatible) y recalcula toda la receta y el rendimiento proporcional.
  3. **Por multiplicador de lote:** Escala por factor directo (`x0.5`, `x2`, `x5`, etc.).
- **Auditoría de inventario en vivo:** Compara la cantidad requerida de cada ingrediente contra la despensa (convirtiendo unidades automáticamente), marcando faltantes exactos y permitiendo agregarlos a compras.
- **Análisis financiero y rentabilidad:**
  - Costo total del lote y costo por porción.
  - Porcentaje de margen configurable (`0%` a `500%`, persistido en ajustes).
  - Precio de venta sugerido total y por porción, más ganancia bruta estimada.
- **Deducción de inventario e historial inmutable (`ProductionLog`):**
  - Al confirmar producción, descuenta automáticamente las cantidades usadas de la despensa en unidades nativas y registra una bitácora histórica inmutable (`production_logs`) con costo, precio sugerido, moneda y margen.
  - Permite compartir el resumen textual de producción y costos.

### E. Asistente de Cocina, Voz, AppFunctions y Temporizadores (`CookingAssistantScreen`)
- **Diagnóstico de cocina:** Agrupa recetas en *Listas para cocinar (100%)*, *Casi listas (50–99%)* y *Requieren compras (<50%)*, e incluye recomendación rápida ("Sorpréndeme").
- **Comandos por voz y texto (`VoiceCommandRouter` + `VoiceSpeechPlayer`):**
  - Reconocimiento de voz nativo (`RecognizerIntent.ACTION_RECOGNIZE_SPEECH`) y lectura en voz alta mediante `TextToSpeech` en el idioma configurado (`es`, `en`, `pt`, `fr`).
  - Deep links `recetario://voice` y soporte de `ACTION_SEARCH` / `SEARCH_ACTION`.
- **Integración con Android `AppFunctions` (`RecetarioAppFunctions`):** Expone 5 funciones estructuradas para asistentes del sistema y consultas por voz:
  1. `consultarStockDespensa` — Stock y estado de un ingrediente específico.
  2. `listarStockBajoDespensa` — Lista de insumos bajos o agotados.
  3. `verificarProduccionReceta` — Viabilidad y faltantes de una receta para N porciones.
  4. `consultarListaCompras` — Artículos pendientes de compra.
  5. `listarRecetasDisponibles` — Recetas cocinables al 100% con el inventario actual.
- **Temporizador persistente con alarma (`CookingTimerDialog` + `TimerAlertManager` + `TimerAlarmReceiver`):**
  - Sobrevive al cierre o segundo plano mediante marcas de tiempo persistidas, con vibración (`VIBRATE`) y notificación de alerta (`POST_NOTIFICATIONS`) al finalizar la cuenta regresiva.

---

## 3. Inteligencia Artificial (Firebase AI Logic + App Check)

Toda la capa de IA utiliza **Firebase AI Logic (`Firebase.ai`)** sin claves API incrustadas en el código del cliente, protegida por **Firebase App Check (`AppCheckInit`)**:
- **Debug:** `DebugAppCheckProviderFactory` (con soporte opcional para inyectar `FIREBASE_APPCHECK_DEBUG_TOKEN` desde el `Intent` de lanzamiento).
- **Release:** `RecaptchaAppCheckProviderFactory` usando el recurso `recaptcha_site_key`.

### A. Chef IA Conversacional (`ChefChatRepository` + `ChefChatDialog`)
- **Chat multi-turno en tiempo real (streaming):** Respuestas progresivas conectadas al contexto real de despensa y recetas del usuario (sin inventar ingredientes que no posee).
- **Adjuntos multimodales:** Permite enviar fotografías (redimensionadas a máx. `640 px`) junto con la consulta culinaria.
- **3 perfiles / modelos seleccionables (`ChefChatRole`):**
  - **Rápido (`FAST`):** `gemini-3.5-flash-lite` (baja latencia, temperatura `0.35`, máx. `750` tokens).
  - **General (`GENERAL`):** `gemini-3.8-flash` (equilibrado, temperatura `0.55`, máx. `1100` tokens; actúa además como respaldo automático).
  - **Razonamiento (`REASONING`):** `gemini-4-argon` (análisis detallado con fallback automático a `gemini-3.8-flash` si hay fallo de endpoint/cuota).
- **Seguridad contra Prompt Injection:** Delimita datos no confiables en bloques `<kitchen_context>` y `<user_message>` previamente sanitizados con `SecurityUtils.sanitizePromptInput`.

### B. Fotografía Culinaria IA (`RecipePhotoGenerator`)
- **Modelo:** `gemini-nano-banana-2.1` con `ResponseModality.IMAGE` a resolución `SIZE_1K`.
- **Dos flujos:**
  - **Generación desde cero:** Crea fotografía gastronómica estilo DSLR con luz natural y vajilla artesanal a partir del título, categoría e ingredientes principales.
  - **Mejora fotográfica:** Toma una foto real tomada por el usuario y la estiliza editorialmente respetando el plato original.
- **Relaciones de aspecto configurables:** `4:3`, `16:9` y `9:16` (con fallback al modelo base `1:1` si es necesario).
- **Almacenamiento eficiente:** Las imágenes generadas o elegidas se comprimen mediante `ImageUtils` a Data URI JPEG compactos (`<= 80,000` caracteres) compatibles tanto con Room como con los límites de documento de Firestore.

---

## 4. Sistema de 4 temas culinarios y tipografías

Desde **Ajustes**, el usuario puede elegir entre **4 temas culinarios completos** con tarjetas de vista previa interactivas en vivo. Al cambiar de tema, **no solo cambian los colores y tipografías locales (`.ttf` en `res/font`)**, sino también las formas (`Shapes`), bordes personalizados (`KitchenBorderStyle`), texturas de fondo (`KitchenBackgroundPattern`), elevaciones, inclinación lúdica de notas adhesivas, cinta washi y la estética completa de botones, chips, tarjetas, diálogos y barra inferior:

| Tema (`KitchenTheme`) | Estética y fondo | Tipografía Display / Cuerpo | Estilo de bordes y formas | Detalles distintivos |
| :--- | :--- | :--- | :--- | :--- |
| **Cuaderno de la Abuela** (`classic_notebook`) | Papel rayado artesanal con línea de margen roja y perforaciones de libreta | `Caveat` / `Patrick Hand` | `SKETCHED_DOUBLE` (trazo doble a mano alzada), esquinas `10–14 dp` | Notas tipo Post-It con leve rotación (`allowPlayfulTilt`), cinta *washi tape* y sello circular en retroceso |
| **Bistró Gourmet** (`bistro_gourmet`) | Lino champán con doble filete lateral editorial | `Playfair Display` / `Plus Jakarta Sans` | `EDITORIAL_DOUBLE_FRAME` (marco doble fino), esquinas nítidas `2–6 dp` | Aspecto de carta de alta cocina, sin inclinaciones ni cinta adhesiva, escala compacta (`0.84x`) |
| **Obrador Dulce** (`pastry_bakery`) | Pergamino crema con patrón punteado suave | `Fredoka` / `Nunito` | `BAKERY_SOFT_STITCH` (pespunte suave de pastelería), botones cápsula `999.dp` y tarjetas `22–28 dp` | Indicadores circulares en pestañas activas y formas redondeadas de repostería |
| **Pizarra de Chef** (`chef_chalkboard`) | Pizarra mate carbón (**Modo Oscuro**) con trazos sutiles de tiza y acentos cobre | `Bitter` / `Work Sans` | `CHALK_DASHED` (trazo discontinuo tipo tiza), `CutCornerShape` biselada | Contraste oscuro optimizado para cocinas con poca luz, bordes en tiza clara y acentos cobrizos |

> Las **5 pestañas inferiores** (`NotebookBottomBar`) conservan sus 5 paletas pastel diferenciadas por sección y animación de presión física (`rememberStampPressState`) en todos los temas.

---

## 5. Conversión de unidades, costos y seguridad de datos

### Conversión dimensional (`UnitConverter`)
- **Dimensiones soportadas y sus equivalencias:**
  - **Masa (base `g`):** `mg`, `g`, `kg`, `oz` (`28.3495 g`), `lb` (`453.592 g`).
  - **Volumen (base `ml`):** `ml`/`cc`, `cl`, `dl`, `l`, `cdta`/`tsp` (`5 ml`), `cda`/`tbsp` (`15 ml`), `fl oz` (`29.5735 ml`), `taza`/`cup`/`vaso` (`240 ml`), `gal` (`3785.41 ml`).
  - **Conteo (base `1 u`):** `unidades`, `piezas`, `docenas` (`x12`), `dientes`, `latas`, `paquetes` (más alias multilingües en `es`, `en`, `pt`, `fr`).
- **Capacidades clave:**
  - Conversión cruzada entre unidades de despensa y receta para calcular faltantes, deducciones de stock y precios (`convertCostPerUnit`, `computePantryCostBreakdown`).
  - Equivalencias legibles para humanos (`1500 g -> 1.5 kg`, `2 docenas -> 24 unidades`).
  - Parser decimal tolerante a comas y puntos regionales (`parseDecimal`, `parseNonNegativeDecimal`).

### Endurecimiento y validación (`SecurityUtils`)
- Validación estricta de IDs de documento (`^[a-zA-Z0-9_\-]{1,128}$`).
- Acotamiento de cantidades (`MAX_NUMERIC_VALUE = 1_000_000.0`), valores monetarios (`100_000_000.0`) y margen (`0..500%`).
- Lista blanca de URIs de imagen (`res://`, `data:image/...base64,... <= 80 KB`, `content://`, `https://`), bloqueando `http://`, `file://` y `javascript:`.
- Prevención de inyección de fórmulas CSV (`=`, `+`, `-`, `@`, `\t`) conforme a RFC-4180 (`sanitizeCsvCell`).
- Confinamiento estricto de rutas de archivo en caché para exportaciones (`resolveConfinedFile`).
- Sanitización de entradas hacia prompts de IA (`sanitizePromptInput`).

---

## 6. Persistencia dual, autenticación y sincronización con Google Drive

### Base de datos local Room (`CookingDatabase` v6)
- Archivo de base de datos: `cooking_pantry_database`.
- 4 entidades: `RecipeEntity`, `PantryEntity`, `ShoppingEntity`, `ProductionLogEntity`.
- Incluye `MIGRATION_5_6` para actualizaciones sin pérdida de datos locales.

### Autenticación (`AuthManager`, `AuthScreen`, `SessionPreferences`)
- Inicio de sesión real con Google mediante **Jetpack `CredentialManager` (`GetSignInWithGoogleOption`)** vinculado a **Firebase Authentication**.
- Cambio entre cuenta Google y Modo Invitado sin mezclar colecciones, más flujo completo de **eliminación definitiva de cuenta y datos** en Firestore y Firebase Auth (manejando reautenticación reciente cuando se requiere).

### Google Drive y Respaldos Locales (`GoogleDriveSyncRepository`, `FullBackupManager`, `AiReadableExportFormatter`)
- **OAuth de privilegio mínimo (`DriveScopes.DRIVE_FILE`):** Solicita acceso únicamente a los archivos creados por la propia aplicación dentro de la carpeta `"Recetario"` en el Drive del usuario, sin acceder al resto de su unidad.
- **Sincronización automática o manual en 3 formatos limpios para IA** (sin JSON verboso ni imágenes Base64 pesadas):
  1. **Google Doc (HTML estilizado):** Tablas de inventario, lista de compras, recetario completo e historial de producción.
  2. **Google Sheet (CSV con BOM UTF-8):** Compatible con acentos en Excel y Google Sheets.
  3. **Markdown (`.md`):** Documento estructurado ideal para compartir con modelos de lenguaje externos.
- **Respaldo completo JSON (`RECETARIO_BACKUP_V2:`):** Exportación e importación total (recetas con fotos e ingredientes, despensa, compras, bitácora de producción, moneda y margen) con modo combinar o reemplazar.
- **Compartir archivos locales:** Generación segura en caché y compartición mediante `androidx.core.content.FileProvider`.

---

## 7. Idiomas, monedas, distribución, licencias y cumplimiento Google Play

- **4 idiomas completos + idioma del sistema (`LocaleHelper`, `SampleContentLocalizer`, `@xml/locales_config`):**
  - Español (`es`), English (`en`), Português (`pt`), Français (`fr`).
- **9 monedas configurables (`CurrencyOption`):**
  - `USD ($)`, `EUR (€)`, `MXN ($)`, `COP ($)`, `CLP ($)`, `ARS ($)`, `PEN (S/)`, `BRL (R$)`, `GBP (£)`.
- **Tutorial interactivo (`GuidedTutorialOverlay` + `TutorialTargetRegistry`):** Recorrido paso a paso sobre coordenadas reales de los controles clave, repetible desde Ajustes.
- **Actualizaciones y distribución (`GitHubUpdateChecker`, `UpdateNotificationHelper`, `CommercialDialogs`):**
  - Consulta configuración remota en Firestore (`app_config/distribution`) y verifica releases/tags/versión en GitHub (`BuildConfig.GITHUB_UPDATE_REPO = "Xtrixzit/app-cocina"`).
- **Licenciamiento comercial opcional (`/licenses/{licenseCode}`):** Activación de licencia por código vinculada a un único `uid` y correo verificado.
- **Privacidad y políticas:**
  - Diálogo integrado de Política de Privacidad + página estática lista en `public/privacy-policy.html`.
  - **4 permisos mínimos en `AndroidManifest.xml`:** `INTERNET`, `ACCESS_NETWORK_STATE`, `VIBRATE`, `POST_NOTIFICATIONS`.
  - **Cero permisos invasivos de almacenamiento:** No declara `READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES` ni `READ_MEDIA_VIDEO`; utiliza Android Photo Picker.
  - `android:allowBackup="false"`, `enableOnBackInvokedCallback="true"`, `dependenciesInfo.includeInApk = false`.

---

## 8. Arquitectura y estructura completa del proyecto

La aplicación sigue una arquitectura **MVVM limpia y modular** con estado reactivo mediante `StateFlow` y `collectAsStateWithLifecycle`:

```text
.
├── app/
│   ├── build.gradle.kts                  # Configuración Android, KSP, Secrets, signingConfigs, dependencias
│   ├── google-services.json              # Configuración de proyecto Firebase
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml       # Permisos mínimos, MainActivity, deep links, AppFunctions, TimerAlarmReceiver, FileProvider
│       │   ├── java/com/example/
│       │   │   ├── MainActivity.kt       # Punto de entrada, navegación por pestañas, edge-to-edge dinámico, coordinación de diálogos
│       │   │   ├── ai/
│       │   │   │   ├── AppCheckInit.kt           # Inicialización de Firebase App Check (Debug / reCAPTCHA Enterprise)
│       │   │   │   ├── ChefChatRepository.kt     # Chat Gemini multi-turno streaming con 3 roles y anti-prompt-injection
│       │   │   │   ├── RecetarioAppFunctions.kt  # Servicio Android AppFunctions (5 herramientas culinarias)
│       │   │   │   ├── RecipePhotoGenerator.kt   # Generación y mejora de fotos de recetas con gemini-nano-banana-2.1
│       │   │   │   ├── VoiceCommandRouter.kt     # Enrutador determinista multilingüe de consultas de voz/búsqueda
│       │   │   │   └── VoiceSpeechPlayer.kt      # Síntesis de voz (TextToSpeech) con estado reactivo
│       │   │   ├── auth/
│       │   │   │   ├── AuthManager.kt            # Google Sign-In vía Credential Manager + FirebaseAuth
│       │   │   │   └── SessionPreferences.kt     # Estado persistente de sesión / modo invitado
│       │   │   ├── data/
│       │   │   │   ├── local/                    # Room: CookingDatabase v6, DAOs y Entities
│       │   │   │   ├── model/                    # Modelos de dominio (Recipe, PantryItem, ShoppingItem, ProductionLog, DistributionConfig, LicenseRecord)
│       │   │   │   ├── repository/               # CookingRepository (Firestore + Room + limpieza inicial + migración + costos)
│       │   │   │   ├── sync/                     # GoogleDriveSyncRepository, FullBackupManager, AiReadableExportFormatter, GitHubUpdateChecker, InventorySyncManager
│       │   │   │   └── util/                     # Manejo tipado de errores Firestore
│       │   │   ├── settings/
│       │   │   │   └── AppSettingsPreferences.kt # Idioma, moneda, margen, tema culinario, categorías personalizadas, licencia, estado de Drive y timer
│       │   │   ├── ui/
│       │   │   │   ├── MainViewModel.kt          # Estado unificado de la app, flujos, cálculos de viabilidad y acciones de negocio
│       │   │   │   ├── components/               # NotebookBottomBar, NotebookModifiers, RecipeCard, PantryItemCard, ShoppingItemCard, CommercialDialogs, CookingTimerDialog, DashboardEmptyState, GuidedTutorialOverlay, ShareInventoryDialog, TutorialTargetRegistry
│       │   │   │   ├── screens/                  # AuthScreen, RecipesScreen, RecipeDetailScreen, RecipeFormDialog, PantryScreen, PantryFormDialog, ShoppingListScreen, ShoppingItemEditDialog, ProductionScreen, CookingAssistantScreen, ChefChatDialog
│       │   │   │   └── theme/                    # Color.kt (4 KitchenThemeSpecs), Type.kt (8 FontFamilies + scaledDisplaySize), Theme.kt
│       │   │   └── util/
│       │   │       ├── AppShortcutsUpdater.kt    # Atajos dinámicos de launcher
│       │   │       ├── ImageUtils.kt             # Compresión y decodificación segura de imágenes
│       │   │       ├── LocaleHelper.kt           # Gestión de idioma en tiempo de ejecución
│       │   │       ├── RecipeCategories.kt       # Categorías base + personalizadas + normalización diacrítica
│       │   │       ├── SampleContentLocalizer.kt # Índice de despensa y utilidades de localización
│       │   │       ├── SecurityUtils.kt          # Validación, sanitización de URIs/CSV/prompts y confinamiento de archivos
│       │   │       ├── TimerAlertManager.kt      # Alarma persistente, notificación y vibración
│       │   │       ├── UnitConverter.kt          # Conversión dimensional, costos por unidad y pasos de ajuste
│       │   │       └── UpdateNotificationHelper.kt # Notificación de nuevas versiones
│       │   └── res/
│       │       ├── font/                         # 8 tipografías locales (.ttf): caveat, patrick_hand, playfair_display, plus_jakarta_sans, fredoka, nunito, bitter, work_sans
│       │       ├── values/, values-en/, values-fr/, values-pt/  # Strings traducidos en 4 idiomas
│       │       └── xml/                          # app_metadata, file_paths, locales_config, shortcuts
│       └── test/java/com/example/
│           ├── ExampleUnitTest.kt                # Pruebas unitarias de lógica pura y conversiones
│           ├── ExampleRobolectricTest.kt         # Pruebas de integración JVM con Room y UI
│           └── PerformanceAndMultiUserTest.kt    # Pruebas de rendimiento bajo volumen y aislamiento multiusuario
├── firestore.rules                               # Reglas de seguridad Zero-Trust para Cloud Firestore
├── firestore.test.js                             # Suite Node.js contra el emulador de Firestore
├── firebase-blueprint.json                       # Esquema declarativo de entidades y colecciones
├── firebase.json                                 # Configuración de Firestore y puertos del emulador
├── public/privacy-policy.html                    # Política de privacidad pública en HTML
├── store_assets/galaxy_store/                    # Activos y fichas para publicación en tiendas
├── gradle/libs.versions.toml                     # Catálogo centralizado de versiones y librerías
├── .env.example                                  # Plantilla de variables de entorno para firma release
├── metadata.json                                 # Identidad de proyecto AI Studio
└── Recetario.apk                                 # Último APK debug compilado y verificado
```

---

## 9. Modelo de datos en Firestore y reglas Zero-Trust

Definido en `firebase-blueprint.json` y protegido estrictamente en `firestore.rules` (política **default-deny** al final del archivo):

| Ruta en Firestore | Propósito | Reglas de acceso y validación |
| :--- | :--- | :--- |
| `/users/{userId}` | Perfil del usuario (`userId`, `email`, `displayName`, `photoUrl`, `createdAt`, `updatedAt`) | Solo lectura/escritura del propietario (`request.auth.uid == userId`). Impide alterar `createdAt` o suplantar `userId`. |
| `/users/{userId}/recipes/{recipeId}` | Recetas (`title`, `category`, `servings`, tiempos, `ingredients`, `instructions`, `imageUrl`, etc.) | Propietario exclusivo. Exige lista de ingredientes e instrucciones válidas, sin campo fantasma `id`, y valida rangos numéricos y `imageUrl`. |
| `/users/{userId}/pantry/{itemId}` | Insumos de despensa (`name`, `category`, `quantity`, `unit`, `minQuantity`, `cost`, `costBaseQuantity`, `expirationDate`) | Propietario exclusivo. Valida cantidades y costos no negativos (`>= 0`). |
| `/users/{userId}/shopping_items/{itemId}` | Lista de compras (`name`, `category`, `quantity`, `unit`, `isPurchased`, `recipeSource`) | Propietario exclusivo. Valida tipos, longitudes y `createdAt` inmutable. |
| `/users/{userId}/production_logs/{logId}` | Historial de producción (`recipeId`, `recipeTitle`, `servingsProduced`, `scaleFactor`, `totalCost`, `suggestedSellingPrice`, `currencyCode`, `deductedIngredientsCount`) | **Solo creación, lectura y borrado del propietario; actualización (`update`) bloqueada (registros inmutables).** |
| `/app_config/{configId}` | Configuración de distribución (`latestVersionCode`, `downloadUrl`, `releaseNotes`, `requireLicense`) | `get` solo para usuarios autenticados; prohibido `list` y cualquier escritura desde cliente. |
| `/licenses/{licenseCode}` | Licencias comerciales (`active`, `assignedUid`, `assignedEmail`, `activatedAt`, `expiresAt`) | Solo `get` autenticado y un único `update` para reclamar una licencia activa, vigente y sin asignar, fijando `assignedUid == request.auth.uid`. Prohibido `list`, `create`, `delete` o reasignación. |

---

## 10. Stack tecnológico y dependencias

Versiones gestionadas desde `gradle/libs.versions.toml`:

- **Lenguaje y Build:** Kotlin `2.2.10`, Android Gradle Plugin `9.1.1`, KSP `2.3.5`, Secrets Gradle Plugin `2.0.1`, Google Services `4.5.0`.
- **UI y Estado:** Jetpack Compose BOM `2024.09.00`, Material 3, Material Icons Extended, Activity Compose `1.10.1`, Lifecycle Runtime/ViewModel Compose `2.8.7`, Coil Compose `2.7.0`.
- **Persistencia Local:** Room (`room-runtime`, `room-ktx`, `room-compiler`) `2.7.0`.
- **Firebase (BOM `34.17.0`):**
  - `firebase-ai` (Firebase AI Logic — Gemini 3.5/3.8/4 y Nano Banana 2.1)
  - `firebase-firestore`
  - `firebase-auth`
  - `firebase-appcheck-debug` & `firebase-appcheck-recaptcha`
- **Identidad y Drive:** Jetpack `androidx.credentials` `1.5.0`, `googleid` `1.1.1`, `play-services-auth` `21.3.0`.
- **Sistema e Integración:** `androidx.appfunctions` / `appfunctions-service` / `appfunctions-compiler` `1.0.0-alpha08`, `okhttp` `4.10.0`, `kotlinx-coroutines` `1.10.2`.
- **Pruebas:** JUnit `4.13.2`, Robolectric `4.16.1`, Compose UI Test JUnit4, `kotlinx-coroutines-test`, `@firebase/rules-unit-testing` (`node:test`).

---

## 11. Configuración, compilación y pruebas

### Variables de entorno (`.env`)
Nunca se almacenan claves o contraseñas en el código fuente. Para compilación **Release** firmada, configurar mediante variables de entorno o archivo `.env` local (tomando `.env.example` como base):

```env
KEYSTORE_PATH=/ruta/a/my-upload-key.jks
STORE_PASSWORD=...
KEY_PASSWORD=...
```

Además, en compilaciones Release de App Check debe proveerse el recurso de cadena `recaptcha_site_key` si se utiliza reCAPTCHA Enterprise, y mantener un `app/google-services.json` válido conectado al proyecto Firebase con Authentication, Firestore, App Check y Firebase AI Logic habilitados.

### Comandos de compilación
```bash
# Compilar APK Debug
./gradlew :app:assembleDebug

# Compilar APK Release (con R8 / shrinkResources)
./gradlew :app:assembleRelease
```

### Pruebas automatizadas
1. **Pruebas unitarias, Robolectric, rendimiento y multiusuario (68 pruebas):**
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
   Cubre conversiones de unidades, sanitización de seguridad, flujos de repositorio/Room en Robolectric, pruebas de estrés con catálogos grandes y aislamiento entre múltiples cuentas.

2. **Pruebas de reglas de seguridad de Firestore (requiere Firebase Emulators en `127.0.0.1:8085`):**
   ```bash
   firebase emulators:exec --only firestore "node --test firestore.test.js"
   ```
   Verifica denegación sin autenticación, aislamiento entre usuarios (`alice`, `bob`, `charlie`), validación de `imageUrl` en Data URI, inmutabilidad de `production_logs`, borrado de cuenta y reclamo único de licencias.
