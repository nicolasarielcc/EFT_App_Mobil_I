# SDD — Evaluación Final Transversal (EFT): Gestión de una pizzería

Evaluación Final Transversal — Semana 9 · Desarrollo de Aplicaciones Móviles I (PMY2201)

**Autor:** Nicolás Ariel

---

## 1. Visión general

**Contexto.** Una pizzería quiere digitalizar su operación diaria con una app móvil nativa (Kotlin + Android Studio) que facilite la gestión de pedidos, el registro de clientes, la coordinación de repartidores y las notificaciones automáticas. La EFT integra todo el curso: Kotlin (S1), Android Studio, Gradle y animaciones (S2) y arquitectura MVVM, Compose y componentes Android (S3).

**Alcance.** La aplicación debe:
- Autenticar al personal (y a los clientes) de forma segura y permitir recuperar la contraseña.
- Gestionar pedidos (crear, actualizar estado, editar, eliminar) con tipo de pizza, ingredientes, tamaño y preferencias de entrega.
- Gestionar clientes (agregar, actualizar, eliminar) con nombre, teléfono, dirección y preferencias.
- Coordinar entregas: asignar pedidos a repartidores y actualizar el estado en tiempo real.
- Enviar notificaciones automáticas (estado del pedido, promociones, "pedido próximo a ser entregado").
- Dar a los clientes acceso para consultar el estado de sus pedidos, su historial y las promociones.
- Cumplir los requerimientos técnicos: CRUD con filtrado y ordenamiento, registro de actividades, UI con layouts, animaciones *fade in/out*, MVVM, colecciones y control de flujo, manejo de errores y optimización.
- Entregarse como ZIP/RAR con **código fuente + APK**, acompañado de un video de 5 a 10 minutos.

**Base (reutilizar, no rehacer).**

| Origen | Se reutiliza | Se amplía en la EFT |
|---|---|---|
| S1 (`S1_App_Mobil_I`) | Reglas de validación (Regex y rangos): correo, teléfono `+XX (XXX) XXX-XXXX`, cantidad 1–100; flujo de estados del pedido. | `validarClave`, `validarCodigo`, `validarMinutos`; teléfono y dirección del cliente. |
| S2 (`S2_App_Mobil_I`) | Estructura multimódulo `:app`/`:ui`/`:datos`/`:utilidades`, Gradle con catálogo de versiones, `Tema`, animaciones *fade*, menú e indicador de carga. | Menú desplegable con cierre de sesión, indicador de progreso por operación, transiciones *fade* entre Activities. |
| S3 (`S3_App_Mobil_I`) | `PizzeriaApp` (instancia única), `PizzeriaViewModel`, Activities con Intents, Service en primer plano, Content Provider con permiso propio, Broadcast Receiver, Compartir/CSV, pruebas con Robolectric. | Autenticación y roles, edición/eliminación de pedidos, historial con notas, filtros avanzados, motor de alertas, portal del cliente, tamaño de pizza, ingredientes. |
| Ejemplo del profesor (`euc-duoc/duoc-movil1-PMY2201`) | Patrón de login: `UsuarioRepository` inyectado en un ViewModel con una clase de estado, y transición *fade* entre login y bienvenida. | `AccesoViewModel` + `UsuarioRepositorio` + `EstadoAcceso`; la recuperación de contraseña y el bloqueo extienden el patrón. |

**Decisiones de diseño.**

