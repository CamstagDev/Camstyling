# Cambios de Camstyling

Cada versión publicada tiene su sección. Lo que se va haciendo se anota
en "Sin publicar"; `scripts/publicar.ps1` la convierte en la sección de
la versión nueva.

## Sin publicar

- Fondos: todo lo del fondo de pantalla queda en el tema (Temas > Editar). El
  fondo fijo y la mañana, la tarde y la noche pueden ser una imagen o una
  carpeta de fotos que van cambiando (al azar o en orden, cada hora a cada
  día). Se quitó el menú Fondos aparte; lo que tenía configurado (carpeta y
  carpeta de noche) pasa solo al tema en uso.
- Panel: las notificaciones de música (YouTube Music, Spotify...) ya no se
  apartan con la X ni deslizándolas, y se olvidan las que hubieran quedado
  anotadas. Apartarlas podía hacer que el reproductor pausara la música unos
  segundos después de minimizarlo.
- Temas: en un tema con fondos por hora, "Poner su fondo de pantalla" pone el
  de la parte del día de ahora. Antes ponía el fondo fijo (claro) y de noche
  la hora y los nombres, que siguen el color de la noche, casi no se leían.
- Cajón con vidrio: los temas con un solo fondo de pantalla (sin fondos por
  hora) ahora ponen ese fondo desenfocado detrás del cajón; antes se veía el
  inicio por debajo. Sin ningún fondo, el color del cajón queda casi opaco.
- Panel: la X (o deslizar) también quita las notificaciones que la app dejó
  fijas, como el seguimiento de un pedido de Rappi que espera la calificación.
  Android no deja borrarlas desde otra app, así que se apartan y, si la app
  las vuelve a poner iguales, se apartan otra vez; si cambian (un pedido
  nuevo), se vuelven a ver. En "En curso" cada fila tiene su X.
- Panel: junto al nombre de cada app en Notificaciones, "Borrar las N" borra
  solo las de esa app (si tiene más de una que se pueda borrar).
- Panel: las notificaciones fijas (un pedido de Rappi, un viaje) que se ven en
  el mini ya no desaparecen en el panel completo cuando el tema no tiene la
  pieza "En curso": se agrega sola antes de las notificaciones.
- Vidrio ajustable (Temas > Efectos > Vidrio): cuánto esmerilado (0 a 100 %)
  y en qué partes (panel, tarjetas, cajón, dock, carpetas, fondo de los
  íconos), con un botón para restablecerlo. El cajón ahora se desenfoca suave
  (Android 12 o más) y su fondo cae justo sobre el de la pantalla.
- Temas: `colores.fondoIcono`, el color del fondo de los íconos del tema
  cuando no hay imagen. La guía tiene una tabla de qué se ve cuando al tema le
  falta cada imagen.
- Efecto vidrio (Temas > Efectos): con cualquier tema, el panel, sus
  tarjetas, el cajón, el dock y las carpetas quedan como vidrio esmerilado,
  con los colores base y los íconos del tema. En Android 12 o más, lo de
  atrás del panel se desenfoca; el cajón usa el fondo del tema desenfocado.
- El botón de inicio cierra también el panel que baja sobre todo.
- Temas: `iconos.fondoIcono`, una imagen que va detrás de los íconos de apps
  del tema (que así van sin fondo). Con el vidrio, en su lugar va un fondo
  esmerilado. Se pone en Temas > Editar > Imágenes.
- Temas: cada parte del día de los fondos por hora puede traer su color
  para la hora, la fecha y los nombres del inicio (claro en la noche, para
  que se lean sobre el fondo oscuro). El cajón no lo usa: sus nombres van
  siempre con `textoInicio`, sobre su propio fondo. Se elige en Temas > Editar > Fondos
  por hora.
- Los íconos de la barra de estado (hora, batería, señal) se ponen oscuros
  sobre fondos claros: en el cajón, en el inicio con letra oscura y en las
  pantallas de Camstyling con un tema claro. Antes eran siempre blancos y
  no se veían sobre el rosado.
