# Documento de técnicas — Evaluación Final Transversal (EFT)

**Autor:** Nicolás Ariel

> Intake de las guías de aprendizaje, instrucciones y pauta de la **Evaluación Final Transversal** de "Desarrollo de Aplicaciones Móviles I (PMY2201)" (Semana 9).
> Elaborado según el flujo SDD (3.1 y 3.3). Como la EFT es transversal, la Sección 1 consolida **todas** las guías del curso (S1 → S3).
>
> **Fuentes:**
> - `S1/` — guías de Kotlin (Semanas 1–3) y su actividad.
> - `S2/` — `Guia_aprendizaje_Conociendo_android_studio.html`, `Guia_aprendizaje_Desarrollando_con_Android.html`, `Guia_aprendizaje_Mi_primer_aplicativo_AndroidStudio_y_Kotlin.html` (Semanas 4–6).
> - `S3/` — guías de patrones arquitectónicos y Android UI (Semanas 7–8).
> - `EFT/PMY2201_EFT_S9_Instrucciones_específicas (forma B).html` y `EFT/PMY2201_EFT_S9_Pauta_de_evaluación_EFT.html`.
>
> Nota: el código de ejemplo de las guías está embebido como imágenes; se extrajo lo que consta en el texto.

---

## Sección 1 — Contenido de las guías de aprendizaje

### Semana 1 — Kotlin como lenguaje de programación

| Campo | Contenido |
|---|---|
| **Propósito** | Introducir las bases del lenguaje Kotlin y configurar el entorno de desarrollo. |
| **Temas** | Variables (`var`/`val`), tipos de datos, operadores, entrada/salida (`readLine`/`println`), conversiones de tipo, expresiones y bloques. |
| **Ideas clave** | Kotlin es el lenguaje oficial de Android; interoperabilidad con Java; inferencia de tipos; `if` y `when` como expresiones. |
| **Tecnologías** | Kotlin, IntelliJ IDEA, JDK, JVM. |
| **Resultado de aprendizaje** | RA1 — Desarrolla aplicaciones básicas en Kotlin para responder a requerimientos específicos, en contexto de aplicaciones móviles. |
| **Indicador de logro** | IL1 — Identifica las bases del lenguaje Kotlin (tipos de variables, operadores, utilidades, conversiones, funciones y notaciones). |

### Semana 2 — Utilidades de Kotlin

| Campo | Contenido |
|---|---|
| **Propósito** | Profundizar en utilidades del lenguaje para estructurar lógica y datos. |
| **Temas** | Flujos de control (`if`/`when`/`for`/`while`), arreglos, strings, funciones, colecciones (`List`/`Set`/`Map`), POO, herencia (`open`/`override`), modificadores de acceso, manejo de errores (`try`/`catch`/`finally`) y null safety (`?.`, `?:`). |
| **Ideas clave** | `if`/`when`/`try` como expresiones; colecciones inmutables/mutables; encapsulación; seguridad ante nulos. |
| **Tecnologías** | Kotlin, IntelliJ IDEA. |
| **Resultado de aprendizaje** | RA1 — Desarrolla aplicaciones básicas en Kotlin para responder a requerimientos específicos. |
| **Indicador de logro** | IL2 — Implementa flujos de control, arreglos, colecciones y manejo de errores, asegurando lógica sólida y eficiente. |

### Semana 3 — Creando soluciones con Kotlin (guía de la actividad)

| Campo | Contenido |
|

---

### Semana 4 — Conociendo Android Studio

| Campo | Contenido |
|---|---|
| **Propósito** | Configurar el entorno de desarrollo para generar aplicaciones móviles y probarlas en local o de forma remota. |
| **Temas** | Android Studio como IDE; SDK; creación del primer proyecto; estructura del proyecto; Android Virtual Device (AVD); ejecución en distintos entornos; Layout y Jetpack Compose; prueba local. |
| **Ideas clave** | Los recursos (imágenes, textos, colores) se separan en carpetas propias; el AVD permite probar sin dispositivo físico. |
| **Tecnologías** | Android Studio, Android SDK, AVD, Kotlin, Jetpack Compose. |
| **Resultado de aprendizaje** | RA2 — Crea aplicaciones móviles básicas utilizando herramientas como Android Studio para responder a requerimientos predefinidos, de acuerdo a estándares de calidad de la industria. |
| **Indicador de logro** | IL4 — Configura el entorno de desarrollo Android Studio para generar aplicaciones móviles y realizar pruebas de forma local o remota. |

