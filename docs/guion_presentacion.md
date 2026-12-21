# Guion de presentación — EFT Pizzería

**Autor:** Nicolás Ariel · Desarrollo de Aplicaciones Móviles I (PMY2201)
**Duración:** 9:00 de narración sobre 16 diapositivas (máximo permitido: 10:00, quedan 1:00 de margen). Se graba en **Kaltura**.
**Diapositivas:** `docs/presentacion.html` (←/→ avanzan, **N** muestra estas notas, **F** pantalla completa, imprimir → PDF).

## Antes de grabar

- Resolución 1920×1080, micrófono probado, notificaciones del escritorio silenciadas y pestañas ajenas cerradas.
- Abrir `presentacion.html` a pantalla completa. Tener la app instalada (`PizzeriaEFT-debug.apk`) en un emulador/dispositivo solo si se van a usar los **cues de demostración** (opcionales).
- Hablar a ~140 palabras por minuto: cada texto de abajo está medido para su tiempo.

## Guion por diapositiva

| # | Tiempo | Diapositiva | Criterio de la pauta |
|---|---|---|---|
| 1 | 0:00–0:15 | Pizzería: gestión de pedidos, clientes y entregas | Presentación |
| 2 | 0:15–0:40 | El problema y cómo se resolvió | Contexto |
| 3 | 0:40–1:15 | Arquitectura MVVM por módulos | Patrones de arquitectura · base de todos los criterios |
| 4 | 1:15–2:05 | 1 · Autenticación y recuperación de contraseña | Criterio 1 · 10 pts |
| 5 | 2:05–2:50 | 2 · Gestión de entidades: CRUD, listas y categorías | Criterio 2 · 15 pts |
| 6 | 2:50–3:25 | 2 · Pedido: datos completos y validación en vivo | Criterios 2 y 7 |
| 7 | 3:25–4:05 | 3 · Registro de eventos e historial | Criterio 3 · 15 pts |
| 8 | 4:05–4:45 | 3 · Seguimiento en tiempo real y portal del cliente | Criterio 3 · 15 pts |
| 9 | 4:45–5:35 | 4 · Notificaciones automáticas | Criterio 4 · 10 pts |
| 10 | 5:35–6:10 | 5 · Interfaz simple, efectiva e intuitiva | Criterio 5 · 10 pts |
| 11 | 6:10–6:45 | 6 · Efectos visuales y animaciones | Criterio 6 · 10 pts |
| 12 | 6:45–7:25 | 7 · Manejo de errores y excepciones | Criterio 7 · 10 pts |
| 13 | 7:25–7:50 | 8 · Optimización y calidad | Criterio 8 · 5 pts |
| 14 | 7:50–8:15 | 10 · Entrega, organización y documentación | Criterio 10 · 5 pts |
| 15 | 8:15–8:40 | Cobertura de la pauta: 100 puntos | Resumen |
| 16 | 8:40–9:00 | Límites y mejoras | Cierre |

### 1. Pizzería: gestión de pedidos, clientes y entregas (0:00–0:15)

> Soy Nicolás Ariel y esta es mi EFT: una app Android nativa para una pizzería, hecha en Kotlin, Jetpack Compose y MVVM. Voy a recorrer, uno por uno, los criterios de la pauta.

### 2. El problema y cómo se resolvió (0:15–0:40)

> La pizzería quiere digitalizar su operación diaria. Hay dos tipos de usuario: el personal, que inicia sesión y gestiona pedidos, clientes y repartidores; y el cliente, que consulta sus pedidos, su historial y las promociones. Entremedio, el sistema avisa solo. Esta tabla une cada requerimiento del enunciado con la pantalla que lo resuelve.

### 3. Arquitectura MVVM por módulos (0:40–1:15)

> La app está dividida en cuatro módulos Gradle. Datos y utilidades son Kotlin puro: modelo, reglas, autenticación y validaciones. Ui tiene las pantallas Compose y los ViewModels. App reúne las Activities, el Service, el Provider y el Receiver. El repositorio publica un StateFlow y existe una sola instancia, así que cuando algo cambia, incluso si lo cambia el Service, todas las pantallas se actualizan solas. Eso es MVVM, apoyado en when, colecciones y tipos sellados de Kotlin.

### 4. 1 · Autenticación y recuperación de contraseña (1:15–2:05)

