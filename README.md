# EFT_App_Mobil_I — Gestión de una pizzería

Evaluación Final Transversal · Semana 9 · Desarrollo de Aplicaciones Móviles I (PMY2201)

**Autor:** Nicolás Ariel · Duoc UC · **Repositorio:** https://github.com/nicolasarielcc/EFT_App_Mobil_I

App Android nativa (**Kotlin, Jetpack Compose, Material 3, MVVM**) para que una pizzería gestione **pedidos, clientes y repartidores**, y para que sus **clientes consulten** sus pedidos. Integra lo trabajado en S1 (Kotlin), S2 (Android Studio, Gradle, animaciones) y S3 (arquitectura, Activities, Service, Content Provider, Receiver, Intents).

## Qué hace

| Para quién | Qué puede hacer |
|---|---|
| **Personal** | Iniciar sesión y recuperar su contraseña · crear, editar, avanzar de estado, cancelar y eliminar **pedidos** (tipo de pizza, tamaño, ingredientes, preferencias de entrega, plazo) · agregar, editar y eliminar **clientes** · **asignar pedidos a repartidores** y actualizar la entrega · ver el **historial** de actividades y escribir notas · filtrar, buscar y ordenar · exportar CSV y compartir pedidos · recibir alertas (atrasos, recordatorios). |
| **Cliente** | Iniciar sesión · ver **solo sus** pedidos con el estado y la cuenta regresiva en tiempo real · ver su historial · recibir **notificaciones** (en camino, próximo a llegar, llegó) y **promociones**. |

Un pedido recorre *En preparación → Listo para despacho → En camino → Entregado* (o *Cancelado*).

## Cuentas de demostración

| Rol | Correo | Contraseña |
|---|---|---|
| Personal | `admin@pizzeria.cl` | `Pizza2026!` |
| Cliente | `ana.perez@duoc.cl` | `Cliente2026` |
| Cliente | `luis.soto@duoc.cl` | `Cliente2026` |

La pantalla de acceso las muestra con **Ver cuentas de prueba**. Los datos viven en memoria y se reinician al cerrar la app.

## Capturas

Generadas renderizando la UI real con los gráficos nativos de Robolectric; `18_notificaciones_emulador.png` es una captura real de la app en un emulador Android 15 (API 35). Índice en [`docs/evidencias/`](docs/evidencias/).

| Acceso | Error genérico | Recuperación |
|:--:|:--:|:--:|
| ![Acceso](docs/evidencias/01_acceso.png) | ![Error](docs/evidencias/03_acceso_error_generico.png) | ![Recuperación](docs/evidencias/05_recuperacion_requisitos_clave.png) |

| Inicio (personal) | Pedidos | Formulario con validación |
|:--:|:--:|:--:|
| ![Inicio](docs/evidencias/06_inicio_personal.png) | ![Pedidos](docs/evidencias/07_pedidos_lista_y_filtros.png) | ![Formulario](docs/evidencias/08_pedidos_formulario_validacion.png) |

| Detalle e historial | Clientes | Repartidores |
|:--:|:--:|:--:|
| ![Detalle](docs/evidencias/09_detalle_pedido_historial_y_notas.png) | ![Clientes](docs/evidencias/10_clientes.png) | ![Repartidores](docs/evidencias/11_repartidores.png) |

| Portal del cliente | Avisos y promociones | Tablet |
|:--:|:--:|:--:|
| ![Portal](docs/evidencias/13_portal_cliente_pedidos.png) | ![Avisos](docs/evidencias/15_portal_cliente_avisos_y_promociones.png) | ![Tablet](docs/evidencias/16_tablet_pedidos_dos_columnas.png) |

## Cumplimiento de la pauta (100 puntos)

| # | Criterio (100%) | Pts | Dónde se cumple |
|---|---|:-:|---|
| 1 | Autenticación segura + recuperación | 10 | PBKDF2 + sal por usuario, comparación en tiempo constante, bloqueo a los 3 intentos (30 s), mensajes genéricos; recuperación con código de 6 dígitos de un solo uso, 10 min, 3 intentos, hash SHA-256. `datos/autenticacion`, `utilidades/Seguridad.kt`, `ui/AccesoViewModel.kt`, `LoginActivity`. |
| 2 | CRUD + listas y categorías | 15 | Pedidos, clientes, repartidores y notas. Chips por estado con conteo, filtro por repartidor y atrasados, búsqueda sin tildes, 6 órdenes de pedidos y 3 de clientes. `PantallaPedidos/Clientes/Repartidores`, `datos/reglas/Filtros.kt`. |
| 3 | Registro, seguimiento en tiempo real y filtros | 15 | Historial por pedido y global (filtro por tipo/texto), cuenta regresiva en vivo, `StateFlow` desde el repositorio, asignación a repartidores, CSV, Content Provider, enlace `pizzeria://pedido/{id}`, Receiver de Wi-Fi. |
| 4 | Notificaciones automáticas | 10 | `SeguimientoPedidosService` + `MotorAlertas`: en camino, entregado, **próximo a llegar**, atraso, recordatorio de preparación y promociones; una sola vez; por rol. |
| 5 | UI simple, efectiva e intuitiva | 10 | Material 3 claro/oscuro, tarjetas con color por estado, validación en vivo, adaptable (1 columna / 2 columnas ≥ 720 dp), portal del cliente con pestañas. |
| 6 | Efectos visuales | 10 | *Fade in/out* entre Activities (`res/anim`), de formularios, mensajes, pasos y pestañas; `animateItem()` en listas. Solo opacidad/posición. |
| 7 | Manejo de errores | 10 | `Result`/`ErrorAuth`, captura de excepciones inesperadas en el ViewModel, validación en tiempo real, confirmaciones, recursos ajenos "no disponibles". |
| 8 | Optimización | 5 | `key` en listas, `remember(claves)`, hash fuera del hilo principal, reloj de UI de 15 s, estado inmutable, una sola instancia del repositorio. |
| 9 | Video | 10 | Guion cronometrado (9:00) en [`docs/guion_presentacion.md`](docs/guion_presentacion.md) y 16 diapositivas en [`docs/presentacion.html`](docs/presentacion.html) que recorren los 10 criterios (tabla de cobertura en la diapositiva 15). **El video debe grabarse en Kaltura.** |
| 10 | Organización, documentación y APK | 5 | KDoc, este README, `docs/` (técnicas, guion, presentación y evidencias), APK y ZIP. |

