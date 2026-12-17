# Metodología de trabajo — Evaluación Final Transversal (EFT)

**Autor:** Nicolás Ariel · Desarrollo de Aplicaciones Móviles I (PMY2201)

> Marco de trabajo heredado de S1, S2 y S3 y aplicado a la EFT de la Semana 9.
> Ciclo: **documentar → planificar → construir → probar → evidenciar → entregar**.

---

## 1. Metodología usada (heredada de sesiones previas)

Se aplica el flujo **Spec-Driven Development (SDD)** sobre el patrón *Targets → Pasos*:

**Targets**
1. **Entregable principal:** proyecto Android (Kotlin + Android Studio) con código fuente y APK, comprimido en ZIP.
2. **Presentación:** guion de presentación (`docs/guion_presentacion.md`) y presentación HTML (`docs/presentacion.html`) para apoyar el video de 5–10 min.

**Pasos**
1. **Construcción por etapas** — se parte de S3 (app completa con Activities, Service, Provider y Receiver), que a su vez reutiliza S2 (multimódulo, animaciones, menú) y S1 (validaciones). Etapas: dominio → autenticación → entidades → eventos → notificaciones → UI → animaciones → errores → optimización → documentación → entrega.
2. **Iteración contra la pauta** — se evalúa lo construido como un profesor de ingeniería de software, criterio por criterio, con la columna "Completamente Logrado (100%)". *Ver sección 5.*
3. **Aplicación del feedback del profesor** — *ver sección 6* (no hay feedback escrito disponible para S1/S2/S3).
4. **Formato de entrega** — ZIP con código fuente + APK, video en Kaltura.

---

## 2. Contexto de herramientas y métodos (consolidado de las guías)

| Concepto (guía) | Aplicación en la solución |
|---|---|
| Kotlin: `if`/`when`, colecciones, `try/catch`, null safety, Regex y Ranges (S1) | Reglas de filtrado/orden con colecciones (`filter`, `sortedBy`, `groupBy`, `map`), `when` para estados y roles, `Regex` y rangos en `Validaciones`. |
| Android Studio, AVD, estructura del proyecto (S2, Sem. 4) | Proyecto Android Studio con ejecución en emulador/dispositivo; el entorno de desarrollo no tenía aceleración KVM, por lo que se verificó con Robolectric. |
| Gradle y modularización (S2, Sem. 5) | `:app` (Android), `:ui` (Compose), `:datos` y `:utilidades` (JVM puros), catálogo de versiones `libs.versions.toml`, `assembleDebug` genera el APK. |
| Animaciones, menús y notificaciones de progreso (S2, Sem. 6) | `fadeIn`/`fadeOut`, `AnimatedVisibility`/`AnimatedContent`, `res/anim/fade_*.xml`, menú desplegable con cierre de sesión, indicador de carga por operación. |
| MVVM + repositorio, SOLID/KISS/DRY (S3, Sem. 7) | `AccesoViewModel` y `PizzeriaViewModel` exponen estado; las pantallas lo observan; `UsuarioRepositorio` y `PizzeriaRepositorio` abstraen los datos; una responsabilidad por clase. |
| Compose + Material 3, layouts (S3, Sem. 8) | `Scaffold`, `TopAppBar`, `Card`, `FlowRow`, `LazyColumn`, `LazyVerticalGrid`, formularios con validación en tiempo real. |
| Activity, Service, Provider, Receiver, Intents (S3, Sem. 8) | Activities con guardia por rol; Service en primer plano que genera las notificaciones; Provider con permiso propio; Receiver de Wi-Fi; Intents explícitos, implícitos y filter `pizzeria://pedido/{id}`. |
| Patrón de login del profesor | `UsuarioRepositorio` inyectado a un ViewModel con una clase de estado inmutable; transición *fade* entre acceso y pantalla principal. |

Herramientas: Android Studio, Kotlin 2.0, Jetpack Compose (BOM 2024.09), Gradle 8.10 (wrapper), JDK 21, JUnit 4, Robolectric 4.14, Compose UI Test, `adb`.

---

## 3. Ejemplos de referencia (carpetas/proyectos de la sesión)

- **S1** (`S1/S1_App_Mobil_I`): dominio y validaciones en Kotlin/JVM; modelo de documentación `docs/{tecnicas,metodologia,sdd}.md`.
- **S2** (`S2/S2_App_Mobil_I`): estructura multimódulo con Compose, animaciones, menú e indicador de progreso.
- **S3** (`S3/S3_App_Mobil_I`): **base directa** de la EFT — Activities, Service, Content Provider, Receiver, Intents y 121 pruebas.
- **Ejemplo del profesor** (`euc-duoc/duoc-movil1-PMY2201`, `ejemplo-login-simple`): patrón de login con repositorio inyectado y estado.

Qué se **conservó**, qué se **cambió** y qué se **agregó** respecto de S3:

| | Detalle |
|---|---|
| Conservado | Multimódulo, `PizzeriaApp`, Service en primer plano, Content Provider con permiso propio, Receiver de Wi-Fi, compartir/CSV, enlace `pizzeria://pedido/{id}`, canal de notificaciones. |
| Cambiado | La app ya no abre en la pantalla principal: abre en el **acceso**; cada Activity exige sesión y rol; el repositorio publica `StateFlow`; las notificaciones nacen de reglas (`MotorAlertas`) y no de un solo cambio de estado. |
| Agregado | Autenticación segura + recuperación, roles, clientes con dirección/preferencias, pedidos con tamaño/ingredientes/preferencias/plazo, edición y eliminación, historial con notas, filtros avanzados, portal del cliente, promociones, motor de alertas, pantalla de acceso con animaciones. |