### Semana 5 — Desarrollando con Android Studio

| Campo | Contenido |
|---|---|
| **Propósito** | Entender la estructura de un proyecto Android/Kotlin y usar Gradle para construirlo, organizarlo y modularizarlo. |
| **Temas** | Módulo `app`; `AndroidManifest.xml`; recursos; Gradle (compilación, dependencias, empaquetado, automatización); modularización e integración entre módulos; APK y AAB. |
| **Ideas clave** | Una estructura clara y la modularización permiten escalar sin "caos de dependencias"; Gradle automatiza compilación, pruebas y empaquetado. |
| **Tecnologías** | Gradle (Kotlin DSL), módulos Android y JVM, `libs.versions.toml`, APK/AAB. |
| **Resultado de aprendizaje** | RA2 (ver Semana 4). |
| **Indicador de logro** | IL5 — Elabora proyectos en Android y Kotlin utilizando Gradle, asegurando la correcta organización del código y la modularización de componentes. |

### Semana 6 — Mi primer aplicativo con Android Studio y Kotlin

| Campo | Contenido |
|---|---|
| **Propósito** | Añadir dinamismo e interacción a la app: animaciones, menús y notificaciones de progreso. |
| **Temas** | Android animations (Fade In / Fade Out); menús (incluido menú lateral con animación); notificaciones de progreso para mostrar la actividad de la app. |
| **Ideas clave** | Las animaciones guían la atención y suavizan los cambios; un menú accesible ordena la navegación; una notificación/indicador de progreso evita la sensación de que la app se congeló. |
| **Tecnologías** | Kotlin, Jetpack Compose (`AnimatedVisibility`, `fadeIn`/`fadeOut`), animaciones XML (`alpha`), menús, indicadores de progreso. |
| **Resultado de aprendizaje** | RA2 (ver Semana 4). |
| **Indicador de logro** | IL6 — Implementa animaciones en Android (Fade In/Out), menús y notificaciones de progreso utilizando Kotlin, añadiendo dinamismo y mejorando la experiencia de usuario en la aplicación. |

---

### Semana 7 — Utilizando patrones arquitectónicos y principios de diseño

| Campo | Contenido |
|---|---|
| **Propósito** | Adoptar patrones arquitectónicos y de diseño para que la app sea escalable, mantenible y probable, más allá de "que funcione y se vea bien". |
| **Temas** | Patrones MVC, MVP y MVVM aplicados a un caso de login; separación de responsabilidades; principios SOLID (SRP como ejemplo central), KISS y DRY; repositorios, estados sellados (`sealed class`) y corrutinas; ejercicio guiado de inventario con alerta de stock bajo. |
| **Ideas clave** | La vista no contiene lógica de negocio. MVVM se integra de forma natural con el estado reactivo de Compose (ViewModel expone estado; la vista lo observa). El repositorio abstrae la fuente de datos (API, base de datos). Las capas permiten cambiar componentes sin afectar el resto. |
| **Tecnologías** | Kotlin, Android Studio, Jetpack Compose, `lifecycle-viewmodel-compose`, `kotlinx-coroutines-android`, `material3`, `viewModelScope`, `mutableStateOf` / `StateFlow`. |
| **Resultado de aprendizaje** | RA3 — Diseña y desarrolla aplicaciones móviles utilizando conceptos fundamentales de la tecnología Android para entregar componentes de acuerdo a los niveles y estándares esperados en la industria. |
| **Indicador de logro** | IL7 — Utiliza diversos patrones arquitectónicos y de diseño en el desarrollo de aplicaciones móviles con Kotlin y Android Studio, optimizando la estructura del proyecto y su programación. |

**Patrones y piezas del ejemplo de login (caso de estudio)**