| # | Decisión | Motivo |
|---|---|---|
| D1 | Mantener el multimódulo de S3 y poner la lógica en módulos **JVM puros** (`:datos`, `:utilidades`). | Las reglas (autenticación, alertas, filtros) se prueban en milisegundos, sin emulador, y la capa de datos no depende de Android. |
| D2 | **Una sola instancia** del repositorio y de la sesión, expuestas por `PizzeriaApp`. | Activity, Service, Provider y Receiver los crea el sistema; deben compartir el mismo estado. |
| D3 | El repositorio publica `StateFlow<Instantanea>` (instantánea inmutable) en vez de que cada pantalla "recargue". | Cumple "seguimiento en tiempo real": lo que cambia el Service, el Receiver u otra pantalla se ve sin refrescar. |
| D4 | Contraseñas con **PBKDF2-HMAC-SHA256 + sal por usuario**, comparación en tiempo constante, bloqueo tras 3 intentos y mensajes genéricos. | Autenticación "segura" (criterio 1) sin depender de librerías externas. Las cuentas de demostración viven en memoria (ver *Límites*). |
| D5 | Recuperación con **código de 6 dígitos**, de un solo uso, 10 min de vigencia, 3 intentos y solo su hash guardado. La entrega se **simula** con una notificación privada. | No hay servidor de correo; la notificación imita el canal y demuestra el flujo completo. Si no se puede notificar, se muestra el código en pantalla (modo demostración). |
| D6 | **Dos roles**: `PERSONAL` (gestiona) y `CLIENTE` (consulta). Se verifica en la Activity, en el ViewModel y en los datos expuestos. | "Solo personal autorizado accede a datos sensibles" y "el cliente consulta sus pedidos, historial y promociones". |
| D7 | Alertas = reglas **puras** (`MotorAlertas`) evaluadas periódicamente por el Service, con reloj inyectable y deduplicación. | Notificaciones "automáticas según condiciones predefinidas" (criterio 4), reproducibles en pruebas. |
| D8 | Animaciones solo de **opacidad** (`fadeIn`/`fadeOut`, `animateItem`, `res/anim/fade_*.xml`). | Lo pide la instrucción y no afecta el rendimiento (no provoca relayout). |
| D9 | Errores esperados como valores (`Result<T>`, `sealed class ErrorAuth`); el ViewModel captura además cualquier excepción inesperada. | Un fallo nunca cierra la app (criterio 7). |
| D10 | `minSdk 26`, `targetSdk 35`; pruebas de UI con Robolectric + Compose Test. | Continuidad con S2/S3. Sin emulador disponible en el entorno de desarrollo, la verificación es automatizada (258 pruebas). |

**Fases (local → nube).** El desarrollo y la verificación se hacen en local (Android Studio / `./gradlew`). La "nube" corresponde a la plataforma de entrega: video en Kaltura y archivo ZIP con código y APK.

---

## 2. Requerimientos funcionales

> Regla de construcción: cada **Paso** de las instrucciones = 1 RF; cada detalle de los "Requerimientos del sistema" y "técnicos" = 1 spec. Los Pasos 9 y 10 son de entrega y se tratan como RF de proceso.

### RF1 — Sistema de autenticación (Paso 1)
**Objetivo:** que solo usuarios autorizados inicien sesión de forma segura y puedan recuperar su contraseña.
**Specs:**
- S1.1 — Inicio de sesión con correo y contraseña; la contraseña puede mostrarse/ocultarse.
- S1.2 — La contraseña nunca se guarda: se guarda un hash PBKDF2 con sal única por usuario; la comparación es en tiempo constante.
- S1.3 — Credenciales incorrectas → mensaje **genérico** idéntico para "correo inexistente" y "clave incorrecta".
- S1.4 — Tras 3 intentos fallidos la cuenta se bloquea 30 s y se informa el tiempo restante.
- S1.5 — Recuperación en 2 pasos: pedir código (respuesta idéntica exista o no el correo) y fijar contraseña nueva con el código.
- S1.6 — Código de 6 dígitos, un solo uso, vigencia de 10 min, máximo 3 intentos, solo se guarda su hash; se entrega por notificación privada.
- S1.7 — Política de contraseña nueva (≥ 8 caracteres, con letra y número, sin espacios) con requisitos visibles en tiempo real.
- S1.8 — Autorización por rol en Activity, ViewModel y datos; un enlace profundo abierto sin sesión se conserva y se abre tras ingresar.
- S1.9 — Cerrar sesión desde el menú; cada acceso queda en el historial.
**Criterio de aceptación (CL 100%):** > Desarrolla un sistema de autenticación seguro con proceso de recuperación de contraseñas implementado completamente. (10 puntos)

