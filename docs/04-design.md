# 04 · Guía de diseño

Objetivo: **mínimo estímulo visual**. Si un elemento no ayuda a leer, no está.

## Principios visuales

1. Sin color de acento. La jerarquía se logra con **tamaño, peso y espacio**, no con color.
2. Sin iconos decorativos; iconos solo funcionales y de trazo fino, o texto.
3. Sin imágenes ni portadas en el lector (en la biblioteca, solo texto).
4. Espacio en blanco generoso; márgenes amplios; columna de lectura estrecha (≈ 55–70 caracteres).
5. Sin sombras, degradados, ni elevaciones. Divisores como líneas finas.
6. Una única animación: el cambio de página.

## Temas

Valores **validados** (contraste WCAG 2, #118); son los de `ui/theme/Color.kt`.

| Token        | Papel                 | Sepia     | Noche     |
| ------------ | --------------------- | --------- | --------- |
| `background` | `#F7F5EF`             | `#F1E9D2` | `#0F0F0E` |
| `text`       | `#1C1C1A`             | `#2B261B` | `#D9D6CC` |
| `textMuted`  | `#676661`             | `#635B48` | `#96948A` |
| `divider`    | `#DEDBD2`             | `#D6CCB0` | `#2A2926` |
| `highlight`  | `#E9E4D2` (sombreado) | `#E0D4AE` | `#2E2D27` |

- "Blanco" puro y "negro" puro se evitan para reducir el deslumbramiento; el tema noche permite probar `#000000` como opción OLED.
- Todos los temas usan la misma estructura; solo cambian los valores.
- Por defecto: seguir el modo claro/oscuro del sistema (papel/noche), con elección manual.

### Contraste medido

Ratio WCAG 2 (luminancia relativa sRGB). AA ≥ 4.5:1 y AAA ≥ 7:1 para texto normal.

| Par (primer plano / fondo) | Papel | Sepia | Noche | Estado                       |
| -------------------------- | ----- | ----- | ----- | ---------------------------- |
| `text` / `background`      | 15.66 | 12.41 | 13.19 | AAA                          |
| `text` / `highlight`       | 13.40 | 10.17 | 9.50  | AAA                          |
| `textMuted` / `background` | 5.28  | 5.55  | 6.30  | AA                           |
| `textMuted` / `highlight`  | 4.52  | 4.55  | 4.54  | AA                           |
| `divider` / `background`   | 1.27  | 1.32  | 1.32  | Decorativo (sin texto)       |
| `highlight` / `background` | 1.17  | 1.22  | 1.39  | Decorativo (sombreado sutil) |

- `textMuted` se oscureció (claros) o aclaró (noche) lo mínimo para llegar a 4.5:1 también sobre
  `highlight` (antes: `#6B6A64` 4.26, `#6E6550` 3.90, `#8E8B81` 4.05).
- `divider` y `highlight` no llevan texto propio: quedan por debajo de 3:1 a propósito, para no
  añadir estímulo; el texto sobre `highlight` sí cumple.
- `ReadingPaletteContrastTest` exige estos mínimos en todos los temas: `text` AAA y `textMuted` AA,
  sobre `background` y sobre `highlight`.
- Con fondo OLED `#000000` en noche, los ratios sobre el fondo suben (`text` 14.44, `textMuted` 6.90).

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

## Pantallas

### Biblioteca

- Lista de texto: título, autor, y progreso muy tenue (p. ej. `31 %`).
- Orden: último leído primero. Acción "Añadir libro" como texto, no FAB colorido.
- Estado vacío: una frase y la acción de importar.
- Pulsación larga en un libro → confirmación de texto bajo él, sin ventana ni animación, para quitarlo de la biblioteca (el archivo original no se toca y el progreso se conserva); "Cancelar" o atrás la cierran. TalkBack la anuncia como acción "Quitar de la biblioteca".

### Lector

- Pantalla completa: solo texto.
- Toque en el centro → barra mínima (volver, capítulos, ajustes de texto) que se oculta sola.
  - Los botones van en una sola línea y sus etiquetas nunca se parten; con 360 dp caben todos. Si el ancho o la fuente del sistema no alcanzan, la fila se desplaza en horizontal (sin menús ni color).
- Toque en bordes izquierdo/derecho o deslizamiento → cambia de página.
- Indicador de progreso: línea de 1 px o texto `12 / 148` muy tenue; desactivable.
- Pulsación larga → selección → acciones "Resaltar" / "Nota" (v1).
  - Mientras hay selección, "Resaltar" aparece como texto en una franja del ancho de la columna con fondo
    `background` y línea `divider` del lado del texto, sin color de acento, icono ni animación. Va abajo
    del área de la página; si la selección llega a esa franja y arriba hay sitio, va arriba, para no tapar
    el texto seleccionado. Tocarla guarda el resaltado y quita la selección.
  - Si la selección cae entera dentro de un resaltado ya guardado, "Resaltar" no aparece (no añadiría
    nada). Tampoco aparece si las anotaciones del libro no se pueden guardar (archivo ilegible).
- Resaltados: sombreado sutil (`highlight`); notas: pequeño punto `·` al final del fragmento (D-39).
  - El punto es el carácter `·` de la fuente de lectura en `textMuted`, dibujado tras el último carácter
    del fragmento anotado (en una nota de posición, en su ancla) sin alterar la paginación. Un resaltado
    sin nota no lleva punto.
  - Tocar el punto (zona ≥ 48 dp, con prioridad sobre la barra y el cambio de página) abre un panel
    inferior plano: fondo `background`, línea `divider` arriba, sin sombra, velo ni animación, con el
    texto completo de la nota (desplazable si es largo). Atrás o tocar fuera lo cierra, sin cambiar de página.
  - TalkBack anuncia el punto como acción "Nota". Las notas también aparecen en la lista de marcas y
    notas (RF-23), que se abre desde la barra.
  - En esa lista, una pulsación larga sobre una fila abre bajo ella un panel de texto plano, sin ventana ni
    animación (como al quitar un libro): "Editar nota" (solo si tiene nota), "Eliminar" y "Cancelar". Editar
    muestra un campo con la nota y "Guardar"; una nota no puede quedar vacía (para quitarla, se elimina) y un
    resaltado sí, lo que le quita la nota. Eliminar pide confirmación y no se puede deshacer. Atrás o
    "Cancelar" cierran el panel. TalkBack anuncia la pulsación larga como "Editar o eliminar".
- PDF con poco texto (probable escaneo, RF-06): al abrirlo, la barra de controles se muestra una vez, y cada vez que se vuelve a mostrar, con una línea en `textMuted` bajo los botones («Este PDF tiene poco texto: puede ser un escaneo y lo que se lee, estar incompleto.»). Sin icono, color ni animación; no bloquea la lectura.
  - Bajo el aviso, el botón «Ver el PDF original» abre el visor (D-40, RF-07): una pantalla aparte del lector, a la que solo se entra a mano desde el aviso. Muestra cada página del PDF tal cual, la mayor que cabe en la pantalla, sobre blanco (es el documento, no una imagen decorativa), con el indicador `3 / 20` del lector. Las páginas se pasan como en el lector: deslizar o tocar los bordes, con la misma opción de animación. Solo lectura: sin notas, selección, búsqueda ni zoom. Atrás vuelve al texto.

### Transición de página

- Deslizamiento horizontal tipo "cambio de escritorio" (la página saliente y la entrante se desplazan juntas), ~200–250 ms, curva suave.
- Opción "Sin animación". Respetar el ajuste del sistema de "Quitar animaciones".

### Lecturas

- Lista **finita** (las lecturas disponibles ahora, no un feed). Cada una: título, autor, duración (`8 min`), categoría.
- Sin "cargar más". Si no hay, mensaje breve: "No hay más lecturas por hoy."
- Marcar como leída desde el propio lector al terminar.

### Ajustes

- Lista plana de texto. Secciones: Lectura, Avisos, Contenido, Datos, Acerca de.
- Avisos: activar, número al día (0–4), horas, horario de silencio.
- Contenido: categorías (filosofía, ciencia), duraciones (5/10/20 min).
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