| Patrón | Componentes | Rol de cada uno |
|---|---|---|
| **MVC** | `User` · `LoginActivity`/`LoginScreen` · `UserController` | Modelo = datos; Vista = UI; Controlador = intermediario que maneja la interacción. |
| **MVP** | `User` · `LoginView` (interfaz) + Activity · `LoginPresenter` · `UserRepository` | El Presentador maneja la lógica de la UI y actualiza la Vista a través de una interfaz. |
| **MVVM** | `User` · `UserRepository` · `LoginViewModel` (+ `LoginState`) · `LoginScreen` | El ViewModel expone estado reactivo; la Vista lo observa; `viewModel()` obtiene la instancia en Compose. |

**Ejercicio guiado (inventario minorista):** `Product` (id, name, quantity, minStockLevel, lastUpdated) · `InventoryState` (`Loading` / `Success` / `Error`) · `InventoryRepository` (`suspend` con `delay` para simular red) · `InventoryViewModel` (`viewModelScope.launch`, `try/catch` → `Error`) · `InventoryScreen` (`LazyColumn`, `OutlinedTextField`, `CircularProgressIndicator`).

---

### Semana 8 — Aplicando Android UI y conceptos adicionales

| Campo | Contenido |
|---|---|
| **Propósito** | Comprender los componentes esenciales de Android (Activity, Service, Content Provider, Broadcast Receiver) y diseñar UI moderna con Jetpack Compose e Intents. |
| **Temas** | Estructura básica de UI con Compose (`@Composable`); layouts (`Box`, `Row`, `Column`, `ConstraintLayout`); elementos básicos (`Text`, `TextField`/`OutlinedTextField`, `Button`, `Image`); Intents explícitos, implícitos e Intent Filters; Activity; Services; Content Providers; Broadcast Receivers; `Modifier`. |
| **Ideas clave** | Compose es declarativo: la UI es función del estado. Equivalencias: FrameLayout → `Box`; LinearLayout → `Row`/`Column`; RelativeLayout → combinación de `Box`/`Row`/`Column` + modificadores; ConstraintLayout → `constraintlayout-compose`. TextView → `Text`; EditText → `TextField`; ImageView → `Image`. Evitar anidar layouts en exceso. |
| **Tecnologías** | Kotlin, Jetpack Compose, Material Theme 3 (`Scaffold`, `TopAppBar`, `Card`), `constraintlayout-compose`, SQLite (`SQLiteOpenHelper`), `UriMatcher`, Custom Tabs, corrutinas. |
| **Resultado de aprendizaje** | RA3 (ver S7). |
| **Indicadores de logro** | IL8 — Implementa conceptos clave de Android para optimizar las utilidades de la aplicación móvil. · IL9 — Diseña diversos elementos de UI simple y elementos de interfaz frontend funcionales, integrando interacciones al aplicativo móvil acorde a los estándares de la industria. |

**Componentes avanzados (resumen de la guía)**

| Componente | Descripción | Pasos clave de la guía | Ejemplo de la guía |
|---|---|---|---|
| **Activity** | Una pantalla con UI; maneja navegación y ciclo de vida. Extiende `ComponentActivity`. | Declarar en el manifest · `setContent {}` · navegar con Intent. | `FeedActivity` / `ProfileActivity` (red social). |
| **Service** | Operaciones en segundo plano sin UI. *Started* (`startService()`) vs *Bound*. La guía usa *Started*. | Clase que extiende `Service` (`onStartCommand`, `onDestroy`, `onBind` → `null`) · corrutinas con `serviceScope` · `stopSelf()` · declarar `<service>` en el manifest · iniciar desde una Activity. | `SyncService` (sincronización simulada con `delay`). |
| **Content Provider** | Acceso estandarizado y seguro a datos estructurados, compartibles entre apps. | Clase que extiende `ContentProvider` (`query`, `insert`, `update`, `delete`, `getType`) · `AUTHORITY`, `CONTENT_URI`, `UriMatcher` · `notifyChange` · declarar `<provider>` con `authorities` y `exported`. | `SocialProvider` sobre SQLite (`PostContract`, `PostDataBaseHelper`). |
| **Broadcast Receiver** | Recibe Intents del sistema o de otras apps (conectividad, batería, SMS…). *Estático* (manifest) o *dinámico* (`registerReceiver`). | Declarar `<receiver>` + permiso `ACCESS_NETWORK_STATE` (estático) · o registrar/desregistrar en el ciclo de vida de la Activity (dinámico). | Aviso en pantalla del estado de conexión. |