> Primer criterio: autenticación. Las contraseñas no se guardan: se guarda un hash PBKDF2 con sal por usuario. Si el correo o la clave fallan, el mensaje es siempre el mismo, para no revelar qué cuentas existen, y tras tres intentos hay un bloqueo de treinta segundos. Para recuperar la contraseña, la app genera un código de seis dígitos, de un solo uso, que vence en diez minutos y admite tres intentos. Luego se define la clave nueva y los requisitos se van marcando en vivo. Además hay dos roles, personal y cliente, y cada pantalla verifica el rol.

*Cue opcional en la app:* Clave incorrecta → mensaje genérico; ¿Olvidaste tu contraseña? → código → clave nueva; ingresar con admin@pizzeria.cl.

### 5. 2 · Gestión de entidades: CRUD, listas y categorías (2:05–2:50)

> Segundo criterio: gestión de entidades, con crear, leer, actualizar y eliminar. Hay clientes, con nombre, correo, teléfono, dirección y preferencias; pedidos; y repartidores. Para organizar la información hay categorías: chips por estado con su conteo, filtro por repartidor, solo atrasados, y una búsqueda que ignora las tildes. Los pedidos se ordenan de seis maneras y los clientes de tres. Eliminar siempre pide confirmación, y un cliente con pedidos activos no se puede eliminar.

*Cue opcional en la app:* Agregar y editar un cliente; filtrar por estado; buscar «nunoa»; ordenar por mayor total.

### 6. 2 · Pedido: datos completos y validación en vivo (2:50–3:25)

> Un pedido registra el cliente, el tipo de pizza, el tamaño, los ingredientes extra, la cantidad, la dirección, las preferencias de entrega y el plazo en minutos. El total estimado se calcula al instante. Cada campo se valida mientras se escribe, como esta dirección demasiado corta, y el botón Registrar queda deshabilitado hasta que todo esté correcto.

*Cue opcional en la app:* Nuevo pedido con una dirección inválida, corregirla y registrar (plazo de 2 minutos).

### 7. 3 · Registro de eventos e historial (3:25–4:05)

> Tercer criterio: registro y seguimiento. Cada acción deja un evento en el historial: pedido creado, editado, cambio de estado, repartidor asignado, notas, notificaciones. Se ve el historial de cada pedido, y las notas del personal se pueden crear, editar y eliminar. El historial global se puede buscar y filtrar por tipo de evento.

*Cue opcional en la app:* Abrir Detalle, agregar y editar una nota; abrir Historial y filtrar por tipo.

### 8. 3 · Seguimiento en tiempo real y portal del cliente (4:05–4:45)

> El seguimiento es en tiempo real. En Repartidores se asigna cada pedido y se marca la disponibilidad. El pedido avanza de En preparación a Listo, En camino y Entregado, con cuenta regresiva hasta la entrega comprometida. El cliente entra a su portal y ve solo sus pedidos, con el estado actualizado, su historial y sus avisos. Como complementos, hay exportación a CSV, un enlace pizzeria:// para compartir un pedido, un Content Provider y un Receiver de Wi-Fi.

*Cue opcional en la app:* Asignar un repartidor, pasar a En camino y entrar como luis.soto@duoc.cl.

### 9. 4 · Notificaciones automáticas (4:45–5:35)

> Cuarto criterio: notificaciones automáticas. Un Service en primer plano evalúa las reglas cada diez segundos. Para el cliente: en camino, próximo a llegar cuando faltan cinco minutos o menos, llegó, y promociones. Para el personal: atraso, y un recordatorio si un pedido lleva más de quince minutos en preparación. Cada alerta se emite una sola vez, y cada cliente recibe solo las suyas. Esta captura es de la app real, corriendo en un emulador Android 15: al pasar el pedido a En camino llegó el aviso, junto con la promoción y la sincronización Wi-Fi.

*Cue opcional en la app:* Bajar la barra de notificaciones al pasar un pedido a En camino; esperar «está por llegar».

### 10. 5 · Interfaz simple, efectiva e intuitiva (5:35–6:10)

> Quinto criterio: interfaz. Uso componentes básicos, como botones, textos, imagen y formularios, con Material 3, en tema claro y oscuro. Los layouts se combinan: Column, Row, Box, FlowRow, LazyColumn y grilla. Las tarjetas llevan color según el estado del pedido, y en una tablet la pantalla de pedidos pasa a dos columnas.

*Cue opcional en la app:* Recorrer inicio → menú → pedidos; mostrar tema oscuro o rotar el dispositivo.

### 11. 6 · Efectos visuales y animaciones (6:10–6:45)

