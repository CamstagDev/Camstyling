# Cómo hacer un tema de Camstyling

Un tema cambia cómo se ven **el inicio**, **el panel que baja desde arriba**
y **las pantallas de Camstyling**: colores, esquinas, letra, íconos, y qué
lleva el panel y en qué orden. No hace falta programar: es un archivo de
texto (`tema.json`) y, si quieres, imágenes y letras.

> Android no deja que una app cambie el panel de ajustes rápidos del sistema
> sin root. Por eso Camstyling tiene su propio panel (como Microsoft Launcher
> o Nova): es el que se cambia con los temas.

## Empezar

1. En Camstyling: **Temas > Guardar plantilla**. Se guarda `mi-tema.zip`.
2. Descomprímelo. Queda una carpeta así:

   ```
   mi-tema/
     tema.json      <- lo único obligatorio
     imagenes/      <- fondos del panel (png, jpg, webp)
     letras/        <- letras (.ttf u .otf)
     LEEME.md       <- esta guía
   ```

3. Edita `tema.json` (cambia `id` y `nombre` primero).
4. Vuelve a comprimir la carpeta (o su contenido) en un `.zip`.
5. En Camstyling: **Temas > Importar (.zip)** y **Usar**.

Si importas otra vez un tema con el mismo `id`, reemplaza al anterior: así
se prueban los cambios rápido. Todo lo que no pongas queda como en el tema
de la app, así que un tema puede traer solo los colores.

## tema.json

```json
{
  "formato": 1,
  "id": "mi-tema",
  "nombre": "Mi tema",
  "autor": "Yo",
  "descripcion": "Una línea que sale en la lista de temas.",
  "colores": { ... },
  "formas": { ... },
  "letra": { ... },
  "panel": { ... },
  "inicio": { ... },
  "iconos": { ... }
}
```

- `id`: solo letras, números, `-` y `_`. No puede ser `camstyling`.
- `formato`: deja `1`.

### colores

Cada color va como `"#RRGGBB"` o, con transparencia, `"#AARRGGBB"`
(`AA` = `00` transparente ... `FF` sólido).

| Clave | Dónde se ve |
|---|---|
| `acento` | Botones, íconos destacados, enlaces |
| `sobreAcento` | Texto sobre el acento |
| `fondo` | Fondo de las pantallas de Camstyling |
| `texto` / `textoSuave` | Texto principal / secundario |
| `tarjeta` / `tarjetaAlta` | Tarjetas (panel y pantallas) / filas dentro de ellas |
| `error` | Avisos de error |
| `fondoPanel` | Fondo del panel (usa transparencia para ver detrás) |
| `encendido` / `sobreEncendido` | Interruptor prendido y barras llenas / su ícono |
| `apagado` / `sobreApagado` | Interruptor apagado y barras vacías / su ícono |
| `textoInicio` | Hora, fecha y nombres de las apps del inicio |
| `dock` | Fondo del dock |
| `cajon` | Fondo del cajón de apps |
| `punto` | Punto de notificación de los íconos |
| `sobrePunto` | Número dentro del punto |
| `carpeta` | Fondo del ícono de las carpetas (cada carpeta puede tener su propio color) |
| `carpetaAbierta` | Fondo de una carpeta abierta (si no está, el de `tarjeta`) |

### formas

Redondeo de las esquinas en dp (`0` = cuadrado, hasta `60`):
`panel`, `tarjeta`, `interruptor`, `barra` (brillo, volumen, batería), `dock`.
Además, `carpeta`: las esquinas del ícono de las carpetas en **porcentaje**
del lado (0 = cuadrado, 50 = círculo; por defecto 33).

### letra

- `familia`: `"sans"`, `"serif"`, `"mono"` o un archivo del tema, por ejemplo
  `"letras/mi-letra.ttf"`. También sirven `"sans-serif"` y `"monospace"`, y
  da igual si van con mayúsculas. Se puede escribir corto: `"letra": "serif"`.