**Intents**

| Tipo | Uso | Detalle de la guía |
|---|---|---|
| **Explícito** | Iniciar un componente concreto dentro de la app. | `SecondActivity` declarada en el manifest; navegación desde `MainActivity` con una función dedicada. |
| **Implícito** | Pedir al sistema una acción general (abrir web, compartir texto). | Custom Tabs (`CustomTabsIntent.Builder`) con `LocalContext.current`; compartir con `Intent.createChooser`, verificando que exista una app que lo maneje. |
| **Intent Filter** | Declarar en el manifest qué Intents maneja un componente. | `<action>`, `<category>`, `<data>`; ejemplo `ShareActivity` con `ACTION_SEND` + `text/plain` + `CATEGORY_DEFAULT`. |

**Actividad de cierre de la guía (QuickNote):** ejercicio guiado de notas con MVVM + SOLID — `Note` → `NoteRepository` (`suspend` + `delay`) → `NoteViewModel` (`MutableStateFlow`, `viewModelScope`, `UUID`) → `NoteScreen` (Compose, validación de campos vacíos con `Toast`) → `MainActivity`.

---

## Sección 2 — Complemento con conocimientos de Internet

Fuentes oficiales: documentación de Android Developers (`developer.android.com`), OWASP (ASVS, Password Storage Cheat Sheet, Authentication Cheat Sheet) y documentación de Kotlin. Verificar versiones al implementar.