> Sexto criterio: efectos visuales. Hay fade in y fade out entre pantallas, con animaciones XML de trescientos milisegundos, y dentro de cada pantalla con AnimatedVisibility y AnimatedContent: al abrir, en los pasos del acceso, en los mensajes de error y en las pestañas. Las tarjetas que aparecen, desaparecen o cambian de lugar usan animateItem. Solo animo opacidad y posición, entre ciento cincuenta y quinientos milisegundos, sin animaciones infinitas, así que no afectan el rendimiento.

*Cue opcional en la app:* Navegar entre pantallas, abrir y cerrar el formulario, cambiar de pestaña en el portal, eliminar una tarjeta.

### 12. 7 · Manejo de errores y excepciones (6:45–7:25)

> Séptimo criterio: manejo de errores. Los errores esperados son valores, no caídas: Result y errores de autenticación tipados. La validación en vivo explica qué corregir. Estos son los casos: clave incorrecta, bloqueo, dirección corta, cantidad fuera de rango, correo repetido, cliente con pedidos activos, sin repartidores y código vencido. Y si ocurre algo inesperado, el ViewModel captura la excepción y muestra un mensaje: la app no se cierra.

*Cue opcional en la app:* Cantidad 0, dirección corta, eliminar un cliente con pedido activo.

### 13. 8 · Optimización y calidad (7:25–7:50)

> Octavo criterio: optimización. Las listas usan key, las derivaciones usan remember, el hash se calcula fuera del hilo principal, el reloj de la interfaz late cada quince segundos y no por cuadro, y las alertas no se repiten. Lo respaldan doscientas cincuenta y ocho pruebas automatizadas, sin fallos.

### 14. 10 · Entrega, organización y documentación (7:50–8:15)

> Décimo criterio: la entrega. Un ZIP con el código fuente y el APK, un README, y una carpeta docs con el documento de técnicas, este guion, las diapositivas y los pantallazos. El código está documentado con KDoc y se compila con gradlew assembleDebug. El APK lo instalé y probé en un emulador Android 15.

### 15. Cobertura de la pauta: 100 puntos (8:15–8:40)

> Para cerrar, esta tabla une cada criterio de la pauta con la diapositiva donde se demuestra. Los cien puntos están cubiertos, y el noveno criterio, esta presentación, explica cada proceso con evidencia real de la aplicación.

### 16. Límites y mejoras (8:40–9:00)

> Como límites: los datos viven en memoria y los avisos son locales. Lo siguiente sería Room, un backend y Firebase Cloud Messaging. Muchas gracias; quedo atento a sus preguntas.

## Cobertura de las instrucciones (Paso 9)

| Debe mostrarse | Dónde |
|---|---|
| Inicio de sesión exitoso y fallido; restablecer contraseña | Diap. 4 |
| Gestión de una entidad: agregar, actualizar, eliminar, listar; filtrado y búsqueda | Diap. 5 y 6 |
| Registro de un pedido; historial; actualizar o eliminar un registro | Diap. 6 y 7 |
| Notificaciones automáticas por evento (entrega próxima) y cómo se generan | Diap. 9 |
| Recorrido por la interfaz y facilidad de uso | Diap. 10 (y 8) |
| Animaciones de aparición y desaparición, sin afectar el rendimiento | Diap. 11 |
| Manejo de errores con ejemplos y cómo se guía al usuario | Diap. 12 |

## Si quieres mostrar la app en vivo

Las diapositivas ya llevan evidencia real, así que la narración dura 9:00. Si prefieres intercalar la app, usa los *cues opcionales* de arriba y **recorta** la narración de esa diapositiva para no superar los 10:00 (por ejemplo, 15 s de app a cambio de 15 s de texto). Cuentas: `admin@pizzeria.cl` / `Pizza2026!` · `luis.soto@duoc.cl` / `Cliente2026`.

## Frases de apoyo

- "Esto cumple el criterio de… porque…": conectar lo mostrado con la pauta.
- "La contraseña no se guarda: se guarda un hash con sal; la comparación es en tiempo constante."
- "La lista se actualiza sola porque la pantalla observa el `StateFlow` del repositorio."
- "Un cliente no puede ver pedidos ajenos: se valida en la Activity, en el ViewModel y en los datos."

## Entrega (Paso 10)

Subir el video a Kaltura y entregar `EFT_App_Mobil_I.zip` (código fuente + APK) en la fecha acordada.