- En Temas, cada tema muestra una muestra con su letra y su nombre ("Letra:
  Serif"). Si el archivo no se encuentra o no se puede leer, lo dice y se usa
  Sans.
- `escala`: tamaño del texto, de `0.7` a `1.5` (`1.0` = normal).
- `titulos`: otra letra para los títulos (mismos valores que `familia`), o
  `null` para usar la misma.
- `reloj`: otra letra para la hora del inicio y del panel, o `null`.
- `pesoReloj`: el grosor de la hora, de `100` (finísima) a `900` (negrita),
  o `null` para el de siempre. Con un archivo de letra, depende de los
  grosores que traiga.

### panel

| Clave | Qué hace |
|---|---|
| `piezas` | Qué bloques lleva el panel, de arriba a abajo (lista de abajo) |
| `interruptores` | Qué botones lleva la cuadrícula, en orden (lista de abajo) |
| `columnas` | Botones por fila: de 2 a 6 |
| `filas` | Filas de botones por página: de 1 a 6 (por defecto 2). Si hay más botones, van en otras páginas: se desliza a los lados y unos puntos dicen en cuál estás |
| `nombresInterruptores` | `true` o `false`: nombre bajo cada botón |
| `estiloBrillo` | `"grueso"` (barra alta que se llena), `"barra"` o `"minimo"`. También vale para el volumen |
| `estiloBateria` | `"barra"`, `"anillo"` o `"texto"` |
| `imagenFondo` | Imagen de fondo del panel, por ejemplo `"imagenes/panel.jpg"`, o `null` |
| `desenfoque` | Desenfoca lo que queda detrás del panel (dp, `0` a `80`). Android 12 o más, solo sobre otras apps |
| `mini` | El panel mini, la parada a media pantalla (ver abajo). `false` lo apaga |
| `adorno` | Una imagen de adorno arriba del panel, de todo el ancho, por ejemplo `"imagenes/adorno.png"` (mejor con fondo transparente). Si `piezas` no dice dónde (`"adorno"`), va arriba de todo |
| `altoAdorno` | Alto del adorno en dp (`24` a `240`, por defecto `72`) |
| `iconosInterruptores` | Imágenes propias para los botones, por id: `{"wifi": "imagenes/wifi.png", "linterna": "imagenes/linterna.png"}`, o una prendido y otra apagado: `{"wifi": {"encendido": "imagenes/wifi-on.png", "apagado": "imagenes/wifi-off.png"}}`. Mejor cuadradas, con fondo transparente. Los que no estén usan su ícono normal |
| `altoBotones` | Alto de los botones del panel en dp (`32` a `72`, por defecto `40`). Los del mini son un poco más bajos |
| `animacion` | Cómo entra el panel: `"deslizar"` (por defecto), `"rebote"` (desliza y rebota un poco al llegar), `"desvanecer"` (aparece en su lugar) o `"escala"` (crece desde arriba) |
| `animacionBotones` | Qué hacen los botones al tocarlos: `"ninguna"` (por defecto), `"encoger"` (se hunden), `"rebote"` (rebotan) o `"brillo"` (destellan) |
| `iconosEstado` | Íconos de estado (ver abajo) |

**Panel mini** (`mini`): como en Android, deslizar un poco desde arriba deja
el panel a media pantalla con lo más usado; seguir bajando (o deslizar otra
vez) lo abre completo. Al soltar se queda en la parada más cercana: cerrado,
mini o completo.

```json
"mini": {
  "activo": true,
  "interruptores": ["wifi", "bluetooth", "linterna", "nomolestar", "sonido", "rotacion"],
  "brillo": true,
  "enCurso": true,
  "notificaciones": 3
}
```

| Clave | Qué hace |
|---|---|
| `activo` | `true` o `false`: si el panel para primero en el mini |
| `interruptores` | Los botones de su fila, hasta 6 (mismos ids que los de abajo). Usan los colores `encendido`/`apagado` y la forma `interruptor` |
| `brillo` | `true` o `false`: la barra de brillo debajo de los botones (con el `estiloBrillo` del panel) |
| `enCurso` | `true` o `false`: lo que suena (con sus botones) y lo que está pasando en otras apps (un viaje, la navegación, una descarga) |
| `notificaciones` | Cuántas de las últimas notificaciones muestra (`0` a `6`, `0` = ninguna) |

Quien use el tema puede apagar el mini o elegir otros botones en
**Temas > Panel mini primero**; eso manda sobre lo que diga el tema.

**Piezas** (`piezas`):

| Id | Qué muestra |
|---|---|
| `adorno` | La imagen de `adorno` |
| `encabezado` | Hora y fecha, botones a Camstyling y a Ajustes |
| `brillo` | Barra de brillo y brillo automático |
| `interruptores` | La cuadrícula de botones |
| `multimedia` | Lo que está sonando (cualquier app): portada, anterior, pausa, siguiente |
| `encurso` | Lo que está pasando en otras apps (un viaje de Uber, la navegación, una descarga, un temporizador), con su progreso; tocar abre la app. Sin nada en curso no ocupa lugar |
| `bateria` | Nivel, cómo carga, cuánto falta para llenarse, temperatura, aviso de límite |
| `perfiles` | Los perfiles de Camstyling para elegir uno a mano |
| `volumen` | Barras de volumen de música y de timbre |
| `notificaciones` | Las notificaciones de la barra por app, para abrir o descartar (una, todas las de una app o todas); acceso al historial |

Si el mini muestra lo que suena y lo que está en curso (`mini.enCurso`, que
viene prendido) y `piezas` no tiene `multimedia` o `encurso`, el panel
completo las agrega solas antes de `notificaciones`. Así una notificación fija
(un pedido, un viaje) que se ve en el mini no desaparece al bajar el panel.

**Interruptores** (`interruptores`):

| Id | Qué hace |
|---|---|
| `wifi`, `bluetooth`, `datos` | Muestra si está prendido y abre el panel del sistema para cambiarlo (Android no deja hacerlo desde una app) |
| `linterna` | Prende y apaga la linterna |
| `nomolestar` | "No molestar" (con el acceso de Perfiles) |
| `sonido` | Sonido, vibrar, silencio |
| `rotacion` | Girar la pantalla sola |
| `ubicacion`, `modoavion`, `oscuro`, `nfc`, `ahorro` | Muestra el estado y abre su ajuste (`ahorro` = ahorro de batería) |
| `compartir`, `transmitir` | Abre el ajuste de compartir internet (zona Wi-Fi) o el de transmitir a otra pantalla |
| `atenuar` | **Atenuar más**: oscurece la pantalla por debajo del brillo mínimo |
| `perfil` | Pasa al siguiente perfil de Camstyling |
| `captura` | Captura de pantalla |
| `bloquear` | Bloquea el teléfono |
| `fondo` | Pone otra imagen de tu carpeta de fondos |
| `notificaciones` | Baja la barra de notificaciones del sistema |

Los botones que el tema no pone en `interruptores` van igual al final, en
las últimas páginas: así ninguno queda fuera. Quien usa el tema los puede
ordenar o esconder en **Temas > Botones del panel** (o con el lápiz debajo
de los botones), y eso manda sobre el orden del tema.

Mantener presionado un botón abre su ajuste del sistema. `atenuar`,
`captura` y `bloquear` necesitan el servicio de accesibilidad de Camstyling.

#### iconosEstado

```json
"iconosEstado": {
  "bateria": {
    "baja": "imagenes/bateria-baja.png",
    "media": "imagenes/bateria-media.png",
    "alta": "imagenes/bateria-alta.png",
    "cargando": "imagenes/bateria-cargando.png"
  },
  "wifi": ["imagenes/wifi-0.png", "imagenes/wifi-1.png", "imagenes/wifi-2.png", "imagenes/wifi-3.png", "imagenes/wifi-4.png"],
  "datos": ["imagenes/senal-0.png", "imagenes/senal-1.png", "imagenes/senal-2.png", "imagenes/senal-3.png", "imagenes/senal-4.png"]
}
```

- `bateria`: va en la pieza `bateria`, junto al porcentaje. `baja` es hasta
  el 20 %, `media` hasta el 60 %, `alta` lo demás y `cargando` mientras carga.
- `wifi` y `datos`: una imagen por nivel de señal, de 0 (nada) a 4 (llena).
  Se ven en los botones `wifi` y `datos` cuando están prendidos (encima de
  `iconosInterruptores`). También sirve un objeto: `{"0": ..., "4": ...}`.
- Si falta un nivel se usa el más cercano; puede traer solo algunos.

### reloj

La hora y la fecha del inicio y del panel.

| Clave | Qué hace |
|---|---|
| `formatoHora` | Formato de la hora con el teléfono en 12 horas: `"h:mm"` (por defecto), `"hh:mm"`, `"h:mm a"` |
| `formatoHora24` | Con el teléfono en 24 horas: `"H:mm"` (por defecto), `"HH:mm"` |
| `formatoFecha` | Formato de la fecha: `"EEEE d 'de' MMMM"` (por defecto, "lunes 18 de diciembre"). `EEEE` = día, `EEE` = día corto, `d` = número, `MMMM` = mes, `MMM` = mes corto, `yyyy` = año; el texto fijo va entre comillas simples |
| `mostrarFecha` | `true` o `false` |
| `mayusculas` | `true` para todo en mayúsculas |
| `tamanoFecha` | Tamaño de la fecha en el inicio (10 a 40, por defecto 16). El de la hora es `inicio.tamanoReloj` |
| `tamanoPanel` | Tamaño de la hora en el panel (16 a 72, por defecto 36) |
| `color`, `colorFecha` | Colores de la hora y la fecha en el inicio, o `null` para `textoInicio` |
| `coloresEnPanel` | `true` para usar `color` y `colorFecha` también en el panel (si no, el panel usa `texto` y `textoSuave`) |

La letra de la hora es `letra.reloj` y su grosor `letra.pesoReloj`.

### inicio

- `tamanoReloj`: tamaño de la hora (24 a 120).
- `sombraTexto`: `true` o `false`, sombra bajo la hora y los nombres (ayuda
  con fondos claros).
- `calcomania`: una imagen junto al reloj, por ejemplo
  `"imagenes/calcomania.png"` (mejor con fondo transparente), o `null`.
- `tamanoCalcomania`: su lado más largo en dp (32 a 240, por defecto 96).
- `ladoCalcomania`: `"arriba"`, `"abajo"`, `"izquierda"` o `"derecha"` del reloj.
- `fondoDock`: imagen de fondo del dock (encima del color `dock`; se ve si
  el fondo del dock está prendido en los ajustes del inicio).
- `fondoCajon`: imagen de fondo del cajón de apps (encima del color `cajon`).
- `fondoPantalla`: un fondo de pantalla que trae el tema. No se pone solo:
  en **Temas** sale el botón **Poner su fondo de pantalla** (inicio y bloqueo).
  Si el tema también tiene `fondosPorHora`, el botón pone el de la parte del
  día de ahora, para que el color del texto de esa parte coincida.
- `fondosPorHora`: fondos que cambian solos en la mañana, la tarde y la
  noche. Cada parte empieza a su hora (`"desde"`, en 24 horas) y dura hasta
  la siguiente:

```json
"fondosPorHora": {
  "activo": true,
  "pantalla": "las_dos",
  "manana": { "desde": "06:00", "imagen": "imagenes/manana.jpg" },
  "tarde": { "desde": "13:00", "imagen": "imagenes/tarde.jpg" },
  "noche": { "desde": "19:30", "imagen": "imagenes/noche.jpg" }
}
```

  Cada parte puede traer `"colorTexto"` (por ejemplo `"#FFF5F8"` en la noche):
  el color de la hora, la fecha y los nombres del inicio mientras dure, para
  que se lean sobre un fondo oscuro. Sin él se usa `textoInicio`.

  `pantalla` es `"las_dos"`, `"inicio"` o `"bloqueo"`. Una parte sin imagen
  deja la que estaba. El cambio lo hace Android a esa hora (puede tardar unos
  minutos si el teléfono duerme), sin nada prendido. Las horas y las imágenes
  se cambian en **Temas > Editar > Fondos por hora**.

  En el editor, el fondo fijo y cada parte del día también pueden usar una
  **carpeta de fotos** del teléfono en lugar de su imagen: sus fotos cambian
  solas (al azar o en orden, cada hora a cada día). Las carpetas son de ese
  teléfono, así que no van en `tema.json` ni en el .zip al exportar.

### iconos

- `paquete`: el nombre del paquete de un paquete de íconos instalado (los
  que sirven para Nova o ADW), por ejemplo `"com.ejemplo.iconos"`, o `null`.
  Quien use el tema puede elegir otro en **Temas > Íconos**.
- `forma`: recorta todos los íconos: `"circulo"`, `"cuadrado"`,
  `"redondeado"`, `"gota"`, o `null` para dejarlos como vienen.
- `fondoCarpeta`: imagen de fondo del ícono de las carpetas, detrás de las
  apps chiquitas (encima del color `carpeta`). Una carpeta con ícono propio
  usa el suyo.
- `apps`: un ícono propio por app, por su nombre de paquete:
  `{"com.whatsapp": "iconos/whatsapp.png"}` (o por actividad,
  `"paquete/clase"`). Mandan sobre el paquete de íconos; el ícono que la
  persona le puso a mano a una app manda sobre el del tema. En
  **Temas > Editar > Íconos de las apps**, **Copiar mis íconos al tema** guarda
  ahí los que pusiste a mano, para que viajen en el .zip.
- `fondoIcono`: imagen que va detrás de cada ícono de `apps` (cuadrada, con
  fondo transparente, por ejemplo un círculo con lunares). Así los íconos de
  `apps` se hacen sin fondo, solo el dibujo, y van un poco más chicos encima.
  Con el efecto vidrio no se usa: en su lugar va un fondo de vidrio
  esmerilado. Si la imagen falta pero hay `colores.fondoIcono`, va una figura
  de ese color. Sin ninguno de los dos, los íconos de `apps` se ven tal cual.

Los colores de las carpetas son `carpeta` y `carpetaAbierta` (en `colores`)
y sus esquinas `formas.carpeta`.

### Todo en un .zip

**Temas > Exportar el actual (.zip)** guarda el tema completo: tema.json,
las imágenes (fondo de pantalla, fondos por hora, panel, dock, cajón,
carpetas, botones, íconos de estado), los íconos de las apps y las letras.
Las imágenes que el editor reemplazó y nada usa ya no se incluyen.

### Tamaños recomendados de las imágenes

| Imagen | Forma | Tamaño |
|---|---|---|
| `fondoPantalla` | vertical 9:16 | 1080 × 1920 o más |
| `panel.imagenFondo` | vertical 3:4 | 1080 × 1440 |
| `fondoCajon` | vertical 9:16 | 1080 × 1920 |
| `fondoDock` | franja 4:1 | 1200 × 300 |
| `adorno` | franja 4:1, fondo transparente | 1200 × 300 |
| `calcomania` | cuadrada, fondo transparente | 512 × 512 |
| `iconosInterruptores` | cuadrada, fondo transparente | 256 × 256 |
| `iconosEstado` | cuadrada, fondo transparente | 256 × 256 |
| `iconos.apps` | cuadrada | 192 × 192 |
| `fondosPorHora` | vertical 9:16 | 1080 × 1920 o más |
| `fondoCarpeta` | cuadrada | 256 × 256 |
| `fondoIcono` | cuadrada, fondo transparente | 256 × 256 |

PNG para lo que lleva transparencia; JPG o WebP para fondos (pesan menos).
Las imágenes muy grandes se leen achicadas.

## Efecto vidrio

En Temas > Efectos > Vidrio. No va en `tema.json`: se prende en el teléfono y
sirve con cualquier tema. Al prenderlo se usa en todas las partes, con el
esmerilado al 50 %. Debajo del interruptor se puede cambiar:

- **Esmerilado** (0 a 100 %): menos es casi transparente y poco desenfocado;
  más es lechoso y muy desenfocado.
- **Dónde se usa**: panel, tarjetas y botones del panel, cajón, dock, carpetas
  y fondo de los íconos del tema. Una parte sin vidrio se ve como la hace el
  tema.
- **Restablecer el vidrio** vuelve a todas las partes y al 50 %.

En cada parte con vidrio:

| Parte | Qué cambia |
|---|---|
| Panel | `fondoPanel` translúcido, sin `panel.imagenFondo`, borde de luz; con Android 12 o más lo de atrás se desenfoca mientras se ve |
| Tarjetas y botones | `tarjeta`, `tarjetaAlta` y `apagado` translúcidos, borde de luz |
| Cajón | `cajon` translúcido, sin `inicio.fondoCajon`; debajo, el fondo del tema desenfocado: el de la parte del día con fondos por hora, si no `inicio.fondoPantalla` (sin ninguno, el color queda casi opaco) |
| Dock | color de `tarjeta` translúcido, sin `inicio.fondoDock`, borde de luz |
| Carpetas | `carpeta` y `carpetaAbierta` translúcidas, sin `iconos.fondoCarpeta` |
| Fondo de los íconos | si el tema trae fondo para sus íconos (`iconos.fondoIcono` o `colores.fondoIcono`), va uno de vidrio en su lugar |

Los colores de la letra, los botones prendidos, los íconos y el fondo de
pantalla siguen siendo los del tema. Para que se vea bien, conviene que el
tema use colores base parejos en `fondoPanel`, `tarjeta` y `cajon`.

## Si al tema le faltan imágenes

Las imágenes son opcionales; los colores no (si un color falta, se usa el del
tema de la app). Lo que falte se cubre así:

| Falta | Qué se ve |
|---|---|
| Fondo de pantalla o fondos por hora | El fondo que ya tenía el teléfono |
| Fondo del cajón, del dock o del panel | Su color: `cajon`, `dock`, `fondoPanel` |
| Fondo de las carpetas | El color `carpeta` (o el que se le puso a la carpeta) |
| Fondo de los íconos (`iconos.fondoIcono`) | Una figura de `colores.fondoIcono`; sin ese color, los íconos van como vienen |
| Ícono de una app en `iconos.apps` | El ícono de la app (o el del paquete de íconos) |
| Imagen de un botón del panel | El ícono de siempre, con `sobreEncendido` / `sobreApagado` |
| Imagen de botón apagado | La de prendido |
| Un nivel de batería, Wi-Fi o datos | El nivel más cercano que haya; sin ninguno, el ícono de siempre |
| Calcomanía o adorno | Nada |
| Una letra (.ttf) | Sans |

Una ruta que apunta a un archivo que no está cuenta como si faltara.

## Ejemplo: tema claro con panel de 3 columnas

```json
{
  "formato": 1,
  "id": "arena",
  "nombre": "Arena",
  "colores": {
    "acento": "#B5651D",
    "fondoPanel": "#F2F5EFE6",
    "tarjeta": "#FFFFFFFF",
    "tarjetaAlta": "#F0EAE0",
    "texto": "#2B2118",
    "textoSuave": "#7A6A5A",
    "encendido": "#B5651D",
    "sobreEncendido": "#FFFFFF",
    "apagado": "#E6DCCD",
    "sobreApagado": "#2B2118"
  },
  "formas": { "panel": 36, "interruptor": 28 },
  "panel": {
    "columnas": 3,
    "estiloBateria": "anillo",
    "interruptores": ["wifi", "bluetooth", "linterna", "nomolestar", "sonido", "atenuar"]
  },
  "iconos": { "forma": "circulo" }
}
```

## Para quien programa: agregar piezas o interruptores

- Interruptores: `panel/Interruptores.kt`, un `Interruptor(...)` más en la
  lista. Su `id` es lo que se escribe en `tema.json`.
- Piezas: `panel/Piezas.kt`, una función `@Composable` y una línea en
  `Piezas.todas`.
- Claves nuevas del tema: `temas/Tema.kt` (con su valor por defecto, para
  que los temas viejos sigan funcionando) y esta guía.
- El tema de la app está en `app/src/main/assets/temas/camstyling/tema.json`.