### RF2 — Gestión de entidades (Paso 2)
**Objetivo:** CRUD completo de las entidades principales, organizadas en listas y categorías.
**Specs:**
- S2.1 — **Pedidos:** crear (cliente, pizza, tamaño, ingredientes extra, cantidad, dirección, preferencias de entrega, plazo en minutos), ver, editar (mientras estén activos) y eliminar (con confirmación).
- S2.2 — **Estados del pedido:** en preparación → listo → en camino → entregado (más cancelado), con "Pasar a: …" y confirmación para cancelar.
- S2.3 — **Clientes:** agregar, editar y eliminar con nombre, correo, teléfono (normalizado a `+56 (9XX) XXX-XXXX`), dirección y preferencias; no se elimina a quien tiene pedidos activos.
- S2.4 — **Repartidores:** lista con disponibilidad (interruptor), zona y pedidos activos.
- S2.5 — Organización en **listas** (`LazyColumn`/`LazyVerticalGrid`) y **categorías** (chips por estado con conteo, filtro por repartidor, por atrasados).
- S2.6 — **Filtrado y ordenamiento:** búsqueda de texto (sin distinguir tildes ni mayúsculas) y pedidos por más recientes / más antiguos / mayor total / menor total / cliente (A-Z) / estado; clientes por nombre (A-Z), nombre (Z-A) o correo.
- S2.7 — Validación en tiempo real de cada campo; el botón de guardar solo se habilita con datos válidos.
**Criterio de aceptación (CL 100%):** > Crea todas las funcionalidades CRUD con un mecanismo completo de organización en listas y categorías. (15 puntos)

### RF3 — Gestión de eventos (Paso 3)
**Objetivo:** registrar y seguir eventos importantes (pedidos y su historial) con interacción fluida y seguimiento en tiempo real.
**Specs:**
- S3.1 — Cada acción relevante genera un **evento** inmutable (quién, cuándo, qué): pedido creado/editado/eliminado, cambio de estado, asignación, notificación enviada, inicio/cierre de sesión.
- S3.2 — **Historial por pedido** en el detalle y **historial global** con búsqueda de texto y filtro por tipo de evento.
- S3.3 — **Notas** del personal en cada pedido: crear, editar y eliminar (los eventos automáticos no son editables).
- S3.4 — **Seguimiento en tiempo real:** estado, cuenta regresiva ("Llega en 7 min", "Atrasado 3 min") y pantalla actualizada sin recargar cuando cambia el repositorio.
- S3.5 — **Coordinación de entregas:** asignar pedidos a repartidores disponibles, avanzar el estado desde la pantalla del repartidor; al entregar el repartidor queda libre.
- S3.6 — **Funcionalidades complementarias:** exportar CSV, compartir un pedido (intent implícito), abrirlo desde un enlace `pizzeria://pedido/{id}`, Content Provider con permiso propio, sincronización al conectarse a Wi-Fi.
**Criterio de aceptación (CL 100%):** > Implementa el sistema completo con registro detallado, seguimiento en tiempo real, filtros avanzados y funcionalidades complementarias. (15 puntos)

### RF4 — Sistema de notificaciones (Paso 4)
**Objetivo:** notificar automáticamente a los usuarios con recordatorios y alertas según condiciones predefinidas.
**Specs:**
- S4.1 — **Service en primer plano** (`dataSync`) que evalúa las reglas cada 10 s y publica los avisos como notificaciones del sistema (canal de alta importancia, permiso `POST_NOTIFICATIONS`).
- S4.2 — **Cambios de estado:** aviso al cliente cuando su pedido va "en camino" y cuando "llegó".
- S4.3 — **Pedido próximo a ser entregado:** pedido en camino con ≤ 5 min restantes (o la mitad del plazo si es corto).
- S4.4 — **Alertas internas** al personal: pedido **atrasado** y **recordatorio** de pedido en preparación por más de 15 min.
- S4.5 — **Promociones** por día/fechas (martes 2×1, viernes con bebida, verano) enviadas a los clientes.
- S4.6 — Cada alerta se emite **una sola vez**; un cliente solo recibe sus avisos y las promociones; sin permiso de notificaciones la app sigue funcionando.
- S4.7 — Al tocar la notificación se abre el detalle del pedido (o la app).
**Criterio de aceptación (CL 100%):** > Desarrolla la funcionalidad completa de notificaciones automáticas con recordatorios y alertas basadas en condiciones predefinidas. (10 puntos)

### RF5 — Interfaz de usuario (Paso 5)
**Objetivo:** una interfaz simple, efectiva e intuitiva con los elementos visuales adecuados.
**Specs:**
- S5.1 — Componentes: botones, textos, **imágenes** (logo), formularios con validación, chips, menús desplegables, diálogos de confirmación, tarjetas.
- S5.2 — **Layouts** variados: `Column`, `Row`, `Box`, `FlowRow`, `LazyColumn`, `LazyVerticalGrid`, `Scaffold` + `TopAppBar`.
- S5.3 — **Material 3** con tema claro/oscuro; colores por estado del pedido; textos y `contentDescription` accesibles.
- S5.4 — **Adaptable:** una columna en teléfono y dos columnas (formulario + lista) en pantallas ≥ 720 dp.
- S5.5 — **Portal del cliente** con tres pestañas: Pedidos, Historial y Avisos/Promociones.
- S5.6 — Navegación por Activities con Intents explícitos y menú con cierre de sesión.
**Criterio de aceptación (CL 100%):** > Crea una interfaz simple, efectiva e intuitiva con todos los elementos visuales adecuados para la interacción. (10 puntos)

