# 04 · Guía de diseño

Objetivo: **mínimo estímulo visual**. Si un elemento no ayuda a leer, no está.

Dirección visual **«Tonal»**, aprobada por el dev (D-44 a D-46 y D-48). Se implementa por partes: #227 a
#253, hechos, y #293 a #300 para la selección, las notas y el PDF original. Hasta que se cierre el de una
pantalla, el código conserva el diseño anterior. Láminas: [leer](design/reading.png),
[biblioteca y ajustes](design/library-and-settings.png), [temas](design/themes.png) y
[notas y PDF original](design/notes-and-original-pdf.png).

## Principios visuales

1. Sin color de acento. La jerarquía se logra con **tamaño, peso, espacio y tono**, no con color.
2. Sin iconos decorativos; iconos solo funcionales y de trazo fino, siempre con etiqueta o descripción.
3. Sin imágenes ni portadas: un libro es un lomo de texto.
4. Espacio en blanco generoso; márgenes amplios; columna de lectura estrecha (≈ 55–70 caracteres).
5. Sin sombras, degradados, ni elevaciones. Un bloque se distingue por su tono; dentro de él, divisores finos.
6. Una única animación: el cambio de página. Todo lo demás cambia al instante, también al pulsar.
7. Cada pantalla dice dónde estás, qué puedes hacer y cómo vuelves.

## Temas

