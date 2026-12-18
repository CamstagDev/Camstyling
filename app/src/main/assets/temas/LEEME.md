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
| `iconosInterruptores` | Imágenes propias para los botones, por id: `{"wifi": "imagenes/wifi.png", "linterna": "imagenes/linterna.png"}`. Mejor cuadradas, con fondo transparente. Los que no estén usan su ícono normal |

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
| `notificaciones` | Las notificaciones de la barra por app, para abrir o descartar; acceso al historial |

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

### iconos

- `paquete`: el nombre del paquete de un paquete de íconos instalado (los
  que sirven para Nova o ADW), por ejemplo `"com.ejemplo.iconos"`, o `null`.
  Quien use el tema puede elegir otro en **Temas > Íconos**.
- `forma`: recorta todos los íconos: `"circulo"`, `"cuadrado"`,
  `"redondeado"`, `"gota"`, o `null` para dejarlos como vienen.
- `fondoCarpeta`: imagen de fondo del ícono de las carpetas, detrás de las
  apps chiquitas (encima del color `carpeta`). Una carpeta con ícono propio
  usa el suyo.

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
| `fondoCarpeta` | cuadrada | 256 × 256 |

PNG para lo que lleva transparencia; JPG o WebP para fondos (pesan menos).
Las imágenes muy grandes se leen achicadas.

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
