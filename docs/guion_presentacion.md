# Guion de presentación — EFT Pizzería (video de 5 a 10 minutos)

**Autor:** Nicolás Ariel · Desarrollo de Aplicaciones Móviles I (PMY2201)
**Duración objetivo:** 9 min (el máximo permitido es 10). Se graba en **Kaltura**.

> Antes de grabar: instalar `PizzeriaEFT-debug.apk` en un emulador/dispositivo con Android 13+, aceptar el permiso de notificaciones, tener Android Studio abierto con el proyecto y `docs/presentacion.html` en otra pestaña. Grabar pantalla + voz. Un emulador con la barra de notificaciones visible ayuda en el punto 4.

## Cronograma

| Tiempo | Qué se muestra | Qué se dice | Pauta |
|---|---|---|---|
| 0:00–0:30 | Diapositiva 1–2 (portada y contexto) | "Soy Nicolás Ariel. Esta es la app de una pizzería en Kotlin, Compose y MVVM: el personal gestiona pedidos, clientes y repartidores y el cliente consulta sus pedidos." | 9 |
| 0:30–1:15 | Diapositiva 3 (arquitectura) y estructura de módulos en Android Studio | "Cuatro módulos: `app` con Activities, Service, Provider y Receiver; `ui` con Compose y ViewModels; `datos` y `utilidades` en Kotlin puro. El repositorio publica un `StateFlow` y una sola instancia se comparte en toda la app." | 8, 10 |
| 1:15–2:30 | **App – Acceso** | (1) Ingresar con clave incorrecta: *"Correo o contraseña incorrectos"*, igual para un correo inexistente (no revela qué cuentas existen). (2) Tres intentos fallidos: bloqueo de 30 s. (3) **¿Olvidaste tu contraseña?** → correo → llega la notificación con el código → contraseña nueva con requisitos en vivo → ingresar con la nueva. Explicar: PBKDF2 con sal, código de 6 dígitos de un solo uso, vence en 10 min. (4) Ingresar con `admin@pizzeria.cl`. | 1, 7 |
| 2:30–4:00 | **App – Gestión de entidades** | **Clientes:** agregar uno (mostrar validación del teléfono y el formato `+56 (9XX)…`), editarlo, intentar eliminar uno con pedido activo (mensaje) y eliminar uno sin pedidos (con confirmación). **Pedidos → Filtros:** chips por estado con conteo, buscar "nunoa" (sin tildes), ordenar por *Mayor total*, filtrar por repartidor. | 2 |
| 4:00–5:30 | **App – Evento: crear un pedido** | *Nuevo pedido*: elegir cliente, pizza, **tamaño**, **ingredientes**, cantidad, dirección con una validación fallida, **preferencias de entrega** y plazo (poner **2 minutos**). Mostrar el total estimado y registrar. Abrir **Detalle**: historial del pedido, **agregar una nota**, editarla y eliminarla. Editar el pedido (cambiar dirección) y ver el evento "Pedido editado". Abrir **Historial** global y filtrar por tipo. | 3 |
| 5:30–7:00 | **App – Entrega y notificaciones automáticas** | **Repartidores:** asignar el pedido nuevo a un repartidor; avanzar *Listo → En camino* y bajar la barra de notificaciones: **"Tu pedido #N está en camino"**. Esperar unos segundos: **"está por llegar"** (pedido próximo a ser entregado). Pasar a *Entregado* → "ha llegado". Explicar que el Service en primer plano evalúa las reglas cada 10 s (`MotorAlertas`): próxima entrega, atraso (personal), recordatorio de preparación (>15 min) y promociones; cada alerta se emite una sola vez. | 3, 4 |
| 7:00–8:00 | **App – Portal del cliente** y recorrido de la UI | Cerrar sesión (menú) e ingresar como `luis.soto@duoc.cl`: ve **solo sus pedidos**, el estado en vivo, su historial y las promociones. Mostrar tema oscuro y, si se puede, la rotación/tablet. Resaltar la disposición: tarjetas con color por estado, formularios, botones, logo, menú. | 5 |
| 8:00–8:40 | **Animaciones** | Mostrar el *fade in/out* entre pantallas, al abrir/cerrar el formulario, al cambiar de paso en el acceso, al mostrar errores y al filtrar/eliminar tarjetas. "Solo animan opacidad y posición: no afectan el rendimiento." | 6 |
| 8:40–9:30 | **Errores y cierre** | Recapitular ejemplos: cantidad 0, dirección corta, correo repetido, cliente con pedidos activos, sin repartidores disponibles, código vencido. "El ViewModel captura cualquier excepción inesperada: la app no se cierra." Mostrar `./gradlew test` (258 pruebas) y el APK generado. Cierre y límites (datos en memoria, notificaciones locales). | 7, 8, 10 |

## Puntos que no pueden faltar (checklist de las instrucciones, Paso 9)

- [ ] Inicio de sesión **exitoso** y **fallido**, y **restablecimiento** de contraseña.
- [ ] Una entidad: **agregar, actualizar, eliminar, listar**, y **filtrado/búsqueda**.
- [ ] **Registro de un pedido**, **historial** de actividades, y **actualizar/eliminar** un registro (notas, pedido).
- [ ] **Notificaciones automáticas** por eventos (fecha de entrega) y cómo se generan.
- [ ] **Recorrido por la UI** y facilidad de uso.
- [ ] **Animaciones** (aparición y desaparición).
- [ ] **Manejo de errores** con ejemplos prácticos y cómo se guía al usuario.

## Frases de apoyo (por si se bloquea)

- "Esto cumple el criterio de… porque…" — conectar siempre lo mostrado con la pauta.
- "La contraseña no se guarda: se guarda un hash con sal; la comparación es en tiempo constante."
- "La lista se actualiza sola porque la pantalla observa el `StateFlow` del repositorio."
- "Un cliente no puede ver pedidos ajenos: se valida en la Activity, en el ViewModel y en los datos."

## Entrega (Paso 10)

Subir el video a Kaltura y entregar `EFT_App_Mobil_I.zip` (código fuente + APK) en la fecha acordada.
