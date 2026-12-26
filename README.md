# Camstyling

Herramientas para Android que el sistema debería traer de fábrica, sin
anuncios, sin rastreo y sin gastar batería. La app **no tiene permiso de
internet**: Android le impide conectarse, así que no puede mandar nada a
ningún lado.

Android 10 o más nuevo. Pensada para teléfonos Motorola (Android casi puro).

## Módulos

### Tonos

- **Tonos del sistema**: llamada, notificación y alarma con cualquier
  archivo de audio. Los sonidos se copian a las carpetas de tonos del
  teléfono, así siguen sonando aunque borres el archivo original.
- **Sonidos por app**: WhatsApp, Telegram, Mensajes, Discord o cualquier
  otra, por toda la app, categoría, persona, grupo o palabra. Camstyling
  escucha las notificaciones y toca tu sonido; el sonido original de esa
  categoría se silencia una vez en Ajustes (la app abre esa pantalla).
  Así no depende de que la otra app respete nada al actualizarse.
- **Tonos por contacto**: un tono de llamada para cada contacto.

### Vibración

- **Patrones**: los de los teléfonos de antes (doble toque, latido, timbre
  clásico, SOS...) y los tuyos, con pulsos, duración, pausa, fuerza y
  repeticiones. Muchos teléfonos solo prenden y apagan el motor: ahí la
  fuerza no cambia nada, pero los tiempos sí (la app lo avisa).
- **Al ritmo de un sonido**: escucha un archivo de audio y arma una
  vibración que lo sigue, más fuerte donde suena más fuerte.
- **Por app**: cada app vibra con su patrón (la vibración original de esa
  app se apaga una vez en sus ajustes de notificación).
- **Llamadas**: vibra con su patrón mientras suena. El tono lo sigue
  tocando el sistema; para que no se mezclen, se apaga "Vibrar en
  llamadas" en Ajustes de sonido.

### Llamadas

- **Tono que sube**: empieza bajito y llega a tu volumen de siempre.
- **Decir quién llama**: con voz, sin internet; para todos, algunos
  contactos o solo en ciertos perfiles.

### Fondos (dentro de Temas)

- Todo lo del fondo se cambia al personalizar el tema (**Temas > Editar**).
- **Una imagen** o **una carpeta de fotos** que van cambiando solas, al azar
  o en orden, cada hora, cada varias horas o cada día.
- **Por hora**: una imagen o una carpeta para la mañana, otra para la tarde
  y otra para la noche, cada una desde la hora que elijas.
- Sin servicio prendido ni alarmas exactas: Android despierta a la app
  cuando toca, así que el cambio puede atrasarse un rato.

### Inicio (launcher)

- Páginas, dock, cajón con buscador, carpetas, widgets y atajos de apps.
- Deslizar hacia arriba: todas las apps. Hacia abajo: el panel de
  Camstyling o las notificaciones del sistema.
- Márgenes pensados para las pantallas curvas del Motorola edge 50 y 60.
- Los módulos de siempre siguen en la app "Camstyling" (y desde el inicio:
  mantener presionado un espacio vacío).

### Panel y temas

- Panel propio al deslizar desde arriba (el del sistema no se puede
  cambiar sin root): brillo, interruptores, música, batería, perfiles,
  volumen y notificaciones.
- Temas: un `tema.json` con colores, formas, letra, íconos y piezas del
  panel. Cómo hacer uno: [docs/temas.md](docs/temas.md).

### Apps ocultas

- No salen en el inicio, el cajón ni la búsqueda. Se ven, se abren y se
  ocultan o muestran solo en el módulo "Apps ocultas", con contraseña
  (se crea la primera vez; nunca se guarda tal cual ni va al respaldo).

### Perfiles

- **Por horario**: timbre, volúmenes, tonos y vibración de llamadas
  distintos según el día y la hora. Al terminar, todo vuelve a como
  estaba.
- **Horas de silencio**: "No molestar" con excepciones (personas, grupos,
  palabras o apps) que sí suenan, más las llamadas de favoritos.
- **Responder solo**: durante un perfil contesta una vez a cada chat
  elegido (nunca a grupos).
- **A mano**: desde la app, el mosaico de ajustes rápidos o el widget.
- **Al conectar** audífonos o el auto: un perfil y el volumen de la música.

### Avisos

- **Historial**: lo que llega queda guardado (solo en el teléfono), aunque
  lo descartes o la app lo borre.
- **Recordatorio**: lo importante vuelve a sonar mientras siga sin abrir.
- **Linterna**: destellos al llegar algo de quien elijas.
- **Posponer**: un chat o una app por 1 hora o hasta mañana.