### RF6 — Efectos visuales (Paso 6)
**Objetivo:** animaciones sencillas y suaves que mejoren la experiencia sin afectar el rendimiento.
**Specs:**
- S6.1 — *Fade in/out* entre Activities (`overridePendingTransition` con `res/anim/fade_in.xml`/`fade_out.xml`).
- S6.2 — *Fade in/out* de elementos: formulario de pedido, panel de cuentas de prueba, mensajes de error, cambio entre pasos del acceso y entre pestañas (`AnimatedVisibility`/`AnimatedContent`).
- S6.3 — Las tarjetas de las listas aparecen, desaparecen y se reubican con `animateItem()` al crear, eliminar o filtrar.
- S6.4 — Duraciones de 200–500 ms y solo opacidad/posición: sin relayout, sin animaciones infinitas.
- S6.5 — Indicador de progreso mientras se ejecutan operaciones (como en S2).
**Criterio de aceptación (CL 100%):** > Integra efectos visuales y animaciones sencillas con transiciones suaves, sin afectar el rendimiento. (10 puntos)

### RF7 — Manejo de errores (Paso 7)
**Objetivo:** un sistema robusto que maneje fallos sin interrumpir la experiencia.
**Specs:**
- S7.1 — Validación **en vivo** con mensajes que guían la corrección (correo, teléfono, dirección, cantidad, plazo, nota, contraseña, código).
- S7.2 — Errores esperados como `Result`/`ErrorAuth` con mensajes claros: correo duplicado, cliente con pedidos activos, sin repartidores disponibles, pedido ya finalizado, código vencido o incorrecto, cuenta bloqueada.
- S7.3 — El ViewModel captura toda excepción inesperada (menos cancelaciones) y muestra "Ocurrió un error inesperado…"; la app no se cierra.
- S7.4 — Acciones destructivas con confirmación (eliminar, cancelar).
- S7.5 — Un pedido inexistente o ajeno muestra "no disponible" sin revelar datos; enlaces mal formados no rompen la app.
- S7.6 — Sin permiso de notificaciones o con fallos al notificar, el Service continúa.
**Criterio de aceptación (CL 100%):** > Considera completamente el manejo de errores y excepciones, garantizando un sistema robusto sin interrupciones. (10 puntos)

### RF8 — Optimización (Paso 8)
**Objetivo:** interacciones rápidas y fluidas.
**Specs:**
- S8.1 — Listas perezosas con `key` estable; derivaciones (filtrado/orden) con `remember(claves)` que solo se recalculan cuando cambian sus insumos.
- S8.2 — El trabajo costoso (hash PBKDF2) se ejecuta fuera del hilo principal; el repositorio y la sesión son únicos.
- S8.3 — Reloj de la UI cada 15 s (no por frame); el Service evalúa cada 10 s con deduplicación.
- S8.4 — Estado inmutable en `StateFlow`: solo se recompone lo que cambia.
- S8.5 — Pruebas rápidas y deterministas (reloj y despachador inyectables): 258 pruebas en ~2 min.
**Criterio de aceptación (CL 100%):** > Ajusta completamente el sistema logrando interacciones rápidas y fluidas, optimizando toda la experiencia del usuario. (5 puntos)

### RF9 — Presentación en video (Paso 9)
**Objetivo:** un video de 5 a 10 min (Kaltura) que muestre todo el flujo y explique cada proceso.
**Specs:**
- S9.1 — Ingreso exitoso, intento fallido (mensaje genérico y bloqueo) y recuperación de contraseña.
- S9.2 — Gestión de una entidad: agregar, actualizar, eliminar, listar, filtrar y buscar.
- S9.3 — Registro de un pedido, historial del pedido y edición/eliminación de un registro (notas).
- S9.4 — Notificaciones automáticas: cómo se generan (reglas del Service) y cómo las recibe el usuario.
- S9.5 — Recorrido por la interfaz (personal y cliente), animaciones y manejo de errores.
- S9.6 — Guion: `docs/guion_presentacion.md`; apoyo visual: `docs/presentacion.html`.
**Criterio de aceptación (CL 100%):** > Presenta en video todas las funcionalidades y procesos detalladamente, de forma profesional, con una calidad audiovisual excelente. (10 puntos)