| Tema | Detalle técnico aplicado en la solución |
|---|---|
| **Arquitectura recomendada (MVVM + capas)** | UI → ViewModel → Repositorio → fuente de datos. Estado inmutable expuesto como `StateFlow`/`State`; eventos hacia el ViewModel. Es la guía oficial de arquitectura de Android y encaja con el módulo `:ui` / `:datos` ya construido en S2. |
| **Instancia única de datos entre componentes** | Activity, Service, Content Provider y Receiver corren en el mismo proceso pero son instanciados por el sistema. Para que compartan el mismo estado hay que exponer el repositorio desde un punto único (p. ej. `Application` o un objeto singleton), no crearlo en cada componente. |
| **Service y límites en segundo plano (API 26+)** | Desde Android 8.0 una app en segundo plano no puede iniciar un `Service` simple con `startService()`; para trabajo visible al usuario se usa un **foreground service** (`startForegroundService()` + `startForeground()` con notificación) o `WorkManager` para trabajo diferible. |
| **Foreground service en API 34+** | Se debe declarar `android:foregroundServiceType` en el `<service>` y el permiso `FOREGROUND_SERVICE` más el específico del tipo (p. ej. `FOREGROUND_SERVICE_DATA_SYNC`). |
| **Notificaciones (API 33+)** | Requiere el permiso en tiempo de ejecución `POST_NOTIFICATIONS`, además de crear un `NotificationChannel` (API 26+). |
| **Content Provider seguro** | `android:exported="true"` solo si se comparte con otras apps; proteger con `android:readPermission` / `android:writePermission` apuntando a un `<permission>` propio (p. ej. `protectionLevel="signature"` o `dangerous`). Usar `UriMatcher`, `MatrixCursor`/`Cursor` y `ContentResolver` desde el cliente. Evitar SQL injection con argumentos de selección parametrizados. |
| **Broadcast Receiver y conectividad** | Los receptores declarados en el manifest ya no reciben `CONNECTIVITY_ACTION` (restricción desde Android 7/8). Opciones válidas: registrar el receiver **dinámicamente** (`registerReceiver` / `unregisterReceiver` en `onStart`/`onStop`) o usar `ConnectivityManager.registerNetworkCallback` con `NetworkCapabilities.TRANSPORT_WIFI`. Requiere `ACCESS_NETWORK_STATE`. |
| **Intents implícitos y visibilidad de paquetes (API 30+)** | Para consultar qué apps pueden resolver un Intent hay que declarar `<queries>` en el manifest; lanzar `ACTION_SEND` con `Intent.createChooser` no lo requiere. `ACTION_SEND` + `EXTRA_TEXT`/`EXTRA_SUBJECT` para compartir un pedido. |
| **Intent Filter para enlaces externos** | Actividad con `ACTION_VIEW` + `CATEGORY_DEFAULT` + `CATEGORY_BROWSABLE` + `<data android:scheme=… android:host=…>` (esquema propio o App Links). Desde Android 12 toda actividad con intent filter debe declarar `android:exported` explícitamente. |
| **Compose adaptable (responsividad)** | `Modifier.fillMaxWidth()`/pesos, `WindowSizeClass` (`material3-window-size-class`), `LazyColumn`/`LazyVerticalGrid`, `@Preview(device = …)` para probar distintos tamaños. Material 3: `MaterialTheme.colorScheme`, `typography`, `shapes`. |
| **Imagen en Compose** | `Image(painterResource(R.drawable.logo), contentDescription = …)`; `contentDescription` es requisito de accesibilidad. |
| **Pruebas** | Unitarias con JUnit (+ `kotlinx-coroutines-test` para `suspend`); de integración/instrumentadas con `androidx.test` (`ActivityScenario`, `ProviderTestCase2`/`ContentResolver`, `createComposeRule`). |
| **Despliegue/entrega** | Proyecto Gradle multimódulo reproducible con `./gradlew assembleDebug`; empaquetado en ZIP/RAR; repositorio Git. |
| **Autenticación segura (EFT)** | Nunca se guarda la contraseña: se guarda un *hash* con **sal** única por usuario y un algoritmo **lento** (PBKDF2-HMAC-SHA256 en la JVM, 60 000 iteraciones; en producción se prefiere bcrypt/scrypt/Argon2 o `EncryptedSharedPreferences`/Keystore). La comparación es en **tiempo constante** (`MessageDigest.isEqual`) para evitar ataques de temporización. El mensaje de error es **genérico** ("Correo o contraseña incorrectos") para no revelar qué correos existen (*user enumeration*; OWASP ASVS V2). |
| **Protección contra fuerza bruta** | Bloqueo temporal tras N intentos fallidos (3 intentos → 30 s) y registro del intento; el contador se reinicia con un acceso correcto. Evita probar claves ilimitadamente. |
| **Recuperación de contraseña** | Flujo estándar: (1) el usuario pide un código; (2) la respuesta es **idéntica** exista o no el correo; (3) el código es aleatorio (`SecureRandom`, 6 dígitos), de **un solo uso**, con **vencimiento** (10 min) y **intentos limitados** (3); (4) solo se guarda su *hash* SHA-256; (5) al usarse se exige una contraseña nueva que cumpla la política (≥ 8 caracteres, al menos una letra y un número, sin espacios). Sin servidor de correo, la entrega se **simula** con una notificación privada (`VISIBILITY_PRIVATE`). |
| **Autorización por rol** | Verificar el rol **en cada capa**: la Activity (guardia en `onCreate`), el ViewModel (rechaza acciones del personal si el rol es CLIENTE) y los datos que se exponen (un cliente solo recibe sus pedidos, historial y avisos). Principio de mínimo privilegio. |
| **Enlaces profundos tras el login** | Si se abre `pizzeria://pedido/{id}` sin sesión, se guarda el *intent* original y se reanuda tras autenticarse (patrón "return-to"). |
| **Estado en tiempo real** | El repositorio expone `StateFlow<Instantanea>` (instantánea inmutable); el ViewModel lo recolecta en `viewModelScope` y la UI se recompone sola. Lo que cambia el Service o el Receiver aparece sin recargar. |
| **Motor de alertas por condiciones** | Reglas puras y deterministas (`MotorAlertas`) evaluadas periódicamente por el Service con un reloj inyectable: entrega próxima, atraso, recordatorio de preparación; cada alerta se emite **una sola vez** (clave de deduplicación). Promociones por día de la semana/rango de fechas. |
| **Registro de actividades (audit log)** | Bitácora de eventos inmutables (quién, cuándo, qué) con notas editables solo por el personal; los eventos automáticos no se pueden alterar (integridad). |
| **Animaciones eficientes en Compose** | `AnimatedVisibility`/`AnimatedContent` con `fadeIn`/`fadeOut` (animan solo `alpha`, sin relayout), `Modifier.animateItem()` en `LazyColumn` (requiere `key` estables) y `overridePendingTransition` con `res/anim/fade_*.xml` entre Activities. Duraciones cortas (200–500 ms). |
| **Optimización en Compose** | `LazyColumn`/`LazyVerticalGrid` con `key`; `remember(claves)` para derivar listas filtradas solo cuando cambian sus insumos; estado hoisted; trabajo costoso (PBKDF2) fuera del hilo principal (`withContext`); un reloj de UI que refresca cada 15 s en vez de cada frame; una sola instancia del repositorio. |
| **Manejo de errores** | `Result<T>` en el repositorio (errores esperados como valores, no excepciones); `sealed class ErrorAuth`; el ViewModel captura cualquier `Exception` inesperada (salvo `CancellationException`) y muestra un mensaje; validación en tiempo real que **guía** la corrección; el `Service` captura fallos por notificación para no detenerse. |
| **Pruebas con Robolectric + Compose** | `createEmptyComposeRule` + `ActivityScenario` ejecutan la UI real en la JVM; `shadowOf` permite verificar Intents, notificaciones y permisos; un reloj y un despachador **inyectables** hacen las pruebas rápidas y deterministas. |