---

## 4. Flujo de trabajo recomendado (apunta a los RF de `sdd.md`)

1. **Documentar** — leer instrucciones y pauta; transcribir (`tecnicas.md`, secciones 3–4); definir RF y specs (`sdd.md`).
2. **Planificar** — decidir qué se reutiliza de S1/S2/S3 y qué se agrega (tabla de la sección 3).
3. **Construir (de adentro hacia afuera)** — dominio y reglas puras con pruebas (RF1–RF4) → ViewModels (RF1–RF3, RF7) → pantallas (RF5–RF6) → componentes Android (RF3–RF4).
4. **Probar** — cada capa con su tipo de prueba: JVM para reglas, ViewModel con dispatcher de prueba, UI con Robolectric + Compose. `./gradlew test lintDebug assembleDebug`.
5. **Evidenciar** — video (RF9) y capturas.
6. **Entregar** — ZIP con código fuente (sin `build/`, `.gradle/`, `local.properties`) + APK (RF10).

---

## 5. Iteración con la pauta (Paso 2) — autoevaluación como profesor

Lectura de cada criterio contra la columna "Completamente Logrado (100%)" y brechas detectadas.

| N° | Criterio (puntos) | Evidencia en la entrega | Brecha / acción |
|---|---|---|---|
| 1 | Autenticación segura + recuperación (10) | PBKDF2 + sal, tiempo constante, bloqueo 3 intentos/30 s, mensajes genéricos, código de un solo uso con vencimiento (`AccesoViewModelTest`, `AccesoUiTest`, `UsuarioRepositorioLocalTest`). | Las cuentas son de demostración y viven en memoria; documentado como límite. |
| 2 | CRUD + listas/categorías (15) | Pedidos, clientes, repartidores y notas con crear/leer/editar/eliminar; chips por estado con conteo, filtros y 6 órdenes. | Cubierto. Se agregó la edición de pedidos (S3 solo creaba) y la protección de clientes con pedidos activos. |
| 3 | Registro, seguimiento y filtros (15) | Historial por pedido y global (filtro por tipo/texto), cuenta regresiva en vivo, asignación a repartidores, CSV, Provider, enlace externo. | Cubierto. "Funcionalidades complementarias": CSV, compartir, Provider, Receiver, portal del cliente. |
| 4 | Notificaciones automáticas (10) | `MotorAlertas` (próxima entrega, atraso, recordatorio) + estado + promociones; una sola vez; por rol (`SeguimientoPedidosServiceTest`). | Entrega local (sin FCM); documentado. |
| 5 | UI simple, efectiva, intuitiva (10) | Material 3, tarjetas con color por estado, formulario con validación en vivo, adaptable (teléfono/tablet), portal del cliente, tema oscuro. | Falta evidencia visual real en emulador: se mostrará en el video. |
| 6 | Efectos visuales (10) | Fade entre Activities, fade de formulario/mensajes/pasos/pestañas, `animateItem()` en listas. | Se retiró `animateItem` de la lista del historial global: al filtrarla, las pruebas de Robolectric quedaban esperando indefinidamente; sin esa animación pasan. Las demás listas la conservan y el historial por pedido y el portal siguen con fade de pantalla. |
| 7 | Manejo de errores (10) | `Result`, `ErrorAuth`, captura global en el ViewModel, validación en vivo, confirmaciones, pedidos ajenos "no disponibles". | Cubierto. |
| 8 | Optimización (5) | `key`, `remember(claves)`, hash fuera del hilo principal, reloj de 15 s, estado inmutable. | R8 (`isMinifyEnabled`) queda como mejora futura: no se activó para no entregar un APK de release sin haberlo probado en dispositivo. |
| 9 | Video (10) | Guion cronometrado y presentación HTML listos. | **Pendiente:** grabar el video en Kaltura. |
| 10 | Organización, documentación y APK (5) | KDoc, README, `docs/`, APK de `assembleDebug`, ZIP. | Cubierto; verificar que el APK instale en el dispositivo del profesor. |

---

## 6. Aplicación del feedback del profesor (Paso 3)

No se encontró retroalimentación escrita del profesor para S1, S2 ni S3 en las carpetas del curso (ni `contexto-Sx.md` ni `evaluacion_pauta.md`). Se deja la tabla lista para completarla si existe:

| Sesión | Sugerencia del profesor | Aplicación |
|---|---|---|
| S1 | *(sin feedback disponible)* | — |
| S2 | *(sin feedback disponible)* | — |
| S3 | *(sin feedback disponible)* | — |

Mientras tanto, se aplicaron las **mejoras que la propia S3 dejó anotadas como futuras** y las recomendaciones del ejemplo del profesor: estado de UI en una clase inmutable, repositorio inyectado en el ViewModel, transición *fade* entre acceso y pantalla principal, y pruebas automatizadas de cada capa.

---

## 7. Formato de entrega (Paso 4)

- Archivo **`EFT_App_Mobil_I.zip`** con el código fuente del proyecto y el APK (`PizzeriaEFT-debug.apk`), según las instrucciones (ZIP o RAR).
- Video de 5 a 10 minutos en Kaltura (guion en `docs/guion_presentacion.md`).
- Portada/autoría: Nicolás Ariel, Desarrollo de Aplicaciones Móviles I (PMY2201), Duoc UC.