### RF10 — Entrega (Paso 10)
**Objetivo:** entregar organizado, documentado y con APK funcional en el formato pedido.
**Specs:**
- S10.1 — Archivo **ZIP** con el código fuente (sin `build/`, `.gradle/` ni `local.properties`) y el **APK**.
- S10.2 — Código documentado con KDoc en las clases públicas y comentarios del "por qué".
- S10.3 — `README.md` (qué es, cuentas de prueba, cómo compilar/probar, límites) y `docs/` (técnicas, metodología, SDD, guion).
- S10.4 — Verificación: `./gradlew test` (258 pruebas), `lintDebug` sin errores y `assembleDebug`.
**Criterio de aceptación (CL 100%):** > Organiza todos los elementos requeridos y documenta exhaustivamente el código, entregando un APK funcional en el formato especificado. (5 puntos)

---

## 3. Fases de desarrollo (local → nube)

| Fase | Contenido | Resultado |
|---|---|---|
| 1. Dominio | Modelo, reglas (filtros, alertas, promociones), autenticación y repositorios en módulos JVM. | `:datos` y `:utilidades` con 87 pruebas. |
| 2. Presentación | ViewModels (`AccesoViewModel`, `PizzeriaViewModel`) y pantallas Compose por rol. | `:ui` con 32 pruebas. |
| 3. Android | Activities con guardia de acceso, Service, Provider, Receiver, notificaciones, transiciones. | `:app` con 139 pruebas de UI/integración. |
| 4. Verificación | `./gradlew test`, `lintDebug`, `assembleDebug`. | 258 pruebas sin fallos; lint sin errores. |
| 5. Entrega (nube) | Documentación, video en Kaltura, ZIP con código + APK. | `EFT_App_Mobil_I.zip`. |

---

## 4. Criterios de aceptación (tabla resumen)

| N° | RF | Criterio de aceptación (100%) | Puntos |
|---|---|---|---|
| 1 | RF1 — Autenticación | Desarrolla un sistema de autenticación seguro con proceso de recuperación de contraseñas implementado completamente. | 10 |
| 2 | RF2 — Gestión de entidades | Crea todas las funcionalidades CRUD con un mecanismo completo de organización en listas y categorías. | 15 |
| 3 | RF3 — Gestión de eventos | Implementa el sistema completo con registro detallado, seguimiento en tiempo real, filtros avanzados y funcionalidades complementarias. | 15 |
| 4 | RF4 — Notificaciones | Desarrolla la funcionalidad completa de notificaciones automáticas con recordatorios y alertas basadas en condiciones predefinidas. | 10 |
| 5 | RF5 — Interfaz de usuario | Crea una interfaz simple, efectiva e intuitiva con todos los elementos visuales adecuados para la interacción. | 10 |
| 6 | RF6 — Efectos visuales | Integra efectos visuales y animaciones sencillas con transiciones suaves, sin afectar el rendimiento. | 10 |
| 7 | RF7 — Manejo de errores | Considera completamente el manejo de errores y excepciones, garantizando un sistema robusto sin interrupciones. | 10 |
| 8 | RF8 — Optimización | Ajusta completamente el sistema logrando interacciones rápidas y fluidas, optimizando toda la experiencia del usuario. | 5 |
| 9 | RF9 — Presentación | Presenta en video todas las funcionalidades y procesos detalladamente, de forma profesional, con una calidad audiovisual excelente. | 10 |
| 10 | RF10 — Entrega | Organiza todos los elementos requeridos y documenta exhaustivamente el código, entregando un APK funcional en el formato especificado. | 5 |
| | **Total** | | **100** |

---

## 5. Trazabilidad RF → código → pruebas