---
## Sección 3 — Instrucciones específicas (transcripción literal)

> Fuente: `EFT/PMY2201_EFT_S9_Instrucciones_específicas (forma B).html` — Evaluación Final Transversal, Semana 9, Desarrollo App Móviles (PMY2201).

### Descripción de la actividad

En la novena semana del semestre, realizaremos la Evaluación Final Transversal (EFT), que consiste en una entrega de encargo con presentación donde, a través de un caso práctico, tendrás que realizar un desarrollo Móvil nativo, definiendo correctamente las funcionalidades propuestas, implementando de forma efectiva las herramientas entregadas por Kotlin y el entorno de Android Studio, y priorizando el cumplimiento de todos los requerimientos solicitados.

### Instrucciones específicas

Para la realización de la EFT, ten en cuenta las siguientes consideraciones:

- Tendrás que proponer una solución en lenguaje Kotlin y entorno de desarrollo Android Studio para un caso práctico, asegurando que tu propuesta sea coherente, eficiente y adecuada para los requerimientos planteados.
- La propuesta debe estar acompañada de una presentación, de máximo 10 minutos, que permita conocer la resolución de todos los requerimientos y la implementación de cada punto evaluado.
- Como entrega final debe entregar comprimido en formato ZIP o RAR los siguientes documentos:
  - Código fuente de su aplicativo.
  - APK de la aplicación.

### Contexto

Una pizzería desea digitalizar su operación diaria mediante una aplicación móvil que facilite la gestión de pedidos, registro de clientes, coordinación de repartidores y notificaciones automáticas para los clientes.

El objetivo es optimizar el servicio y mejorar la experiencia del cliente con una solución rápida y eficiente.

Frente a este contexto, el objetivo del examen es diseñar e implementar una aplicación móvil que cumpla con las siguientes necesidades:

### Requerimientos del Sistema

- La aplicación debe permitir que el personal autorizado inicie sesión y recupere su contraseña cuando sea necesario. Esto asegura que solo el personal autorizado tenga acceso a los datos sensibles de pedidos y clientes.
- La gestión de pedidos incluirá el registro de nuevos pedidos, actualización de su estado (en preparación, en camino, entregado) y la posibilidad de eliminarlos. Cada pedido deberá detallar datos como el tipo de pizza, ingredientes, tamaño y preferencias de entrega para un control preciso.
- El sistema permitirá también gestionar la información de los clientes, pudiendo agregar, actualizar o eliminar sus datos, como nombre, teléfono, dirección y preferencias de compra, para asegurar un servicio personalizado y actualizado.
- La aplicación ayudará en la coordinación de entregas, asignando pedidos a los repartidores y permitiendo la actualización en tiempo real del estado de cada entrega, optimizando la logística y asegurando entregas puntuales.
- Además, el sistema enviará notificaciones automáticas a los clientes, informándoles sobre el estado de sus pedidos y promociones especiales. Los clientes recibirán un aviso cuando su pedido esté próximo a ser entregado, manteniéndolos informados.
- Finalmente, los clientes podrán acceder a la plataforma para consultar el estado de sus pedidos, su historial y recibir notificaciones de promociones, mejorando su experiencia y fomentando la lealtad hacia la pizzería.