- Panel aún más compacto: la batería (carga, porcentaje y temperatura) va
  en una franja baja; los botones bajan a 40 dp; la barra de brillo es más
  delgada y las dos de volumen (música y timbre) van lado a lado en una
  sola fila.
- Cajón: **Ocultar** (mantener presionada una app) la oculta al momento,
  sin pedir la contraseña ni abrir otra pantalla. La contraseña se sigue
  pidiendo para ver las ocultas y volver a mostrarlas, en Camstyling >
  Apps ocultas.
- Panel más compacto: los botones (Wi-Fi, Bluetooth, linterna...) bajan de
  56 a 44 dp y sus imágenes se achican, la barra de brillo es más delgada y
  el mini ocupa menos. Así caben las notificaciones sin desplazar. El alto
  de los botones se puede cambiar en Temas > Editar > Panel
  (`panel.altoBotones`).
- Temas: un tema ahora controla todo el inicio y el panel, y todo va en su
  .zip:
  - **Fondos por hora**: una imagen para la mañana, otra para la tarde y
    otra para la noche, cada una desde la hora que elijas. Android la
    cambia a esa hora sin nada prendido. Se editan en Temas > Editar >
    Fondos por hora.
  - **Fondos dentro de Temas**: la sección Fondos ya no está suelta en la
    lista; se abre desde Temas > Fondo de pantalla. Si el tema en uso trae
    fondos por hora, el cambio con fotos de una carpeta queda en pausa.
  - **Letras**: una para los títulos y otra para la hora, además de la de
    siempre, y el grosor de la hora.
  - **Animaciones**: cómo entra el panel (deslizar, con rebote, aparecer o
    crecer) y qué hacen sus botones al tocarlos (hundirse, rebotar o
    destellar).
  - **Íconos de estado**: batería baja, media, alta y cargando; Wi-Fi y
    datos según la señal; y una imagen para cada botón prendido y otra
    apagado.
  - **Reloj y fecha**: formatos, colores, tamaños y mayúsculas, en el inicio
    y en el panel.
  - **Íconos de las apps** dentro del tema ("Copiar mis íconos al tema"
    guarda los que pusiste a mano). Al exportar ya no viajan las imágenes
    que el editor reemplazó.
- Panel: ya salen **todas las notificaciones**. Las apps que publican un
  aviso solo como "resumen de grupo" (Outlook lo hace con cada correo)
  quedaban fuera del panel aunque se vieran en la barra y en la pantalla
  de bloqueo. Ahora un resumen se esconde solo cuando su grupo ya tiene
  otra notificación a la vista. Esos avisos también cuentan para los
  puntos de los íconos, el historial, los tonos, la vibración, los
  recordatorios y la linterna.