| RF | Código principal | Pruebas que lo verifican |
|---|---|---|
| RF1 | `utilidades/Seguridad.kt`, `datos/autenticacion/*`, `ui/AccesoViewModel.kt`, `ui/PantallaAcceso.kt`, `app/LoginActivity.kt`, `app/BaseActivity.kt` | `SeguridadTest` (5), `UsuarioRepositorioLocalTest` (13), `AccesoViewModelTest` (14), `AccesoUiTest` (18) |
| RF2 | `datos/repositorio/PizzeriaRepositorio.kt`, `datos/reglas/Filtros.kt`, `ui/PantallaPedidos.kt`, `PantallaClientes.kt`, `PantallaRepartidores.kt` | `PizzeriaRepositorioTest` (33), `FiltrosYAlertasTest` (15), `PedidosUiTest` (23), `ClientesRepartidoresUiTest` (13), `ValidacionesTest` (12) |
| RF3 | `datos/modelo/Modelo.kt` (`EventoHistorial`), `ui/PantallaDetallePedido.kt`, `PantallaHistorial.kt`, `PantallaRepartidores.kt`, `datos/modelo/Compartir.kt`, `app/proveedor/PedidosProvider.kt`, `app/receptor/ConectividadReceiver.kt` | `DetallePortalHistorialUiTest` (17), `HistorialUiTest` (3), `PedidosProviderTest` (9), `ConectividadReceiverTest` (7), `CompartirTest` (4), `NavegacionIntentsTest` (12) |
| RF4 | `datos/reglas/MotorAlertas.kt`, `Promociones.kt`, `app/servicio/SeguimientoPedidosService.kt`, `app/notificaciones/Notificaciones.kt` | `FiltrosYAlertasTest`, `SeguimientoPedidosServiceTest` (11) |
| RF5 | `ui/Componentes.kt`, `Tema.kt`, `PantallaInicio.kt`, `PantallaPortalCliente.kt`, `app/*Activity.kt` | `AdaptabilidadUiTest` (15), `NavegacionIntentsTest`, `DetallePortalHistorialUiTest` (portal) |
| RF6 | `res/anim/fade_in.xml`, `fade_out.xml`, `ui/Componentes.kt`, `PantallaAcceso.kt`, `PantallaPedidos.kt`, `PantallaPortalCliente.kt` | `PedidosUiTest` (formulario con fade), `AccesoUiTest` (cambio de paso) |
| RF7 | `datos/autenticacion/Autenticacion.kt` (`ErrorAuth`), `ui/PizzeriaViewModel.kt` (`ejecutar`), validaciones en cada formulario | `PizzeriaViewModelTest` (18), `AccesoViewModelTest`, `ClientesRepartidoresUiTest`, `PedidosUiTest` |
| RF8 | `ui/Reloj.kt`, `remember(...)` en pantallas, `withContext` en `UsuarioRepositorioLocal` | Suite completa (reloj y despachador inyectables) |
| RF9 | `docs/guion_presentacion.md`, `docs/presentacion.html` | Pendiente de grabar por el estudiante |
| RF10 | `README.md`, `docs/`, KDoc, `EFT_App_Mobil_I.zip` | `ComponentesManifestTest` (11), `./gradlew test lintDebug assembleDebug` |

### Límites conocidos (honestidad técnica)

- Las cuentas y los datos viven **en memoria**: al cerrar la app se reinician (como en S2/S3). Una versión productiva usaría Room/SQLite y un backend con hash de contraseñas en servidor.
- El **código de recuperación** se entrega por notificación local porque no hay servidor de correo; en producción se enviaría por correo/SMS.
- Las notificaciones al cliente se entregan **en el mismo dispositivo** (sin FCM); con FCM llegarían al teléfono de cada cliente.
- La app se verificó con pruebas automatizadas (Robolectric/Compose); la prueba manual en emulador/dispositivo debe grabarse en el video.

---

## 6. Referencias técnicas

- Repositorio del proyecto: https://github.com/nicolasarielcc/EFT_App_Mobil_I

- Documentación de Android Developers: Jetpack Compose (animación, listas, estado), ViewModel, `StateFlow`, Notificaciones, Servicios en primer plano, Content Providers, Intents.
- OWASP: Password Storage Cheat Sheet, Authentication Cheat Sheet, ASVS V2 (autenticación).
- Guías del curso: Semanas 1–8 (resumidas en `docs/tecnicas.md`).
- Ejemplo del profesor: `euc-duoc/duoc-movil1-PMY2201` (`ejemplo-login-simple`).
- Entregas previas del estudiante: `S1_App_Mobil_I`, `S2_App_Mobil_I`, `S3_App_Mobil_I`.