### Requerimientos técnicos

**Autenticación de Usuarios:**

- Implementar un sistema de autenticación para usuarios autorizados, utilizando credenciales de inicio de sesión.
- Incluir funcionalidad para restablecer contraseñas.

**Gestión de Entidades:**

- Crear, modificar y eliminar registros de las entidades principales del sistema (como usuarios, objetos o datos relevantes).
- Implementar filtrado y ordenamiento de las entidades según criterios establecidos.

**Registro de Actividades:**

- Permitir la creación y actualización de registros relacionados con el historial de interacciones o transacciones dentro del sistema.

**Notificaciones:**

- Implementar notificaciones automáticas para alertar a los usuarios sobre eventos importantes o pendientes, de acuerdo con condiciones predefinidas.

**Acceso de Usuarios:**

- Proporcionar una interfaz para que los usuarios accedan y consulten la información relevante sobre los datos que les conciernen.

**Interfaz de Usuario (UI):**

- Utilizar componentes básicos de interfaz gráfica como botones, textos, imágenes, y formularios para construir una experiencia de usuario intuitiva.
- Aplicar distintos tipos de layouts para organizar los elementos visuales en la aplicación.

**Animaciones y Efectos Visuales:**

- Implementar animaciones sencillas como efectos de "fade in" y "fade out" para mejorar la experiencia visual y hacer la aplicación más dinámica.

**Patrones de Arquitectura:**

- Aplicar un patrón de arquitectura adecuado (como MVVM) para separar las capas de presentación, lógica de negocio y datos en la aplicación.

**Control de Flujo y Estructuras de Datos:**

- Utilizar estructuras de control (condicionales, bucles) y colecciones (listas, mapas) de Kotlin para gestionar y organizar los datos de manera eficiente.

**Manejo de Errores:**

- Implementar el manejo adecuado de excepciones y errores para garantizar la estabilidad y confiabilidad de la aplicación.

- Para cumplir con los requisitos mencionados, deberás realizar los siguientes pasos:

#### Paso 1: Sistema de Autenticación

- Desarrolla un sistema de autenticación que permita a los usuarios autorizados iniciar sesión de manera segura, considerando la implementación de un proceso de recuperación de contraseñas.

#### Paso 2: Gestión de Entidades

- Crea las funcionalidades necesarias para gestionar entidades del sistema, permitiendo su creación, actualización, eliminación y visualización de manera eficiente.
- Implementa un mecanismo que permita la fácil organización de la información en listas o categorías.

#### Paso 3: Gestión de Eventos

- Implementa una funcionalidad que permita registrar y gestionar eventos o actividades importantes, asegurando que se pueda realizar un seguimiento de estos, y que los usuarios puedan interactuar con ellos de manera fluida.

#### Paso 4: Sistema de Notificaciones

- Desarrolla una funcionalidad que permita notificar a los usuarios sobre eventos relevantes en el sistema, enviando recordatorios o alertas automáticas en función de ciertas condiciones predefinidas.

#### Paso 5: Interfaz de Usuario

- Crea una interfaz de usuario simple pero efectiva, utilizando elementos visuales adecuados para que los usuarios puedan interactuar de manera intuitiva con las funcionalidades del sistema.

#### Paso 6: Efectos Visuales

- Integra efectos visuales y animaciones sencillas que mejoren la experiencia del usuario sin afectar el rendimiento de la aplicación, asegurando transiciones suaves entre diferentes estados o acciones.

#### Paso 7: Manejo de Errores

- Considera el manejo adecuado de errores y excepciones, garantizando que el sistema sea robusto y capaz de manejar situaciones inesperadas sin interrumpir la experiencia del usuario.

#### Paso 8: Optimización

- Ajusta y optimiza el sistema para mejorar el rendimiento general, asegurando que las interacciones sean rápidas y fluidas, con especial atención en la experiencia del usuario final.

#### Paso 9: Presentación

Para este paso, tendrás que realizar una presentación en video de tu proyecto (entre 5 a 10 minutos). En él, debes grabar la evidencia del trabajo a través de Kaltura.

En este video, se espera que compartas el proceso completo de la implementación de su proyecto desarrollado con las herramientas entregadas por Kotlin y el entorno de Android Studio, donde deberás incluir:

- Cómo un usuario autorizado puede ingresar al sistema utilizando sus credenciales. Aquí se debería demostrar tanto un inicio de sesión exitoso como cómo se maneja un intento fallido. También podría incluir una breve demostración del proceso de restablecimiento de contraseña si se ha implementado.
- A continuación, deberás mostrar cómo se gestiona una entidad dentro del sistema. Esto incluye cómo se agrega, actualiza o elimina una entidad, y cómo se lista la información. Debería explicar brevemente las opciones de filtrado o búsqueda si están disponibles.
- El flujo debe incluir la demostración del registro de una nueva actividad o evento en el sistema, como la creación de un pedido. También debe indicar cómo los usuarios pueden ver el historial de actividades asociadas a una entidad y cómo se puede actualizar o eliminar un registro existente.
- Se deberá visualizar cómo el sistema envía notificaciones automáticas a los usuarios, activadas por eventos importantes como fecha de entrega del pedido, explicando cómo estas notificaciones se generan y cómo el usuario las recibe.
- Se debe realizar un recorrido rápido por la interfaz de usuario, mostrando cómo se organizan los diferentes componentes visuales y cómo los usuarios interactúan con la aplicación. Se debería destacar la facilidad de uso y la disposición intuitiva de los elementos.
- Muestra las animaciones implementadas, como la aparición y desaparición de elementos en la pantalla. Es importante que se visualice cómo estas animaciones mejoran la experiencia del usuario sin afectar el rendimiento de la aplicación.
- Finalmente, indica cómo se manejan los errores en el sistema, mostrando ejemplos prácticos de lo que ocurre cuando se produce un fallo, como el ingreso incorrecto de datos. Debería explicar brevemente cómo el sistema guía al usuario para corregir el problema.

#### Paso 10: Entrega

- Para finalizar envía el video de muestra con todo el flujo de la aplicación más el código fuente y el APK de la aplicación comprimido en un archivo RAR/ZIP.
- El vídeo se envía en fecha acordada, incluyendo el código fuente y el APK de la aplicación comprimido en un archivo RAR/ZIP.

---

## Sección 4 — Pauta de evaluación (columna "Completamente Logrado 100%")

Descriptor del nivel: *"Logro completo del manejo del indicador, se considera como el punto óptimo, de acuerdo al área evaluada, dentro del rango de competente"*. Transcripción literal de la columna "Completamente Logrado (100%)"; el nombre corto del criterio es del autor.

| N° | Criterio | Completamente Logrado (100%) | Puntos |
|---|---|---|---|
| 1 | Autenticación segura y recuperación | Desarrolla un sistema de autenticación seguro con proceso de recuperación de contraseñas implementado completamente. | 10 |
| 2 | CRUD + listas y categorías | Crea todas las funcionalidades CRUD con un mecanismo completo de organización en listas y categorías. | 15 |
| 3 | Registro, seguimiento y filtros | Implementa el sistema completo con registro detallado, seguimiento en tiempo real, filtros avanzados y funcionalidades complementarias. | 15 |
| 4 | Notificaciones automáticas | Desarrolla la funcionalidad completa de notificaciones automáticas con recordatorios y alertas basadas en condiciones predefinidas. | 10 |
| 5 | Interfaz de usuario | Crea una interfaz simple, efectiva e intuitiva con todos los elementos visuales adecuados para la interacción. | 10 |
| 6 | Efectos visuales y animaciones | Integra efectos visuales y animaciones sencillas con transiciones suaves, sin afectar el rendimiento. | 10 |
| 7 | Manejo de errores | Considera completamente el manejo de errores y excepciones, garantizando un sistema robusto sin interrupciones. | 10 |
| 8 | Optimización | Ajusta completamente el sistema logrando interacciones rápidas y fluidas, optimizando toda la experiencia del usuario. | 5 |
| 9 | Presentación en video | Presenta en video todas las funcionalidades y procesos detalladamente, de forma profesional, con una calidad audiovisual excelente. | 10 |
| 10 | Organización, documentación y APK | Organiza todos los elementos requeridos y documenta exhaustivamente el código, entregando un APK funcional en el formato especificado. | 5 |
| | **Total** | | **100** |