Valores **validados** (contraste WCAG 2, #118 y #227); son los de `ui/theme/Color.kt`.

| Token           | Uso                                          | Papel     | Sepia     | Noche     |
| --------------- | -------------------------------------------- | --------- | --------- | --------- |
| `background`    | La página y el fondo de la app               | `#F7F5EF` | `#F1E9D2` | `#0F0F0E` |
| `surface`       | Bloques, lomos y mandos del lector           | `#ECE8DA` | `#E5DABA` | `#1D1D1A` |
| `surfaceStrong` | Lo leído, lo elegido, el fragmento resaltado | `#D9D2BC` | `#D2C397` | `#38372F` |
| `text`          | Texto y botón principal                      | `#1C1C1A` | `#2B261B` | `#D9D6CC` |
| `textMuted`     | Texto de apoyo                               | `#5C5A53` | `#564E3B` | `#A5A296` |
| `divider`       | Líneas finas                                 | `#DEDBD2` | `#D6CCB0` | `#2A2926` |

- El resaltado del lector (`highlight`) vale lo mismo que `surfaceStrong`.
- El botón principal invierte los tonos: fondo `text` y etiqueta `background`.
- "Blanco" puro y "negro" puro se evitan para reducir el deslumbramiento; el tema noche permite probar `#000000` como opción OLED.
- Todos los temas usan la misma estructura; solo cambian los valores.
- Por defecto: seguir el modo claro/oscuro del sistema (papel/noche), con elección manual.

### Contraste medido

Ratio WCAG 2 (luminancia relativa sRGB). AA ≥ 4.5:1 y AAA ≥ 7:1 para texto normal.

| Par (primer plano / fondo)     | Papel | Sepia | Noche | Estado                        |
| ------------------------------ | ----- | ----- | ----- | ----------------------------- |
| `text` / `background`          | 15.66 | 12.41 | 13.19 | AAA                           |
| `text` / `surface`             | 13.92 | 10.80 | 11.62 | AAA                           |
| `text` / `surfaceStrong`       | 11.29 | 8.59  | 8.23  | AAA                           |
| `textMuted` / `background`     | 6.33  | 6.80  | 7.50  | AA                            |
| `textMuted` / `surface`        | 5.63  | 5.91  | 6.60  | AA                            |
| `textMuted` / `surfaceStrong`  | 4.57  | 4.71  | 4.68  | AA                            |
| `surface` / `background`       | 1.13  | 1.15  | 1.14  | Decorativo (sin texto propio) |
| `surfaceStrong` / `background` | 1.39  | 1.44  | 1.60  | Decorativo                    |
| `surfaceStrong` / `surface`    | 1.23  | 1.26  | 1.41  | Decorativo                    |
| `divider` / `background`       | 1.27  | 1.32  | 1.32  | Decorativo                    |

- `textMuted` es algo más intenso que antes (`#676661`, `#635B48`, `#96948A`) para llegar a 4.5:1 también
  sobre `surfaceStrong`.
- Los tonos no llevan información por sí solos: lo elegido va además en negrita y lo leído, con su
  porcentaje escrito. Por eso pueden quedar por debajo de 3:1 entre sí.
- `ReadingPaletteContrastTest` exige estos mínimos en todos los temas: `text` AAA y `textMuted` AA,
  sobre `background`, `surface` y `surfaceStrong`.
- Con fondo OLED `#000000` en noche, los ratios sobre el fondo suben (`text` 14.44, `textMuted` 8.21).

## Tipografía

| Rol                             | Fuente                                                             | Licencia | Notas                                                                                 |
| ------------------------------- | ------------------------------------------------------------------ | -------- | ------------------------------------------------------------------------------------- |
| Lectura principal (por defecto) | **Libron** (revisión de Readerly, optimizada para lectura digital) | SIL OFL  | Verificar el archivo `LICENSE` del repo y respetar _Reserved Font Name_ si lo hubiera |
| Accesibilidad                   | **OpenDyslexic**                                                   | SIL OFL  | Opción seleccionable                                                                  |
| Monoespaciada                   | **IBM Plex Mono** 2.5.0 (D-38)                                     | SIL OFL  | Opción seleccionable; _Reserved Font Name_ "Plex"                                     |
| Interfaz (menús, ajustes)       | La misma fuente de lectura elegida                                 |          | Una sola familia en toda la app                                                       |

- Tamaño de texto: 14–28 sp, por defecto 18 sp; interlineado 1.5–1.7; alineación a la izquierda (sin justificar, para evitar "ríos" y espacios irregulares).
- El interlineado nunca baja de la altura propia de la fuente: OpenDyslexic pide 1,82, así que con ella se lee siempre a 1,82 (si no, sus trazos altos se solaparían y la página medida no coincidiría con la dibujada).
- Se empaquetan los archivos de fuente y se incluye un aviso de licencias dentro de la app.

### Roles de la interfaz

En `sp`, solo Regular y Bold. No afectan al texto del libro, que tiene sus propios estilos (D-31).

Con OpenDyslexic, todos se dibujan al 77 % (D-47): a igual tamaño es un 60 % más ancha que Libron y sus
líneas piden 1,82. Así las líneas miden lo mismo que con las otras letras y las palabras, casi lo mismo.
Los títulos conservan una línea algo más alta, para que sus trazos no se solapen. El texto del libro no se
reduce: usa el tamaño que elige el lector.

| Rol        | Tamaño     | Uso                                            |
| ---------- | ---------- | ---------------------------------------------- |
| Cita       | 33         | La frase donde se dejó el libro                |
| Título     | 36 negrita | Nombre de una sección                          |
| Subtítulo  | 32 negrita | Páginas interiores de Ajustes                  |
| Cuerpo     | 18         | Filas y texto corriente                        |
| Fuerte     | 18 negrita | Título de un libro, botón, fila elegida        |
| Apoyo      | 15         | Autor, estado, explicación                     |
| Navegación | 14         | Etiquetas de la barra inferior y de los mandos |

### Jerarquía tipo Markdown

Libron solo tiene Regular y Bold (más cursivas): los títulos usan Bold en vez de un peso medio (D-26).

| Elemento                      | Tratamiento                                                                     |
| ----------------------------- | ------------------------------------------------------------------------------- |
| Título de libro/capítulo (H1) | +40 % de tamaño, negrita, más espacio superior                                  |
| H2                            | +20 %, negrita                                                                  |
| H3                            | Tamaño base, negrita, mayúscula inicial                                         |
| Párrafo                       | Tamaño base, sangría de primera línea o espacio entre párrafos (una de las dos) |
| Cita                          | Sangría, `textMuted`                                                            |
| Lista                         | Guión simple `–`, sangría                                                       |
| Separador                     | Una línea fina o `·  ·  ·`                                                      |

El texto corriente **no destaca**: color `text` sobre `background`, sin negritas arbitrarias.

## Forma y espacio

- Espacios: 4, 8, 12, 16, 24 y 32 dp. Margen lateral de las secciones: 24 dp.
- Radios: 12 dp en los lomos, 32 dp en bloques y paneles, píldora en botones y elección activa.
- Botones de 56 dp de alto como mínimo; cualquier zona táctil, 48 dp. El alto crece con la letra: nunca se
  corta un texto.

## Navegación

- Barra inferior fija con las secciones **Leyendo**, **Biblioteca** y **Ajustes**; en la v2 se suma
  **Lecturas** antes de Ajustes. Icono y etiqueta siempre visibles; la activa, en negrita y con el icono
  sobre una píldora `surfaceStrong`. Fondo `background` y línea `divider` arriba.
- Se ve en las secciones y en las páginas interiores de Ajustes, salvo «Texto y tema», que necesita el alto
  para la muestra. En el lector no hay barra: solo la página.
- Atrás sube un nivel: de una página a su sección, de una sección a Leyendo y de Leyendo sale de la app. Al
  cerrar un libro se vuelve a la sección desde la que se abrió.
- Las páginas interiores tienen siempre un botón de volver visible.

## Pantallas

### Leyendo

- Es lo primero que se ve al abrir la app. Un bloque `surface` con la frase donde se dejó el último libro,
  su título, autor y capítulo, y el botón principal «Seguir leyendo».
- La frase se busca en segundo plano; mientras tanto ya se puede pulsar «Seguir leyendo».
- Debajo, «También a medias»: dos libros como mucho.
- Con libros y ninguno empezado, o todos leídos: «Elige un libro para empezar.» y «Ir a la Biblioteca».
- Sin libros: «Aún no hay libros.», «Añadir un libro» y «Vigilar una carpeta».
- Sin rachas, metas, tiempos ni estadísticas.

### Biblioteca

- Los libros son lomos apilados: el alto indica la extensión (62–116 dp) y la parte en `surfaceStrong`, lo
  leído. Cada lomo lleva título, autor y estado escrito: `31 %`, «Leído» o nada si no se ha empezado.
- El lomo más alto es el de un libro de dos millones de caracteres o más, como el Quijote entero. Sin medir
  aún, el lomo es de grosor medio. Al pulsarlo, todo el lomo pasa a `surfaceStrong`.
- Orden: último leído primero. Filtros: Todos, A medias, Por leer y Leídos.
- Añadir es un botón redondo junto al título, con descripción «Añadir un libro».
- Estado vacío: el mismo de Leyendo. Con carpetas ya vigiladas, «Buscar libros ahora» ocupa el lugar de
  «Vigilar una carpeta»; con libros, está al final de la lista.
- Mientras se cargan los libros no se dice que la biblioteca está vacía.
- Pulsación larga en un libro → confirmación de texto bajo él, sin ventana ni animación, para quitarlo de la biblioteca (el archivo original no se toca y el progreso se conserva); "Cancelar" o atrás la cierran. TalkBack la anuncia como acción "Quitar de la biblioteca".

### Lector

- Pantalla completa: solo texto.
- Toque en el centro → la página **da un paso atrás**: se reduce entera sobre `surface`, con las páginas
  vecinas asomando a los lados, y aparecen los mandos. Nada tapa el texto y la paginación no cambia. Tocar
  la página o atrás devuelve a la lectura. Sin animación.
  - Arriba: salir, título del libro (dos líneas como mucho) y marcar la página, con el icono relleno si
    ya lo está. Los mandos no se ocultan solos.
  - Abajo: nombre del capítulo y «Quedan 12 páginas», un deslizador por las páginas **del capítulo**,
    que guarda la posición solo al soltarlo, y cuatro mandos con icono y etiqueta: Índice, Texto, Buscar y Notas.
  - «Texto» abre el panel **Texto y tema** sobre la propia página, que cambia al momento: tema, letra,
    tamaño, líneas y márgenes, cada opción con su propio aspecto. Es el mismo panel que hay en Ajustes.
    En pantallas estrechas o con letra muy grande, las opciones pasan a más filas y los nombres de Líneas y
    Márgenes se ponen encima; si el panel no cabe, se desplaza. Nada se corta.
    La página vuelve a su tamaño real y el panel le deja al menos el 40 % del alto. Mientras se calculan
    las páginas nuevas sigue a la vista la de antes, nunca una en blanco. Tocarla o atrás cierra el panel.
  - Índice, Buscar y Notas ocupan la pantalla, con volver y el título del libro siempre visibles. En
    pantallas bajas, como un móvil en horizontal, el título de la pantalla cede su sitio a la lista.
  - El Índice se abre en el capítulo actual, en negrita sobre `surface`, con los dos anteriores encima.
    Cada título ocupa dos líneas como mucho; TalkBack lo lee entero.
    Los números de página del Índice y de las notas en las láminas son orientativos: darlos exige paginar
    el libro entero, y de momento no se muestran.
  - Buscar: campo en píldora con su icono, debajo cuántos resultados hay, que TalkBack anuncia, y cada
    uno con su capítulo y la coincidencia en negrita.
  - Marcas y notas: «Exportar» frente a volver. Cada fila lleva su tipo y capítulo, el fragmento —con el
    sombreado de la página si es un resaltado— y debajo la nota sobre `surface`.
- Toque en bordes izquierdo/derecho o deslizamiento → cambia de página.
- Indicador de progreso: línea de 1 px o texto `12 / 148` muy tenue; desactivable.
- Pulsación larga → selección → acciones "Resaltar" / "Nota" (v1).
  - La selección se ve con el sombreado del resaltado y un tirador en cada extremo, en color `text`: una
    línea y un punto, arriba el del principio y abajo el del final. Arrastrarlos ajusta la selección;
    tocar fuera la quita.
  - "Resaltar" y "Nota", con icono y etiqueta, van juntos en una píldora `text` al pie de la página,
    donde el número. Si la selección llega ahí y arriba hay sitio, va arriba: nunca tapa el texto
    seleccionado. Tocar una acción quita la selección.
  - Si la selección cae entera dentro de un resaltado ya guardado, "Resaltar" no aparece (no añadiría
    nada). Tampoco aparece si las anotaciones del libro no se pueden guardar (archivo ilegible).
- Resaltados: sombreado sutil (`highlight`); notas: pequeño punto `·` al final del fragmento (D-39).
  - El punto es el carácter `·` de la fuente de lectura en `textMuted`, dibujado tras el último carácter
    del fragmento anotado (en una nota de posición, en su ancla) sin alterar la paginación. Un resaltado
    sin nota no lleva punto.
  - Tocar el punto (zona ≥ 48 dp, con prioridad sobre los mandos y el cambio de página) abre un panel
    inferior sobre `surface`, como el de «Texto y tema», sin sombra, velo ni animación: «Tu nota», su texto
    completo (desplazable si es largo), «Editar» y «Eliminar». Atrás o tocar la página lo cierra, sin
    cambiar de página. Eliminar pregunta en el mismo panel y avisa de que no se puede deshacer.
  - El editor de notas es uno solo, en la página y en la lista: encima del teclado, con el fragmento
    sombreado (dos líneas como mucho), el campo, «Guardar» y «Cancelar». Tocar fuera no lo cierra, para no
    perder lo escrito.
  - TalkBack anuncia el punto como acción "Nota". Las notas también aparecen en la lista de marcas y
    notas (RF-23), que se abre desde los mandos.
  - En esa lista, cada fila tiene un botón `···` («Editar o eliminar») que abre bajo ella sus botones, sin
    ventana ni animación (como al quitar un libro): "Editar nota" (solo si tiene nota), "Eliminar" y
    "Cancelar". La pulsación larga sobre la fila hace lo mismo. Una nota no puede quedar vacía (para
    quitarla, se elimina) y un resaltado sí, lo que le quita la nota. Eliminar pide confirmación y no se
    puede deshacer. Atrás o "Cancelar" cierran los botones.
- PDF con poco texto (probable escaneo, RF-06): al abrirlo, los mandos se muestran una vez, y siempre que se muestran llevan encima un aviso sobre `surfaceStrong` («Este PDF tiene poco texto: puede ser un escaneo y lo que se lee, estar incompleto.»). La página se reduce más para hacerle sitio, sin que la tape. Sin icono, color ni animación; no bloquea la lectura.
  - Bajo el aviso, el botón «Ver el PDF original» abre el visor (D-40, RF-07): una pantalla aparte del
    lector, a la que solo se entra a mano desde el aviso. Sobre `surface`: arriba, volver, el título y «PDF
    original»; abajo, «Página 3 de 20», las que quedan y un deslizador. Entre los dos, la página tal cual,
    la mayor que cabe (es el documento, no una imagen decorativa).
  - El blanco de la página se atenúa al tono claro del tema: `background` en Papel y Sepia, `text` en Noche.
    Solo al dibujarla; el archivo no cambia.
  - Las páginas se pasan también como en el lector: deslizar o tocar los bordes, con la misma opción de
    animación. Solo lectura: sin notas, selección, búsqueda ni zoom. Atrás o volver llevan al texto.

### Transición de página

- Deslizamiento horizontal tipo "cambio de escritorio" (la página saliente y la entrante se desplazan juntas), ~200–250 ms, curva suave.
- Opción "Sin animación". Respetar el ajuste del sistema de "Quitar animaciones".

### Lecturas

- Lista **finita** (las lecturas disponibles ahora, no un feed). Cada una: título, autor, duración (`8 min`), categoría.
- Sin "cargar más". Si no hay, mensaje breve: "No hay más lecturas por hoy."
- Marcar como leída desde el propio lector al terminar.

### Ajustes

- Portada por secciones: Lectura, Lecturas cortas, Tus libros y tus datos, y D-TOX. Cada fila lleva icono,
  nombre y **cómo está ahora** («Libron, 18. Papel.»), y abre su página.
  - Arriba, una tarjeta sobre `surface` con una frase tal como se ven ahora los libros, y debajo «Texto
    y tema» y sus valores.
  - Lectura: Paso de página. Lecturas cortas: Temas y duración, Avisos. Tus libros y tus datos: Carpetas
    vigiladas, Dónde se guardan, Copia de seguridad. D-TOX: Acerca de.
  - Atrás, o volver, lleva siempre a la portada, que sigue por donde estaba.
- «Texto y tema» lleva una muestra real del texto encima del mismo panel que abre el lector, sin barra
  inferior. La muestra ocupa lo que deja el panel y solo con líneas enteras: nunca queda debajo.
- Cada página interior: volver, título, una frase que la explica y sus controles.
- Lo que se activa o desactiva es un interruptor que ocupa la fila y dice con palabras qué pasa ahora
  («La página se desliza»). Los fallos se dicen en tinta, sin color, y TalkBack los anuncia.
- Avisos: activar, número al día (0–4), horas, horario de silencio. Mientras las lecturas cortas no estén
  en la app (#106, #114, #115), esta página y la de temas lo dicen en su frase; al llegar, se quita.
- Temas y duración: temas (filosofía, ciencia), duraciones (5/10/20 min); siempre queda uno de cada.
- Acerca de: versión, licencias (código, fuentes tipográficas, librerías, lecturas).

### Notificación

- Título: "Una lectura de 10 min". Texto: título y autor. Sin imagen ni acciones adicionales. Sin sonido ni vibración por defecto. Sin contador de insignia.

## Interacción y accesibilidad

- Zonas táctiles ≥ 48 dp.
- Contraste ≥ 4.5:1 para texto normal.
- Escalado con la fuente del sistema como valor inicial.
- Etiquetas de contenido para TalkBack en controles; el texto del lector expuesto como contenido legible.
- Háptica mínima o ninguna.

## Referencias de tono

Papel impreso, e-readers de tinta electrónica, editores de texto tipo "iA Writer" en su sobriedad (sin copiar su identidad visual).