### Adicionales

Detalles que no hacen falta, cada uno con su interruptor: la animación al
cargar (solo con el teléfono bloqueado) y atajos para colores, íconos y
letra (Android no deja cambiarlos desde una app sin root).

### Respaldo

Todos los ajustes a un archivo .zip, y de vuelta: también el inicio
(páginas, dock, carpetas, widgets), el tema elegido, los temas importados,
el panel y los íconos y nombres propios. No guarda cuáles apps están
ocultas ni su contraseña. Los respaldos .json de antes se pueden restaurar.

### Búsqueda y De un vistazo

- El buscador del cajón calcula, convierte unidades, abre ajustes del
  teléfono y busca contactos, todo sin internet.
- "De un vistazo" bajo la hora: la próxima alarma y el próximo evento del
  calendario (opcional).
- Puntos de notificación en los íconos, y el ícono y el nombre de cada app
  se pueden cambiar uno por uno.

### Modo seguro

Si el inicio se cae dos veces en dos minutos, abre un inicio mínimo sin tema
con todas las apps y botones para restablecer el tema o el diseño. Un tema
roto nunca deja la pantalla de inicio en negro.

Estado de cada uno: ver CHANGELOG.md.

## Permisos

"Teléfono" y "Contactos" se piden con un diálogo; para los demás la app abre la
pantalla de Ajustes donde se activa cada uno. Vibrar y poner el fondo
no necesitan permiso que preguntar, y Fondos tampoco pide permiso de
archivos: solo lee la carpeta que el usuario elige.

| Permiso | Para qué |
|---|---|
| Modificar ajustes del sistema | Cambiar el tono de llamada, de notificación y de alarma |
| Acceso a notificaciones | Ver qué notificación llegó y tocar el sonido o la vibración de su regla |
| Teléfono | Saber cuándo suena una llamada para vibrar con su patrón (no lee números) |
| Contactos | Ponerle un tono de llamada a cada contacto; decir el nombre de quien llama |
| Registro de llamadas | Saber el número de quien llama (Android no lo da sin él) |
| Acceso a No molestar | Perfiles: poner silencio y las horas de silencio |
| Accesibilidad (opcional) | Panel sobre cualquier app, "Atenuar más", captura y bloqueo. Solo dibuja; no lee las pantallas |
| Ver todas las apps | Inicio: mostrar todas las apps y sus widgets |
| Desinstalar apps | Inicio: el botón "Desinstalar" del menú de una app (Android pregunta) |
| Dispositivos cercanos | Perfiles: ver los aparatos Bluetooth y saber cuándo se conectan |

## Comandos

No hace falta Android Studio: basta con un JDK 21 y las herramientas de
línea de comandos del SDK de Android, con `JAVA_HOME` y `ANDROID_HOME`
apuntando a ellos.

| Comando | Qué hace |
|---|---|
| `.\gradlew.bat assembleDebug` | APK de prueba en `app/build/outputs/apk/debug/` (se instala aparte, como "com.camstagdev.camstyling.debug") |
| `.\gradlew.bat assembleRelease` | APK firmado en `app/build/outputs/apk/release/app-release.apk` |
| `.\scripts\publicar.ps1 parche` | Versión nueva (parche, menor o mayor): sube el número, cierra el CHANGELOG, compila, hace commit y etiqueta, sube a GitHub y crea la Release con el APK |

Después de `publicar.ps1`, Claude agrega el enlace de la versión (Release
y APK directo) arriba del documento "Camstyling - Descargas", en la
carpeta Camstyling de Google Drive (documento con id
`1SRdBVo-0BhgXBtEnPy0tqxOhTIqz6cBb-HVZQsebYO8`). El APK no se sube a
Drive: vive en la Release de GitHub.

## Firma

Android solo instala una actualización encima de la app si está firmada
con la **misma llave**. Si se pierde, hay que desinstalar (y se pierden los
ajustes de la app). La llave está solo en esta PC, fuera de git:

- `camstyling.jks`: la llave
- `keystore.properties`: sus contraseñas

**Guarda una copia de los dos archivos** en un lugar seguro fuera de esta PC.

## Dónde está cada cosa

```
app/src/main/java/com/camstagdev/camstyling/
  MainActivity.kt   arranque y navegación entre módulos
  ui/               tema y pantalla de inicio (lista de módulos)
  tonos/            módulo de tonos
  vibracion/        módulo de vibración: patrones, editor y "al ritmo de un sonido"
  avisos/           lo que despierta el sistema: notificaciones y llamadas entrantes
  sistema/          permisos y pantallas de Ajustes
scripts/            publicar.ps1
```