- Panel: cada notificación muestra **sus botones** ("Responder", "Marcar
  como leído", "Silenciar"...). "Responder" abre un campo para escribir
  ahí mismo y mandar la respuesta sin abrir la app (WhatsApp, Telegram,
  Gmail y cualquier app que lo ofrezca). Tocar una notificación que la app
  marca para quitarse al abrirla ahora también la quita de la barra.
  Si se toca "Responder" en el mini, el panel se abre completo para que el
  campo y el teclado quepan.
- Panel: "y N más" debajo de las notificaciones de una app ahora se toca
  para ver todas. Las notificaciones sin título ni texto muestran el
  nombre de la app en vez de una fila en blanco, y el mini ya no queda
  corrido cuando cambia su alto. Con una respuesta a medio escribir,
  Atrás cierra primero el campo; al cerrar el panel la respuesta se
  descarta y el teclado no vuelve a salir solo.
- Panel: al instalar de cero ya no quedan dos franjas invisibles arriba
  para abrir el panel, y el primer deslizamiento cuenta todo lo que bajó
  el dedo (antes a veces no lo abría).

- Panel: las imágenes propias de los botones (`iconosInterruptores` del
  tema) se ven más grandes, al 80 % del botón en vez del 60 %, para que se
  noten sus detalles.
- Inicio: **más gestos**, cada uno con la acción que elijas:
  - nuevos: dos dedos hacia abajo y dos dedos hacia arriba,
  - acciones nuevas: abrir una app que tú eliges, y prender o apagar la
    linterna.

  Están en los ajustes del inicio, en Gestos.
- Inicio: las **acciones rápidas** de cada app (las de Android, como
  "Nuevo mensaje" o "Selfie") salen arriba del menú al mantenerla
  presionada, con su ícono. Primero van las fijas de la app y después las
  que cambian, hasta 6.
- Temas: **Exportar el actual (.zip)** guarda el tema en uso con sus
  imágenes y letras, para importarlo en otro teléfono o compartirlo.
- Temas: **editor de temas**. "Personalizar" hace una copia "(custom)" de
  cualquier tema, y en ella se cambia pieza por pieza:
  - cada imagen: fondo de pantalla, calcomanía, dock, cajón, panel, adorno,
    carpetas y el ícono de cada botón,
  - cada color (con tono, intensidad, brillo y opacidad, o su código),
  - las esquinas, la forma de los íconos, la letra (o una .ttf propia) y su
    tamaño,
  - el reloj y el panel.

  Los cambios se guardan solos y se ven al momento si es el tema en uso.
- Camstyling: la pantalla principal se ordena por grupos: Inicio y estilo,
  Sonido y vibración, Avisos y extras, y Sistema. Lo de colores, íconos y
  letra del sistema pasó de Adicionales a Temas ("Estilo del sistema").
- **Permisos**: una pantalla nueva con todos los permisos que Camstyling
  puede usar. Muestra si están dados y qué partes de la app los necesitan, y
  tiene un botón para darlos o quitarlos. Para quitarlos abre su ajuste,
  porque Android no deja que una app se los quite sola.
- Panel: los botones van **por páginas**, como en Android: 8 por página
  (2 filas de 4) y se desliza a los lados para ver los demás, con puntos que
  dicen en qué página estás. Ya salen todos, también los que el tema no
  ponía. Botones nuevos: **NFC**, **Ahorro de batería**, **Compartir
  internet** y **Transmitir**. En **Temas > Botones del panel** (o con el
  lápiz debajo de los botones) se suben, bajan o esconden. Los temas eligen
  cuántas filas con `filas`.
- Panel: las notificaciones se **descartan deslizándolas** a un lado, como
  en Android (en el panel completo y en el mini). La fila sigue al dedo; si
  se suelta cerca vuelve a su lugar. Las fijas no se mueven y la X sigue ahí.
- Carpetas: **arrastrar para ordenar**. Dentro de una carpeta abierta, mantén
  una app y muévela: las demás se corren mientras arrastras. Llevarla fuera
  de la carpeta y soltarla la saca (al inicio, o de vuelta al cajón si es
  una carpeta del cajón). Vale en las carpetas del inicio, del dock y del
  cajón; mantener y soltar sin mover sigue abriendo el menú.
- Panel: **en curso**. Lo que está pasando en otras apps (un viaje de Uber,
  la navegación, una descarga, un temporizador) sale en el panel con su
  progreso, y tocarlo abre la app. El panel mini ahora también muestra lo
  que suena (YouTube, Spotify...) con sus botones y lo que está en curso,
  como la cortina de Android. Las notificaciones del panel se actualizan
  solas mientras está abierto. Los temas lo eligen con la pieza `encurso` y
  `mini.enCurso`.
- Panel: la zona del gesto fuera del inicio viene por defecto en **todo el
  ancho** (antes, mitad izquierda). Quien la tenía en mitad izquierda pasa a
  todo el ancho una vez; se puede volver a elegir en Temas.
- Temas: **más imágenes propias**. Un tema ahora puede traer:
  - una calcomanía junto al reloj (arriba, abajo o a un lado),
  - el fondo del dock, el fondo del cajón y el fondo de las carpetas,
  - un adorno arriba del panel,
  - un ícono propio para cada botón del panel,
  - un fondo de pantalla, que se pone con el botón "Poner su fondo de
    pantalla" en Temas.

  Las imágenes grandes se leen achicadas para no gastar memoria. Está todo
  en docs/temas.md, con los tamaños recomendados.
- Panel: **panel mini**, como en Android. Deslizar un poco desde arriba lo
  deja a media pantalla con una fila de hasta 6 botones, el brillo y las
  últimas notificaciones; seguir bajando (o deslizar otra vez) lo abre
  completo, y la tarjeta crece con el dedo. Al soltar se queda en la parada
  más cercana (cerrado, mini o completo) según dónde quedó y qué tan rápido
  iba. Vale en el inicio y sobre otras apps. En **Temas** se puede apagar y
  elegir sus botones; los temas lo cambian con `panel.mini` (ver
  docs/temas.md).
- Inicio: las apps y el dock ya no quedan en blanco al abrirlo en frío (si
  se dibujaba antes de cargar la lista de apps, no volvía a dibujarse).
- Panel: **sigue el dedo** al bajarlo, como la cortina de Android, en el
  inicio y sobre otras apps. Al soltar termina de abrirse o de cerrarse
  según cuánto bajó y qué tan rápido. Se cierra igual, arrastrándolo hacia
  arriba desde la manija, desde lo oscuro de abajo o desde el contenido
  cuando ya no se desplaza más. Antes bajaba entero de golpe.
- Arreglos de la prueba en el teléfono:
  - "Usar como inicio" ya abre el diálogo de Android (se cerraba al
    instante). Si Android no lo muestra, abre Ajustes > App de inicio.
  - Los puntos de notificación ya no cuentan de más: apps como Instagram
    ponen el total en cada notificación y se sumaban.
  - Las carpetas muestran sus cuatro íconos en cualquier tamaño (en el dock
    salían dos), y en una carpeta abierta los íconos quedan centrados.
  - La hora queda centrada, igual que "De un vistazo".
  - Deslizar hacia abajo con el cajón abierto ya no abre el panel encima.
  - Los temas .zip hechos en Windows se importan (rutas con "\", nombres
    con tildes y tema.json guardado con el Bloc de notas).
- Temas: la letra del tema ("serif", "mono" o un archivo) se lee mejor:
  acepta "sans-serif", "monospace", mayúsculas y la forma corta
  `"letra": "serif"`. El reloj y "De un vistazo" cambian de letra al volver
  a importar un tema que ya estaba en uso. Cada tema muestra en Temas una
  muestra con su letra y dice si su archivo de letra no se pudo usar.
- Inicio: si se cae dos veces seguidas, abre el modo seguro directo; antes
  Android preguntaba qué inicio usar y el modo seguro solo salía si se
  elegía Camstyling. Un fallo mientras el inicio se abre también cuenta.
- Inicio: **arrastrar y soltar**. Mantén presionada una app o carpeta y
  muévela: sobre otra app hace una carpeta, sobre una carpeta entra, en el
  borde de otro ícono se pone antes o después, en un espacio vacío va al
  final de la página y en el dock, al dock. Llévala al borde de la pantalla
  para pasar de página (después de la última se crea una nueva). Si la
  sueltas sin moverla, sale su menú. Con el inicio bloqueado no se mueve.
- **Carpetas en el cajón de apps**, aparte de las del inicio: mantener
  presionada una app > "Meter en una carpeta del cajón". Van primero (por
  nombre) en los dos órdenes, y el buscador sigue encontrando las apps que
  están adentro. Una app va en una sola carpeta del cajón.
- Carpetas del inicio: **agregar o quitar varias apps a la vez** (casillas
  con buscador), meter una app en una carpeta **de cualquier página o del
  dock**, **ordenar** las apps de adentro ("Mover antes/después") y
  **carpetas en el dock**.
- Cada carpeta puede tener **su color y su ícono** (una imagen o un dibujo
  de un paquete de íconos). En los temas: colores `carpeta` y
  `carpetaAbierta`, y `formas.carpeta` (esquinas en porcentaje).
- Inicio: **búsqueda más útil**, toda sin internet. El buscador del cajón
  también calcula ("12*3+4", "15% de 80"), convierte unidades ("10 km a
  mi", "30 c a f", "2 gb a mb", "5 lb en kg"), abre ajustes del teléfono
  (Wi-Fi, batería, pantalla...) y busca contactos (si se prende y se da el
  permiso). Cada cosa se prende o apaga en los ajustes del inicio.
- Inicio: **De un vistazo** bajo la hora: la próxima alarma y, si quieres,
  el próximo evento del calendario de hoy o mañana (pide el permiso de
  calendario solo al prenderlo). Usa la letra y los colores del tema; se
  lee al volver al inicio, sin nada en segundo plano. Apagado por defecto.
- **Bienvenida** la primera vez: pide en orden usar Camstyling como inicio,
  el acceso a notificaciones, las notificaciones propias, el panel en
  Accesibilidad, No molestar, cambiar tonos y contactos. Cada paso se puede
  saltar y la guía se vuelve a abrir desde Camstyling > "Guía de inicio".
- Inicio: **puntos de notificación** en los íconos (y en las carpetas),
  con el número o solo el punto. Se prenden en los ajustes del inicio, usan
  el acceso a notificaciones que ya existe y respetan si una app tiene los
  puntos apagados en Android. Colores nuevos del tema: `punto` y
  `sobrePunto`.
- Inicio: **cambiar el ícono y el nombre de una sola app** (mantenerla
  presionada > "Cambiar ícono y nombre"): una imagen del teléfono o un
  dibujo de cualquier paquete de íconos instalado. Van al respaldo.
- Inicio: **modo seguro**. Si se cae dos veces en dos minutos (un tema
  roto, un diseño que no se puede dibujar), abre un inicio mínimo sin tema
  con todas las apps, "Restablecer tema", "Restablecer diseño" y "Volver al
  inicio normal", en vez de quedarse en negro.
- **Respaldo completo** en un .zip: además de los ajustes, el inicio
  (páginas, dock, carpetas, widgets, cuadrícula y gestos), el tema elegido,
  los temas importados, el panel y los íconos y nombres propios. Los
  widgets que ya no existen se quitan al restaurar. No guarda cuáles apps
  están ocultas ni su contraseña. Los .json de antes se siguen restaurando.
- **Apps ocultas** con contraseña: un módulo nuevo en Camstyling. Las apps
  ocultas no salen en el inicio, el dock, las carpetas, el cajón ni la
  búsqueda; solo se ven, se abren y se ocultan o muestran desde ese módulo.
  La primera vez pide crear una contraseña (se guarda solo su huella PBKDF2,
  fuera del respaldo). Se vuelve a cerrar al salir, espera 30 s tras 5
  intentos fallidos y no sale en capturas. "Olvidé la contraseña" pide el
  bloqueo del teléfono (PIN, patrón o huella) para poner otra; las apps
  siguen ocultas. Desde el cajón y los ajustes del inicio,
  "Ocultar…" lleva a ese módulo.
- Inicio: **ajustes a pantalla completa** (mantener presionado un espacio
  vacío), con todo lo típico de un launcher:
  - Cuadrícula de columnas x filas (3 a 8 x 3 a 9) con vista previa,
    columnas del cajón aparte y de 3 a 7 apps en el dock.
  - Tamaño de íconos y de nombres; nombres en el inicio y en el cajón por
    separado.
  - Margen a los costados, hora y fecha, puntos de páginas, fondo del dock,
    esconder la barra de estado y bloquear el inicio para no mover nada.
  - Gestos: deslizar hacia arriba, hacia abajo y doble toque (panel,
    cajón, buscar, notificaciones, ajustes rápidos, bloquear la pantalla o
    nada).
  - Cajón por nombre o por las más usadas, y teclado al abrirlo.
  - Agregar y quitar páginas.

- **Camstyling ahora también es una app de inicio (launcher):**
  - Páginas con apps, carpetas y widgets del sistema, sobre tu fondo de
    pantalla, con hora y fecha arriba.
  - Dock de hasta 5 apps (la primera vez se arma con teléfono, mensajes,
    navegador, cámara y galería).
  - Cajón con todas las apps al deslizar hacia arriba, con buscador (sin
    importar tildes) y apps escondidas.
  - Mantener presionada una app: sus atajos, mover, meter en carpeta, al
    dock, esconder, info y desinstalar. Funciona con el perfil de trabajo.
  - Mantener presionado un espacio vacío: widgets, fondo, columnas, tamaño
    de íconos, nombres y qué hace deslizar hacia abajo.
  - Pensado para el Motorola edge 50 y 60: nada queda en los bordes curvos
    ni choca con el gesto de "atrás", y respeta la cámara de la pantalla.
  - Se elige como inicio desde la tarjeta nueva en Camstyling.
- **Panel propio** al deslizar desde arriba (en el inicio y, con el servicio
  de accesibilidad, sobre cualquier app, en la mitad de arriba que elijas):
  hora, brillo con automático, interruptores, lo que está sonando con sus
  botones, batería (cómo carga, cuánto falta, temperatura), perfiles,
  volumen y notificaciones por app. Cosas nuevas: "Atenuar más" por debajo
  del brillo mínimo, captura, bloquear, otro fondo y pasar de perfil.
- Módulo nuevo **Temas**: colores, esquinas, letra, íconos (paquetes de
  íconos de Nova/ADW y forma), y qué lleva el panel y en qué orden.
  Importar temas desde un .zip, borrarlos y guardar una plantilla para
  hacer uno a mano (guía en docs/temas.md).

## 0.3.0 (2026-11-20)

- Tonos: **recortar una canción**. Se elige el pedazo (hasta 40 s), con
  entrada suave, se escucha y se guarda como tono de llamada o de
  notificación (WAV en la carpeta de tonos).
- Módulo nuevo **Llamadas**:
  - Tono que sube: la llamada empieza bajito y sube hasta tu volumen en 5
    a 30 segundos; al contestar o colgar vuelve a como estaba.
  - Decir quién llama: voz del teléfono, sin internet, para todos, para
    algunos contactos o solo durante ciertos perfiles. Pide "Registro de
    llamadas" (Android solo da el número con él) y "Contactos".
- Adicionales: **límite de carga**. Avisa con una notificación al llegar
  al 80, 85, 90 o 95 % mientras carga; solo mira el nivel mientras está
  conectado.
- Perfiles:
  - **Responder solo**: durante un perfil ("Manejando", "Dormido") contesta
    una vez a cada chat elegido con el botón "Responder" de la notificación.
    Nunca a grupos.
  - **Elegir a mano** un perfil, que manda hasta volver al horario. También
    con el mosaico "Perfil" de los ajustes rápidos y el widget "Perfil" de
    la pantalla de inicio (cada toque pasa al siguiente).
  - **Al conectar** unos audífonos Bluetooth, el auto o audífonos con
    cable: pone un perfil hasta desconectarlos y el volumen de la música.
    Pide "Dispositivos cercanos" para ver los aparatos Bluetooth.
- Avisos: **posponer** un chat o una app 1 hora o hasta mañana (8:00),
  desde la barra o el historial. Android la vuelve a mostrar a esa hora.

## 0.2.1 (2026-11-07)

- Inicio más simple: cada módulo muestra solo su ícono y su título. La
  descripción ahora aparece arriba de la pantalla de cada módulo.

## 0.2.0 (2026-10-31)

- Módulo nuevo **Vibración**:
  - 10 patrones predeterminados (toque corto, doble, triple, latido, largo,
    timbre clásico, ráfaga, ola, tic-tac y SOS), cada uno con su dibujo y
    un botón para probarlo.
  - Patrones propios con un editor: pulsos, duración, pausa, fuerza, forma
    (pareja, sube o baja) y repeticiones.
  - "Desde un sonido": arma una vibración que sigue el ritmo de un archivo
    de audio (por ejemplo, tu tono de llamada).
  - Vibración por app: el servicio de notificaciones vibra con el patrón de
    cada app. Respeta modo silencio, "No molestar" y canales silenciosos.
  - Vibración de llamadas: mientras suena el teléfono vibra con su patrón y
    para al contestar o colgar. Pide el permiso "Teléfono".
  - Avisa si el motor del teléfono no cambia la fuerza (solo prende y apaga).
- Tonos: **sonidos por app**. Reglas con su propio sonido (de la lista del
  teléfono o de un archivo) para toda una app, una categoría (mensajes,
  grupos...), una persona o grupo, o los mensajes con una palabra. Si
  coinciden varias, gana la más precisa. El servicio de notificaciones lo
  toca con el volumen de notificaciones (corta a los 10 s); en modo
  vibración solo vibra y respeta "No molestar" y canales silenciosos. Las
  categorías y los chats se ofrecen a medida que llegan notificaciones. El
  sonido original se apaga una vez en los ajustes de esa app o categoría
  (la tarjeta abre esa pantalla) y avisa si sigue prendido.
- Tonos: en "¿Cuándo suena tu tono?" se ven las cuatro opciones con el
  teléfono acostado (van de a dos por renglón); antes "Una palabra"
  quedaba cortada abajo.
- Tonos: **tonos por contacto**. Un tono de llamada para cada contacto,
  guardado en el mismo contacto (lo toca la app de Teléfono). Pide el
  permiso "Contactos".
- Tonos: ya se pueden cambiar los tonos del sistema (llamada, notificación
  y alarma), desde la lista del teléfono o desde cualquier archivo de audio,
  que se copia a la carpeta de tonos.

- Módulo nuevo **Fondos**:
  - Poner una imagen de fondo en inicio, en bloqueo o en las dos.
  - Cambio automático con las imágenes de una carpeta, al azar o en orden,
    cada 1, 3, 6 o 12 horas o cada día.
  - Fondo de noche: otra carpeta (o una sola imagen) entre dos horas, por
    ejemplo de 20:00 a 07:00.
  - Sin gastar batería: nada corre todo el tiempo; Android despierta a la
    app más o menos cuando toca. Las fotos se leen achicadas a la pantalla.
  - No pide permiso de archivos: solo puede leer la carpeta que elijas.

- Módulo nuevo **Perfiles**:
  - Perfiles por días y horas (trabajo, noche, fin de semana...) que
    cambian el timbre (sonido, vibrar, silencio), el volumen de llamada y
    de notificaciones, los tonos y la vibración de llamadas. Al terminar,
    el teléfono vuelve a como estaba.
  - Horas de silencio: pone "No molestar" y solo suenan las alarmas, las
    llamadas de favoritos y las excepciones elegidas (personas, grupos,
    palabras o apps enteras), que Camstyling toca como alarma.
  - Sin gastar batería: una alarma inexacta por cada horario, que se
    vuelve a armar al prender el teléfono. Pide "Acceso a No molestar".

- Módulo nuevo **Avisos**:
  - Historial de notificaciones (apagado de entrada): guarda título y
    texto aunque las descartes o la app las borre (mensajes eliminados de
    WhatsApp). Se busca y se borra solo después de 1, 3, 7 o 30 días.
    Queda solo en el teléfono.
  - Recordatorio: lo elegido (apps, personas, grupos o palabras) vuelve a
    sonar y vibrar cada 5 a 30 minutos mientras siga sin abrir, hasta un
    máximo de veces.
  - Linterna: tres destellos cuando llega algo elegido, si quieres solo con
    la pantalla apagada. No pide permiso de cámara.

- Módulo nuevo **Adicionales** (cada cosa apagada de entrada):
  - Animación al cargar: con el teléfono bloqueado, al conectar el
    cargador sale una batería animada con el porcentaje por 5 segundos
    ("Desconectado" al sacarlo). Nunca tapa lo que estás usando.
  - Colores, íconos y letra: qué se puede cambiar sin root y atajos a esos
    ajustes del teléfono.
- **Respaldo** en la pantalla de inicio: guarda todos los ajustes en un
  archivo y los restaura.

## 0.1.0 (2026-10-29)

- Primera versión: la base de la app. Pantalla de inicio con los módulos
  y el módulo Tonos con sus dos permisos ("Cambiar tonos del sistema" y
  "Acceso a notificaciones"), cada uno con un botón que abre su pantalla
  de Ajustes. El servicio que escucha las notificaciones ya se conecta,
  pero todavía no toca sonidos.
- Sin permiso de internet.