## Requisitos y ejecución

- Android Studio Koala o superior, o JDK 17+ con el Android SDK (`compileSdk 35`).
- Dispositivo o emulador con Android 8.0 (API 26) o superior. Android 13+ pedirá el permiso de notificaciones al abrir la app.

```bash
./gradlew :app:assembleDebug     # APK en app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:installDebug      # instala en el emulador/dispositivo conectado
./gradlew test                   # pruebas de todos los módulos
./gradlew :app:lintDebug
```

Si Gradle no encuentra el SDK, cree `local.properties` con `sdk.dir=/ruta/al/Android/Sdk` (no se incluye en la entrega).

## Arquitectura

MVVM por capas en módulos Gradle:

```
EFT_App_Mobil_I/
├── app/          Activities (con guardia de acceso por rol), Service, Content Provider, Receiver, Application
├── ui/           Pantallas Compose, ViewModels (Acceso, Pizzeria), tema, componentes
├── datos/        Modelo, reglas (filtros, alertas, promociones), autenticación y repositorios (Kotlin/JVM puro)
├── utilidades/   Validaciones, seguridad (hash), formato (Kotlin/JVM puro)
└── docs/         tecnicas.md, guion, presentación (HTML y PDF), evidencias
```

- `PizzeriaApp` conserva **una sola instancia** del repositorio y de la sesión; Activities, Service, Provider y Receiver ven los mismos datos.
- `PizzeriaRepositorio.datos` es un `StateFlow<Instantanea>`: lo que cambia el Service, el Receiver u otra pantalla aparece sin recargar.
- Cada Activity hereda de `BaseActivity`: exige sesión y rol; sin sesión lleva al acceso y, tras ingresar, reanuda el destino original (incluido un enlace `pizzeria://`).
- La autorización se repite en el ViewModel (`PizzeriaViewModel` rechaza acciones del personal si el rol es CLIENTE) y en los datos expuestos.

## Notificaciones: cómo probarlas

1. Ingrese como personal; la app inicia el **Service en primer plano** (interruptor en el inicio).
2. En *Pedidos* pulse **Pasar a…** dos veces sobre un pedido (→ Listo → En camino): se publica "Tu pedido #N está en camino".
3. Cree un pedido con plazo de **1–2 minutos** y llévelo a *En camino*: en segundos llega "está por llegar". Un pedido en preparación más de 15 min o pasado de su plazo genera recordatorio/atraso para el personal.
4. Los avisos se entregan en este dispositivo a quien haya iniciado sesión (el cliente ve solo los suyos). Con `adb`: `adb shell pm grant com.nicolasariel.pizzeria android.permission.POST_NOTIFICATIONS`.

El código de recuperación de contraseña también llega como notificación privada (simula el correo).

## Pruebas

`./gradlew test`: **258 pruebas, 0 fallos** (+ 11 generadoras de capturas que solo corren con `CAPTURAS_DIR`) y `lintDebug` sin errores.

| Módulo | Pruebas | Qué verifican |
|---|:-:|---|
| utilidades | 22 | Validaciones, hash (sal, tiempo constante), formato, conectividad |
| datos | 65 | Autenticación (bloqueo, recuperación), repositorio (CRUD, estados, historial, alertas), filtros y orden, promociones |
| ui | 32 | `AccesoViewModel`, `PizzeriaViewModel` y su autorización por rol |
| app | 139 | UI real con Robolectric + Compose Test: acceso, pedidos, clientes, repartidores, detalle/notas, historial, portal del cliente, adaptabilidad (5 tamaños + tema oscuro), Service y notificaciones, Provider, Receiver, Intents, manifiesto |

Para regenerar las capturas: `CAPTURAS_DIR=$PWD/docs/evidencias ./gradlew :app:testDebugUnitTest --tests '*CapturasPantallasTest*'`.

## Límites conocidos y mejoras futuras

- **Datos y cuentas en memoria**: se reinician al cerrar. Mejora: Room/SQLite y un backend que guarde los hashes.
- **Sin servidor de correo ni FCM**: el código de recuperación y los avisos a clientes se entregan como notificaciones locales en el mismo dispositivo. Mejora: correo/SMS y Firebase Cloud Messaging.
- **Sin sesión persistente ni caducidad por inactividad.**
- **Verificación**: automatizada (Robolectric/Compose) y capturas renderizadas; además se instaló el APK en un emulador Android 15 (API 35) y se comprobó el acceso, la navegación y la notificación «Tu pedido #2 está en camino». No se probó en un dispositivo físico: conviene instalar el APK en uno antes de grabar el video.
- El APK es de *debug* (firmado con la clave de depuración); `release` no se minimizó (R8) para no entregar sin probarlo en dispositivo.
