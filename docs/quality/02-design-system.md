# Calidad 02 · Propuesta de sistema de diseño

Estado: **análisis cerrado** (issue #221). El dev eligió la dirección «Tonal» (D-44 a D-46 de [07-decisions.md](../07-decisions.md)): manda [04-design.md](../04-design.md) y el plan son los issues #227 a #254, no el §7. El inventario (§2) y la accesibilidad (§6.13) siguen siendo útiles · Alcance: solo análisis; no cambia código ni decisiones de producto.

Este documento propone un sistema de diseño (tokens, paleta, tipografía, componentes) y la UI «definitiva» de cada pantalla de D-TOX. Parte de lo que hay en el código (con `archivo:línea`) y de las restricciones de producto de [00-vision.md](../00-vision.md) y [04-design.md](../04-design.md), que **mandan**. Todo lo que roza una de esas restricciones aparece marcado como **decisión del dev** (§8), con pros y contras, nunca como hecho.

## 1. Resumen ejecutivo

- **Hoy**: la app ya cumple el espíritu del diseño (texto, sin acento, sin sombras, divisores finos, 3 temas validados con contraste WCAG). Pero el _sistema_ no existe: la paleta es un `data class` de 5 colores (`Color.kt:23-30`) y el resto son constantes `private` repetidas por archivo (`minimumTouchTarget = 48.dp` declarada 9 veces (10 con `noteDotTouchTarget`); `screenMargin = 24.dp` 5 veces), 8 botones de texto casi idénticos y 4 filas de lista casi iguales (§2.7).
- **Incoherencias con efecto visible**: el texto atenuado mide 14 sp en la biblioteca y otro tamaño en ajustes; el indicador `12 / 148` usa 11 sp; «deshabilitado» se pinta de dos maneras; las pantallas secundarias no tienen botón «Volver» salvo ajustes; ninguna pantalla marca sus títulos como encabezados para TalkBack; no hay anuncio de mensajes de error/estado.
- **Se propone** (§4-§6): (1) un `DTOXTheme` con cuatro grupos de tokens (color, tipografía, espaciado/táctil, movimiento) accesibles por `CompositionLocal`, sin librerías nuevas; (2) 11 componentes compartidos (`DTOXTextButton`, `DTOXListRow`, `DTOXInlinePanel`, `DTOXMessage`…) que sustituyen a los duplicados; (3) escala tipográfica de UI de 5 roles (14/16/18/22/26 sp); (4) un único token de color nuevo (`textDisabled`) y cero cambios de paleta en la recomendación; (5) UI de cada pantalla con cambios mínimos y localizados.
- **Paleta**: 3 alternativas (§4.1). Se recomienda **A «Continuidad»** (conservar Papel/Sepia/Noche, ya validados) y, opcionalmente, **C como cuarto tema «Contraste alto»**; B («Tinta neutra») no aporta lo bastante.
- **Plan** (§7): 20 issues pequeños en 5 fases; las fases 1-2 no cambian nada visible.
- **Decisiones que necesita del dev** (§8): 10, las más importantes: ¿se mantiene el _ripple_ de pulsación de Material (es una animación)? ¿se sube el texto de interfaz atenuado de 14 a 16 sp y el indicador de 11 a 14 sp? ¿se añade el tema opcional «Contraste alto»? ¿el botón «Texto» de la barra debe abrir un panel de texto en el lector en vez de los ajustes completos?
- **Límites**: no hay emulador; las capturas no existen. La UI se describe a partir del código y los contrastes se calculan con una fórmula propia (§3.1). Lo no comprobado se dice donde aparece (§9).

## 2. Inventario de hoy

Método: lectura de `ui/theme/`, `res/values/`, `res/values-night/`, todas las pantallas de `ui/` y `MainActivity.kt`. Rutas relativas a `app/src/main/java/dev/d1ito/dtox/` salvo `res/`. Los números de línea son los de `main` en el momento de redactar (commit `71b557f`).

### 2.1 Paletas y temas

| Qué                         | Dónde                                                                                     | Detalle                                                                                                                                                                                       |
| --------------------------- | ----------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `ReadingPalette`            | `ui/theme/Color.kt:22-30`                                                                 | `isDark`, `background`, `text`, `textMuted`, `divider`, `highlight`. Sin colores de acento, por diseño (`Color.kt:9`).                                                                        |
| Papel / Sepia / Noche       | `Color.kt:34-62`                                                                          | Valores idénticos a la tabla de [04-design.md](../04-design.md). `all` en `Color.kt:65` alimenta `ReadingPaletteContrastTest`.                                                                |
| Elección de tema            | `ui/theme/ThemeChoice.kt:19-26`                                                           | `SYSTEM` → Papel si claro / Noche si oscuro; `PAPER`, `SEPIA`, `NIGHT` explícitos (`ReadingTheme` en `domain/ReadingSettings.kt:7`).                                                          |
| Puente a Material 3         | `ui/theme/Theme.kt:62-90`                                                                 | Todos los roles de `ColorScheme` se rellenan con los 5 colores (`primary = text`, `surface* = background`, `outline* = divider`) para que ningún componente M3 invente un acento ni un tinte. |
| Color por defecto del texto | `Theme.kt:39`                                                                             | `LocalContentColor provides palette.text`: el texto sin color explícito usa `text`.                                                                                                           |
| Ventana de arranque         | `res/values/colors.xml:4`, `res/values-night/colors.xml:3`, `res/values/themes.xml:14-18` | `window_background` duplica a mano `Paper.background` / `Night.background` (comentado «must match»); `LaunchWindowColorTest` lo vigila.                                                       |
| Barras del sistema          | `ThemeChoice.kt:35-46`                                                                    | `WindowMatchesPalette` pinta la ventana y ajusta iconos claros/oscuros.                                                                                                                       |
| Contraste exigido por test  | `app/src/test/.../ReadingPaletteContrastTest.kt`                                          | `text` ≥ 7:1 y `textMuted` ≥ 4.5:1 sobre `background` y `highlight`, en todos los temas.                                                                                                      |

Observaciones:

- El estado «deshabilitado» **no es un token**: se pinta con `textMuted` (`NotePanel.kt:196`, `AnnotationRowPanel.kt:157`, `SettingsScreen.kt:300`, `ExportDataRows.kt:74`) o con el valor por defecto de `TextButton` de Material 3 cuando no se da color (`LibraryScreen.kt:188-199`, `Text` sin `color`). Un botón deshabilitado y un texto atenuado se ven igual en el primer caso (no se distinguen) y distinto en el segundo (incoherencia). El valor por defecto de M3 (opacidad sobre `onSurface`) es el de la librería; no lo he verificado ejecutando la app.
- La **selección de texto** se dibuja con el mismo `highlight` que un resaltado guardado (`ui/reader/PageTextSelection.kt:89`); no hay token propio ni diferencia visible entre «seleccionado» y «guardado» (la doc lo describe así: tocar alterna el sombreado).
- No hay indicador de **foco** propio (teclado, Switch Access, TalkBack con teclado): se usa el de Material 3 (no verificado).
- No se personaliza el _ripple_/indicación de pulsación (`grep -i ripple|indication` sin resultados): los `TextButton` y `clickable` muestran la indicación por defecto de Material 3. Esa indicación es una animación y la visión pide «sin animaciones salvo el cambio de página» (decisión D-02 de §8; no puedo verla sin emulador).

### 2.2 Tipografía

| Qué                              | Dónde                                                                                               | Detalle                                                                                                                                                                                                                                                      |
| -------------------------------- | --------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| Familias empaquetadas            | `ui/theme/Type.kt:18` (Libron), `:30` (OpenDyslexic), `:42` (IBM Plex Mono), `:55` (`fontFamilyOf`) | Regular, Italic, Bold, BoldItalic de cada una en `res/font/` (≈ 2,5 MiB en total: Libron 4 × ~225 KiB, OpenDyslexic 4 × ~210 KiB, Plex Mono 4 × ~175 KiB); nunca se sintetiza un peso (D-26).                                                                |
| Base y escala                    | `Type.kt:63-66`                                                                                     | `baseFontSize = 18.sp`, `readingLineHeight = 1.6.em`, H1 = ×1,4 (25,2 sp), H2 = ×1,2 (21,6 sp).                                                                                                                                                              |
| Roles mapeados                   | `Type.kt:77-103`                                                                                    | `titleLarge` (H1, `:94`), `titleMedium` (H2, `:95`), `titleSmall` (H3, `:96`), `bodyLarge` (párrafo, `:97`). El resto de roles **solo cambian la familia** y conservan el tamaño por defecto de Material 3 (p. ej. `bodyMedium` `:98`, `labelSmall` `:102`). |
| Misma familia en UI              | `Theme.kt:28-34`                                                                                    | `DTOXTheme(font = …)` aplica la fuente elegida a todos los roles; la UI y el lector comparten familia ([04-design.md](../04-design.md) §Tipografía).                                                                                                         |
| Tamaño y interlineado del lector | `domain/ReadingSettings.kt:45-46,50-61`                                                             | 14–28 sp (defecto 18) y 1,5–1,7 (defecto 1,6); márgenes `NARROW/NORMAL/WIDE` = 16/24/40 dp (`ui/reader/ReaderScreen.kt:158-164`).                                                                                                                            |

Tamaños de texto que se ven hoy en la interfaz (los tamaños `14`/`11` son los valores por defecto de Material 3 para `bodyMedium`/`labelSmall`, no sobrescritos; no los he medido en pantalla):

| Texto                                                      | Rol                                 | Tamaño efectivo | Dónde                                                                                                                                       |
| ---------------------------------------------------------- | ----------------------------------- | --------------- | ------------------------------------------------------------------------------------------------------------------------------------------- |
| Título de pantalla («Biblioteca», «Ajustes», «Capítulos»…) | `titleLarge`                        | 25,2 sp negrita | `LibraryScreen.kt:184-187`, `SettingsScreen.kt:108`, `ChapterList.kt:64-69`, `AnnotationListScreen.kt:90-95`, `BookSearchScreen.kt:105-110` |
| Título de sección de ajustes                               | `titleMedium`                       | 21,6 sp negrita | `SettingsScreen.kt:109-112`, `ReminderSettingsSection.kt:88`, `DataSettingsSection.kt:75`, `ContentSettingsSection.kt:64-67`                |
| Título de fila de libro, capítulo, nota                    | `bodyLarge`                         | 18 sp           | `LibraryScreen.kt:254-258`, `ChapterList.kt:100-106`, `AnnotationListScreen.kt:180-194`                                                     |
| Texto atenuado de la biblioteca (autor, avisos)            | `bodyMedium`                        | 14 sp (M3)      | `LibraryScreen.kt:266-273`                                                                                                                  |
| Texto atenuado de ajustes (`MutedText`)                    | sin estilo (el de `LocalTextStyle`) | no verificado   | `SettingsScreen.kt:305-308`                                                                                                                 |
| Mensaje vacío de «Marcas y notas»                          | `bodyLarge` atenuado                | 18 sp           | `AnnotationListScreen.kt:139-147`                                                                                                           |
| Mensaje «Sin resultados.»                                  | `bodyMedium` atenuado               | 14 sp           | `BookSearchScreen.kt:185-192`                                                                                                               |
| Mensaje de error del lector (`ReaderMessage`)              | sin estilo, atenuado                | no verificado   | `ReaderScreen.kt:353-356`                                                                                                                   |
| Indicador `12 / 148`                                       | `labelSmall`                        | 11 sp (M3)      | `ReadingProgressIndicator.kt:55-59`                                                                                                         |
| Aviso de PDF con poco texto                                | `bodyMedium` atenuado               | 14 sp           | `ReaderControlsBar.kt:132-137`                                                                                                              |

Conclusión: el mismo concepto («texto atenuado», «mensaje») tiene 3-4 tamaños distintos, y los dos más pequeños (14 y 11 sp) quedan por debajo de la lectura cómoda para un público que viene a reducir la fatiga visual (la guía fija 14 sp como mínimo solo para el _lector_, [04-design.md](../04-design.md) §Tipografía).

### 2.3 Espaciados, tamaños y formas

Constantes de layout (todas `private` por archivo salvo `SettingsScreen`):

| Valor | Nombre y dónde                                                                                                                                                                                                                                                                                                                                                                                                                          |
| ----- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 48 dp | `minimumTouchTarget` en `LibraryScreen.kt:60`, `AnnotationRowPanel.kt:31`, `HighlightAction.kt:23`, `AnnotationListScreen.kt:43`, `ChapterList.kt:36`, `BookSearchScreen.kt:62`, `ReaderControlsBar.kt:52`, `NotePanel.kt:44`, `SettingsScreen.kt:45` (`internal`); `noteDotTouchTarget` en `NoteDots.kt:43`; `chapterTurnPullDistance` en `ReaderGestures.kt:25` — **9 declaraciones de `minimumTouchTarget` y 2 más del mismo valor** |
| 24 dp | `screenMargin` en `LibraryScreen.kt:56`, `AnnotationListScreen.kt:39`, `ChapterList.kt:32`, `BookSearchScreen.kt:57`, `SettingsScreen.kt:41`; margen `NORMAL` del lector `ReaderScreen.kt:162`; `quoteIndent` `ReadingStyles.kt:42`                                                                                                                                                                                                     |
| 16 dp | `entrySpacing` `LibraryScreen.kt:57`; `noticeHorizontalPadding` `ReaderControlsBar.kt:41`; `panelPadding` `NotePanel.kt:43`; `listLevelIndent`/`minimumListMarkerGutter` `ReadingStyles.kt:43-44`; margen `NARROW` `ReaderScreen.kt:161`                                                                                                                                                                                                |
| 12 dp | `rowVerticalPadding` en `AnnotationListScreen.kt:40`, `ChapterList.kt:33`, `BookSearchScreen.kt:58`; `blockSpacing` `ReadingStyles.kt:40`                                                                                                                                                                                                                                                                                               |
| 8 dp  | `barHorizontalPadding` `ReaderControlsBar.kt:40`; literal `8.dp` `ReaderControlsBar.kt:136`; `panelVerticalPadding` `AnnotationRowPanel.kt:30`; `fieldVerticalPadding` `BookSearchScreen.kt:59`                                                                                                                                                                                                                                         |
| 20 dp | `settingSpacing` `SettingsScreen.kt:42` (única aparición: no encaja en una escala 4/8)                                                                                                                                                                                                                                                                                                                                                  |
| 32 dp | `pageVerticalMargin` en `ReaderScreen.kt:56` y `OriginalPdfScreen.kt:43`; `headingOneSpacing` `ReadingStyles.kt:38`                                                                                                                                                                                                                                                                                                                     |
| 40 dp | margen `WIDE` `ReaderScreen.kt:163`                                                                                                                                                                                                                                                                                                                                                                                                     |
| 6 dp  | `listItemSpacing` `ReadingStyles.kt:41`; `noteDotGap` `NoteDots.kt:40`                                                                                                                                                                                                                                                                                                                                                                  |
| 4 dp  | `buttonHorizontalPadding` `ReaderControlsBar.kt:48` (pensado para que quepan 6 botones en 360 dp, ver `:43-47`)                                                                                                                                                                                                                                                                                                                         |
| otros | `noteDotRadius = 2.dp` `NoteDots.kt:37`; `dividerThickness = 1.dp` `HighlightAction.kt:25`; `readingTextMaxHeight = 240.dp` `NotePanel.kt:45`; `readingColumnMaxWidth = 600.dp` `ReaderScreen.kt:59`                                                                                                                                                                                                                                    |

- **Escala de hecho**: 2, 4, 6, 8, 12, 16, 20, 24, 32, 40, 48, 240, 600. No hay escala nombrada.
- Los valores de `ReadingStyles.kt:38-44` (`blockSpacing`, `listItemSpacing`, `headingSpacing`…) **no son de interfaz**: se usan para medir y para dibujar las páginas, y de ellos depende la paginación y su caché (`pagination/PageCache.kt`, D-31). Un sistema de diseño no debe tocarlos sin un issue específico y sin invalidar la caché (§7, riesgo R1).
- **Formas**: no hay formas redondeadas, sombras, elevaciones ni bordes (coherente con [04-design.md](../04-design.md) §Principios 5). Los únicos «contornos» son líneas: `HorizontalDivider` de 1 dp en `divider` (`LibraryScreen.kt:221,262`, `ChapterList.kt:107`, `AnnotationListScreen.kt:172`, `BookSearchScreen.kt:226`, `ReaderControlsBar.kt:110`, `NotePanel.kt:97`, `HighlightAction.kt:103`) y subrayado de campo en `text` (`BookSearchScreen.kt:161`, `NotePanel.kt:145`, `AnnotationRowPanel.kt:110`).

### 2.4 Movimiento

Una sola animación, la del cambio de página: `PAGE_TURN_MILLIS = 225` (`ReaderScreen.kt:54`) con `FastOutSlowInEasing` (`ui/reader/PageTurnAnimation.kt:43-45`, `ReaderGestures.kt:64-67`), desactivable en ajustes y por el ajuste del sistema «Quitar animaciones» (`PageTurnAnimation.kt:12-41`). El visor de PDF la reutiliza (`ui/pdf/OriginalPdfScreen.kt:102-112`). Barras y paneles aparecen y desaparecen sin animación (`ReaderControlsBar.kt:75-77`, `NotePanel.kt:67`). Excepciones sin cubrir por la regla: la indicación de pulsación de Material (§2.1) y, posiblemente, el cursor y el teclado del sistema (no controlables).

### 2.5 Pantallas y su composición actual

La navegación es por booleanos en `MainActivity.kt`, sin librería de navegación: `settingsVisible` (`:216,219`), `chaptersVisible`, `searchVisible`, `originalVisible` (`:376-378`) y la lista de marcas (`AnnotationListHost`, `:326`).

| Pantalla                    | Archivo                                                                                                                                                                         | Composición hoy                                                                                                                                                                                                                                                                                                                                                                                                                              |
| --------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Biblioteca                  | `ui/library/LibraryScreen.kt:116-137`                                                                                                                                           | Columna con margen 24: título `titleLarge`; botones de texto «Añadir libro», «Buscar libros ahora» (si hay carpetas), «Ajustes»; mensaje atenuado; lista de libros (título `bodyLarge`, autor atenuado, «Ya no está en su carpeta», divisor). Vacío: frase atenuada `:132`. **No muestra el progreso** (`31 %`) que sí prevé [04-design.md](../04-design.md) §Biblioteca: `LibraryEntry` no lo lleva (`data/storage/LibraryIndex.kt:26-34`). |
| Quitar libro                | `LibraryScreen.kt:204-236`                                                                                                                                                      | Pulsación larga → bajo la fila: pregunta (`bodyMedium`), «Cancelar»/«Quitar» a la derecha, divisor; sin ventana. Atrás lo cierra (`:151`).                                                                                                                                                                                                                                                                                                   |
| Lector                      | `ui/reader/ReaderScreen.kt:85-117,172-180`                                                                                                                                      | Pantalla completa de texto: fondo `background`, columna ≤ 600 dp, márgenes 16/24/40 y 32 dp arriba/abajo, `BasicText` por fragmento (`PageContent.kt:67`). Sin título ni cromo. Indicador `12 / 148` centrado en el margen inferior.                                                                                                                                                                                                         |
| Barra de controles          | `ui/reader/ReaderControlsBar.kt:87-112`                                                                                                                                         | Toque central → barra sobre la parte superior: fila de botones de texto «Volver · Capítulos · Texto · Buscar · Marcar/Marcada · Notas» (desplazable en horizontal si no caben, `:166-190`), línea divisoria; se oculta a los 4 s (`:38,95-98`). **«Texto» abre los ajustes completos**, no un panel de texto (`MainActivity.kt:480`). Aviso de PDF con poco texto + «Ver el PDF original» (`:127-150`).                                      |
| Selección y resaltado       | `ui/reader/HighlightAction.kt:65-99`, `PageTextSelection.kt:89-97`                                                                                                              | Franja con «Resaltar» y «Nota» alineadas a la derecha, fondo `background`, divisor del lado del texto; selección dibujada con `highlight`.                                                                                                                                                                                                                                                                                                   |
| Nota (punto y panel)        | `ui/reader/NoteDots.kt:37-43`, `NotePanel.kt:82-199`                                                                                                                            | Punto `·` (radio 2 dp) en `textMuted`, zona de 48 dp; panel inferior plano: divisor, texto de la nota (≤ 240 dp, desplazable) o editor multilínea con subrayado, «Cancelar»/«Guardar».                                                                                                                                                                                                                                                       |
| Lista de capítulos          | `ui/reader/ChapterList.kt:50-109`                                                                                                                                               | Título `titleLarge` con 24 dp de margen vertical; filas de 48 dp mín., capítulo actual en negrita con prefijo `· ` y `selected` para TalkBack (`:39,95,101-103`).                                                                                                                                                                                                                                                                            |
| Búsqueda en el libro        | `ui/reader/BookSearchScreen.kt:97-228`                                                                                                                                          | Título; campo de una línea con subrayado, foco al abrir (`:119-163`); resultados: capítulo atenuado + extracto con la coincidencia en negrita; nota «Sin resultados» o «solo los primeros N» atenuada.                                                                                                                                                                                                                                       |
| Lista de marcas y notas     | `ui/reader/AnnotationListScreen.kt:66-219`                                                                                                                                      | Título; acciones (exportar); filas: tipo y capítulo atenuados, extracto entre « » (máx. líneas), nota; pulsación larga → panel de texto bajo la fila (`AnnotationRowPanel.kt:46-160`: Editar nota / Eliminar / Cancelar; editor; confirmación).                                                                                                                                                                                              |
| Ajustes                     | `ui/settings/SettingsScreen.kt:86-124`                                                                                                                                          | Columna desplazable, margen 24 y separación 20: botón «Volver», título, secciones Lectura, Contenido, Avisos, Datos y «Acerca de» (`titleMedium`). Controles: `ChoiceSetting` (opciones de texto en `FlowRow`, la elegida en negrita, `:231-260`), `StepperSetting` (− valor +, `:263-303`), `TimeInput` de M3 (`ReminderSettingsSection.kt:187-208`).                                                                                       |
| Acerca de y licencias       | `ui/settings/AboutScreen.kt:77-161`                                                                                                                                             | Misma columna que ajustes (`PlainScrollingScreen`, `:120-133`): «Volver», título, secciones y entradas como `TextAction`; licencia completa en `Text` simple.                                                                                                                                                                                                                                                                                |
| Visor del PDF original      | `ui/pdf/OriginalPdfScreen.kt:66-156`                                                                                                                                            | Fondo `background`, `HorizontalPager` con la página renderizada a la mayor escala posible y 32 dp arriba/abajo, indicador `3 / 20` reutilizado (`:114`); fallo: `ReaderMessage` (`:90,140`). Sin botón «Volver» en pantalla (solo atrás del sistema, `:71`).                                                                                                                                                                                 |
| Estados vacíos y de error   | `LibraryScreen.kt:132`, `AnnotationListScreen.kt:139-147`, `BookSearchScreen.kt:185-192`, `ReaderScreen.kt:146,353-356`, `OriginalPdfScreen.kt:90,140`, `SettingsScreen.kt:113` | Una frase atenuada cada uno, cada uno con su tamaño y su sitio. Ninguno se anuncia como región viva para TalkBack.                                                                                                                                                                                                                                                                                                                           |
| Pantalla «Lecturas» (RF-35) | —                                                                                                                                                                               | **No existe todavía** (no hay ruta en `MainActivity.kt`); [04-design.md](../04-design.md) §Lecturas la describe. Este documento solo deja sitio al diseño (§6.12).                                                                                                                                                                                                                                                                           |

### 2.6 Accesibilidad hoy

- Zonas táctiles: todos los controles declaran `sizeIn(min = 48.dp)` explícitamente (valor repetido; Material 3 ya tiende a imponerlo, no verificado en la versión del BOM `2026.02.01`, `gradle/libs.versions.toml:10`).
- Semántica existente: `selected` en capítulo actual (`ChapterList.kt:95`) y en las opciones de ajustes (`SettingsScreen.kt:248`, `ContentSettingsSection.kt:111`); `contentDescription` en −/+ (`SettingsScreen.kt:294`), hora (`ReminderSettingsSection.kt:175`), quitar carpeta (`DataSettingsSection.kt:101`), campo de búsqueda (`BookSearchScreen.kt:139`), indicador de progreso (`ReadingProgressIndicator.kt:64`) y página del PDF (`OriginalPdfScreen.kt:152`); etiqueta de pulsación larga en filas (`LibraryScreen.kt:249`, `AnnotationListScreen.kt:162`).
- **Falta**: ningún `heading()` (búsqueda `heading()` sin resultados en `ui/`): TalkBack no puede saltar de título en título en biblioteca, ajustes ni lista de capítulos; los títulos del texto del libro (H1-H3 en `PageContent.kt:67`) tampoco; ningún `liveRegion` para mensajes («No se pudo guardar», «Sin resultados», mensajes de importación, `LibraryScreen.kt:201`, `SettingsScreen.kt:113`); sin botón «Volver» visible en capítulos, búsqueda, marcas y visor del PDF (solo atrás del sistema, `MainActivity.kt:389,399`) mientras ajustes y «Acerca de» sí lo tienen (`SettingsScreen.kt:107`, `AboutScreen.kt:84`).
- Tests de interfaz (`app/src/androidTest/.../ui/`: `LibraryContentTest`, `ReaderControlsTest`, `SettingsContentTest`, `OriginalPdfScreenTest`…) existen, pero **la CI solo ejecuta `lintDebug testDebugUnitTest`** (`.github/workflows/pr-checks.yml:110`): no protegen en CI las migraciones de pantalla (§7, riesgo R2).
- El issue #119 («revisión de accesibilidad: TalkBack, zonas táctiles y escala de fuente», RNF-07) está **pendiente**: ver §6.13 para cómo encaja.

### 2.7 Duplicados y componentes casi iguales

| Concepto                 | Variantes encontradas                                                                                                                                                                                                                                                                                                                                       | Diferencias reales                                                                                                                                                                                                      |
| ------------------------ | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Botón de texto           | `ControlTextButton` (`ReaderControlsBar.kt:217`), `TextAction` (`SettingsScreen.kt:128`), `ConfirmationButton` (`LibraryScreen.kt:226`), `EditorButton` (`NotePanel.kt:184`), `PanelButton` (`AnnotationRowPanel.kt:145`), `BarAction` (`HighlightAction.kt:89`), `StepButton` (`SettingsScreen.kt:282`), `TextButton` sueltos (`LibraryScreen.kt:188-199`) | Todos: `TextButton` + `sizeIn(48)` + `Text` color `text`. Solo difieren en: padding interno (`ReaderControlsBar.kt:48` = 4 dp), `maxLines=1` (`:231`), color de deshabilitado (§2.1), negrita (`BookmarkButton.kt:24`). |
| Opciones de ajuste       | `ChoiceSetting` (`SettingsScreen.kt:232`) y `MultipleChoiceSetting` (`ContentSettingsSection.kt:95`)                                                                                                                                                                                                                                                        | Casi idénticos (`FlowRow` de `TextButton`, elegido en negrita y `selected`); cambia solo selección simple/múltiple.                                                                                                     |
| Fila de lista            | `BookRow` (`LibraryScreen.kt:240`), `ChapterRow` (`ChapterList.kt:84`), `AnnotationRowItem` (`AnnotationListScreen.kt:151`), `ResultRow` (`BookSearchScreen.kt:199`)                                                                                                                                                                                        | Mismo patrón (columna, `heightIn(48)`, `HorizontalDivider`); difieren en separación (la biblioteca usa `Spacer` de 16 dp + `spacedBy(16)`, las demás 12 dp de relleno) y en pulsación larga.                            |
| Panel inline             | `RemoveConfirmation` (`LibraryScreen.kt:205`), `AnnotationRowPanel` (`AnnotationRowPanel.kt:46`), `NotePanel` (`NotePanel.kt:82`), `HighlightBar` (`HighlightAction.kt:66`)                                                                                                                                                                                 | Mismo lenguaje (fondo `background`, divisor, botones de texto a la derecha, sin ventana) implementado cuatro veces.                                                                                                     |
| Campo de texto           | `UnderlinedField` (`BookSearchScreen.kt:146`), `NoteField` (`NotePanel.kt:156`), `NoteEditor` (`AnnotationRowPanel.kt:91`)                                                                                                                                                                                                                                  | `BasicTextField` + cursor `text` + subrayado `text`; sólo cambian relleno y alturas.                                                                                                                                    |
| Texto atenuado / mensaje | `MutedText` en `LibraryScreen.kt:267` (privada, `bodyMedium`) y `SettingsScreen.kt:306` (`internal`, sin estilo), `NoAnnotations` (`AnnotationListScreen.kt:140`), `ReaderMessage` (`ReaderScreen.kt:353`)                                                                                                                                                  | Tamaños distintos (§2.2).                                                                                                                                                                                               |
| Encabezado de pantalla   | Título suelto en cada pantalla (§2.2) con relleno distinto: `padding(vertical = 24)` en capítulos/marcas/búsqueda, dentro del `spacedBy(20)` en ajustes, sin relleno propio en biblioteca.                                                                                                                                                                  | Sin componente común; sin `heading()`; botón «Volver» solo en ajustes y «Acerca de».                                                                                                                                    |
| Dos paletas de «activo»  | Seleccionado = negrita + `text` (`SettingsScreen.kt:253-254`, `ContentSettingsSection.kt:114-115`); capítulo actual = negrita + prefijo `· ` (`ChapterList.kt:101-103`); marcada = negrita (`BookmarkButton.kt:24`)                                                                                                                                         | Tres maneras de decir «activo» sin color: negrita, negrita + punto, negrita; solo el capítulo actual lleva marca no tipográfica (útil contra daltonismo/negrita poco visible).                                          |

## 3. Principios de diseño: qué significa «calmado» en decisiones concretas

Derivados de [00-vision.md](../00-vision.md) (§Principios 1-3, anti-características) y [04-design.md](../04-design.md) (§Principios visuales). Cada principio acaba en una regla comprobable.

| #   | Principio                            | Regla concreta                                                                                                                                                                                                                      |
| --- | ------------------------------------ | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| P1  | El texto es el protagonista          | El lector no tiene cromo permanente; todo control aparece bajo demanda y desaparece sin animación. En listas, el título del elemento es lo más grande; lo secundario va atenuado y más pequeño, pero **nunca** por debajo de 14 sp. |
| P2  | Jerarquía por tamaño, peso y espacio | Solo Regular y Bold (D-26). Máximo 5 tamaños de interfaz. Sin color de acento: «activo», «error» y «seleccionado» se expresan con peso, prefijo de texto o posición, **nunca solo con color**.                                      |
| P3  | Quietud                              | Una sola animación: el cambio de página (225 ms, desactivable). Cualquier otra transición (aparecer, deslizar, desvanecer, indicación de pulsación) es decisión explícita del dev (D-02).                                           |
| P4  | Poco estímulo                        | Sin sombras, elevaciones, degradados, esquinas redondeadas, iconos decorativos ni imágenes en el lector. Líneas de 1 dp para separar; si el espacio basta, sin línea.                                                               |
| P5  | Un lugar para cada cosa              | Un componente por concepto (un botón de texto, una fila, un panel, un mensaje). Una constante por valor (un 48 dp, un margen de pantalla).                                                                                          |
| P6  | Accesible por defecto                | Zonas táctiles ≥ 48 dp; texto ≥ 4,5:1 (AA) y el de lectura ≥ 7:1 (AAA); todo texto escala con `sp`; títulos con semántica de encabezado; mensajes de estado anunciados; orden de foco = orden visual.                               |
| P7  | Honestidad y sin presión             | Mensajes de error y estado en frases breves, neutras, sin exclamaciones ni urgencia; sin contadores, rachas ni progreso que culpabilice (progreso solo `31 %`/`12 / 148` tenue).                                                    |
| P8  | Resiliencia                          | Ningún estado depende de un color, de una animación ni de un gesto sin alternativa; los gestos tienen etiqueta de acción para TalkBack (p. ej. pulsación larga `LibraryScreen.kt:249`).                                             |
| P9  | Una sola familia tipográfica         | La fuente elegida para leer es la de toda la app ([04-design.md](../04-design.md) §Tipografía); no se propone fuente de interfaz distinta.                                                                                          |

## 4. Tokens propuestos

### 4.1 Color

#### Método de contraste

Fórmula WCAG 2.x: para cada canal sRGB `c/255`, `lin = c ≤ 0,03928 ? c/12,92 : ((c+0,055)/1,055)^2,4`; `L = 0,2126·R + 0,7152·G + 0,0722·B`; `ratio = (L_claro + 0,05) / (L_oscuro + 0,05)`. Calculado con un script Python propio (fuera del repo) cuyos valores para los temas actuales **coinciden con la tabla validada de [04-design.md](../04-design.md)** (15,66 / 12,41 / 13,19 para `text`/`background`, etc.), lo que valida el método. Umbrales: AA ≥ 4,5:1 (texto normal), AAA ≥ 7:1, texto grande y componentes de interfaz ≥ 3:1 (WCAG 1.4.11 / 1.4.3).

#### Tokens de color

| Token (hoy → propuesta)    | Papel     | Sepia     | Noche     | Uso                                                                                        |
| -------------------------- | --------- | --------- | --------- | ------------------------------------------------------------------------------------------ |
| `background`               | `#F7F5EF` | `#F1E9D2` | `#0F0F0E` | fondo de pantalla, página, barras y paneles (sin elevación: todas las superficies son una) |
| `text`                     | `#1C1C1A` | `#2B261B` | `#D9D6CC` | texto corriente, botones, subrayado de campo, indicador de foco                            |
| `textMuted`                | `#676661` | `#635B48` | `#96948A` | autor, aviso, indicador de página, hint, texto secundario                                  |
| `textDisabled` (**nuevo**) | `#8C8B84` | `#857D68` | `#6E6C64` | acciones no disponibles (`enabled = false`); sustituye a `textMuted` y al alfa de M3       |
| `divider`                  | `#DEDBD2` | `#D6CCB0` | `#2A2926` | líneas finas decorativas                                                                   |
| `highlight`                | `#E9E4D2` | `#E0D4AE` | `#2E2D27` | resaltados guardados **y** selección temporal (se mantiene igual: ver D-03)                |

Estado de foco: anillo de 2 dp en `text` (contraste ≥ 12:1 sobre `background`, supera el 3:1 exigido a componentes). Error: **sin color propio**; se expresa con el texto en `text` (no atenuado), un prefijo hablado por TalkBack y `liveRegion` (§5, `DTOXMessage`). Selección de texto del lector: igual que `highlight` (la selección sigue siendo reversible y desaparece al tocar).

Tabla de contraste calculada (ratio sobre `background` salvo indicación; AA = 4,5, AAA = 7):

| Par                           | Papel | Sepia | Noche | Estado                                                                                                            |
| ----------------------------- | ----- | ----- | ----- | ----------------------------------------------------------------------------------------------------------------- |
| `text` / `background`         | 15,66 | 12,41 | 13,19 | AAA                                                                                                               |
| `text` / `highlight`          | 13,40 | 10,17 | 9,50  | AAA                                                                                                               |
| `textMuted` / `background`    | 5,28  | 5,55  | 6,30  | AA                                                                                                                |
| `textMuted` / `highlight`     | 4,52  | 4,55  | 4,54  | AA (margen 0,02-0,05)                                                                                             |
| `textDisabled` / `background` | 3,14  | 3,38  | 3,65  | no exigido (control inactivo, WCAG 1.4.3) pero distinguible de `textMuted` (5,28 / 5,55 / 6,30) y legible (≥ 3:1) |
| `divider` / `background`      | 1,27  | 1,32  | 1,32  | decorativo                                                                                                        |
| `highlight` / `background`    | 1,17  | 1,22  | 1,39  | decorativo                                                                                                        |

Nota: `textMuted` sobre `highlight` pasa por 0,02-0,05 (4,52 / 4,55 / 4,54): `ReadingPaletteContrastTest` ya lo protege; no se debe tocar ningún valor sin recalcular.

#### Alternativas de paleta y estilo

| Alternativa                                                             | Qué cambia                                                                                                                                                                                                                                                                                                                                                                     | Pros                                                                                                                                                                                                                                      | Contras                                                                                                                                                                                                                                                                                                                     |
| ----------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **A · Continuidad** (recomendada)                                       | Conserva Papel/Sepia/Noche tal cual; solo añade `textDisabled`.                                                                                                                                                                                                                                                                                                                | Cero riesgo visual y de re-validación; los tests de contraste existentes siguen siendo la fuente de verdad; coherente con la tabla ya aprobada en [04-design.md](../04-design.md) (#118).                                                 | `divider` (≈ 1,3:1) sigue siendo muy tenue: casi invisible para baja visión; margen estrecho en `textMuted`/`highlight`.                                                                                                                                                                                                    |
| **B · Tinta neutra**                                                    | Papel `#F2F2EE`/`#181818`, muted `#5E5E5A`, divider `#D8D8D2`, highlight `#E3E3DB`; Sepia `#EDE6D6`/`#252320`, muted `#5A5548`; Noche `#141414`/`#DCDCD6`, muted `#9A9A94`. Contrastes `text/background` 15,82 / 12,61 / 13,38; `textMuted/background` 5,80 / 5,97 / 6,51; `textMuted/highlight` 5,05 / 4,99 / 4,75.                                                           | Menos amarillo, más cercano al gris de tinta electrónica; `textMuted` sobre `highlight` sube de 4,52 a 5,05 (más margen). Mismo espíritu.                                                                                                 | Cambia la identidad aprobada («papel cálido») sin un problema medido que lo justifique; hay que revalidar y actualizar tests y [04-design.md](../04-design.md); los usuarios con tema fijado verían un cambio inesperado.                                                                                                   |
| **C · Contraste reforzado** (como 4.º tema opcional, no como sustituto) | Papel `#FBFAF6`/`#000000`, muted `#4A4945`, divider `#C9C6BB`, highlight `#E6E0C8`; Sepia `#F3EAD0`/`#1A160C`, muted `#4E4733`, divider `#C4B890`; Noche OLED `#000000`/`#EDEBE3`, muted `#ADABA1`, divider `#3A3935`, highlight `#2B2A24`. `text/background` 20,11 / 15,03 / 17,59; `textMuted/background` 8,63 / 7,69 / 9,12 (AAA); `divider/background` 1,64 / 1,65 / 1,82. | `textMuted` en AAA en todos los temas; divisores visibles para baja visión; la Noche OLED ya estaba prevista en [04-design.md](../04-design.md) §Temas («permite probar `#000000`»); mejor para baja visión y pantallas con mucho brillo. | Texto `#000000` sobre `#FBFAF6` y 20:1 deslumbra más; choca con «se evitan el blanco y el negro puros» ([04-design.md](../04-design.md)); añade un valor a `ReadingTheme` y su persistencia (comprobar `domain/ReadingSettings.kt` y el formato de ajustes antes) y a la pantalla de ajustes; no se ve en el emulador aquí. |

**Recomendación**: **A** como base del sistema (menor riesgo, ya validada) más **C como opción** «Contraste alto» detrás de la decisión D-04, porque responde a la necesidad real de accesibilidad (RNF-07) sin tocar los temas por defecto. **B** se descarta salvo que el dev quiera cambiar el carácter cromático: el beneficio (margen de 0,5 en un par de textos) no compensa el coste. Todas las alternativas respetan «sin acento»; ninguna añade color.

### 4.2 Tipografía

Se mantiene Libron (por defecto), OpenDyslexic y IBM Plex Mono, una sola familia en toda la app, empaquetadas sin modificar (D-13, D-37, D-38, [04-design.md](../04-design.md) §Tipografía). No se propone fuente nueva de interfaz ni librería de fuentes (`ui-text-google-fonts`/descargables implicarían red y no encajan con RNF-02).

Escala de interfaz propuesta, en `sp` (escala con la fuente del sistema), solo Regular/Bold, familia elegida:

| Rol (`DTOXTheme.type.…`) | Hoy                             | Propuesta | Peso    | Interlineado | Uso                                                                 |
| ------------------------ | ------------------------------- | --------- | ------- | ------------ | ------------------------------------------------------------------- |
| `title`                  | `titleLarge` 25,2 sp            | **26 sp** | Bold    | 1,3          | título de pantalla                                                  |
| `section`                | `titleMedium` 21,6 sp           | **22 sp** | Bold    | 1,3          | sección de ajustes, título de panel                                 |
| `body`                   | `bodyLarge` 18 sp               | **18 sp** | Regular | 1,5          | título de fila, botones, mensajes, campos                           |
| `meta`                   | `bodyMedium` 14 sp / sin estilo | **16 sp** | Regular | 1,4          | autor, capítulo, tipo de marca, ayuda, avisos (siempre `textMuted`) |
| `caption`                | `labelSmall` 11 sp              | **14 sp** | Regular | 1,3          | indicador de página `12 / 148`, `31 %` en la biblioteca             |

- Tamaños de texto del **lector** (14–28 sp, 1,5–1,7) siguen en ajustes del usuario; `ReadingStyles` no cambia (§2.3).
- Efecto en el tamaño de fuente grande del sistema: todo está en `sp`; con 130-200 % los títulos pueden ocupar varias líneas (se permite; no se recorta `maxLines` salvo en el extracto de las marcas, `EXCERPT_MAXIMUM_LINES`, y en los botones de la barra, que se desplazan, `ReaderControlsBar.kt:152-160`).
- Tabla de roles de Material 3 que se siguen rellenando (para `TimeInput` y otros componentes M3 aún usados): `titleLarge←title`, `titleMedium←section`, `bodyLarge←body`, `bodyMedium←meta`, `labelSmall←caption`; resto igual que hoy.
- Todo el texto de interfaz con tamaño < 16 sp (`caption`) va en `textMuted` y nunca lleva acción.

### 4.3 Espaciado

Escala nombrada (`DTOXTheme.spacing`), múltiplos de 4 dp:

| Token     | Valor | Sustituye                                                                                                                                      |
| --------- | ----- | ---------------------------------------------------------------------------------------------------------------------------------------------- |
| `xSmall`  | 4 dp  | `buttonHorizontalPadding` (`ReaderControlsBar.kt:48`), `noteDotGap` (6 → 4 solo en interfaz, el punto es dibujo del lector: no tocar sin test) |
| `small`   | 8 dp  | `barHorizontalPadding`, literal 8, `panelVerticalPadding`, `fieldVerticalPadding`                                                              |
| `medium`  | 12 dp | `rowVerticalPadding` (×3)                                                                                                                      |
| `large`   | 16 dp | `entrySpacing`, `noticeHorizontalPadding`, `panelPadding`                                                                                      |
| `xLarge`  | 24 dp | `screenMargin` (×5)                                                                                                                            |
| `xxLarge` | 32 dp | `pageVerticalMargin` (×2) — solo para el lector/visor                                                                                          |

`settingSpacing` (20 dp, `SettingsScreen.kt:42`) se normaliza a `large` (16) o `xLarge` (24); propuesta: **24** entre bloques de ajustes y 16 dentro de un bloque (hoy todos 20). Cambio visual leve (+4 dp entre bloques). Margen horizontal de pantalla: 24 dp; margen del lector: 16/24/40 (ajuste del usuario, `ReaderScreen.kt:158-164`, no cambia). Ancho máximo de lectura: 600 dp (`ReaderScreen.kt:59`, token `readingColumnMaxWidth`).

### 4.4 Formas y líneas

| Token       | Valor                    | Nota                                                                      |
| ----------- | ------------------------ | ------------------------------------------------------------------------- |
| `shape`     | `RectangleShape` en todo | Sin esquinas redondeadas, sin elevación, sin sombra (se fija el contrato) |
| `hairline`  | 1 dp                     | divisores (`divider`) y subrayados de campo (`text`)                      |
| `focusRing` | 2 dp en `text`           | solo aparece con foco por teclado/Switch Access                           |
| `noteDot`   | radio 2 dp, zona 48 dp   | ya existente (`NoteDots.kt:37,43`); se mantiene                           |

### 4.5 Zonas táctiles

`DTOXTheme.touch.minimum = 48.dp` (una sola declaración, sustituye las 9 de §2.3) y `DTOXTheme.touch.minimumGap = 8.dp` entre dos acciones adyacentes. Regla de oro de P6: toda acción tiene ≥ 48 × 48 dp de zona táctil aunque su texto sea menor (el `TextButton` ya lo cumple; los `clickable` de fila, también). Los botones de una fila de la barra de controles no pueden perder su separación al cambiar el relleno (`ReaderControlsBar.kt:43-48`; con 6 botones en 360 dp el ancho útil es la limitación).

### 4.6 Movimiento

`DTOXTheme.motion`: `pageTurnMillis = 225` (hoy `PAGE_TURN_MILLIS`, `ReaderScreen.kt:54`) y `pageTurnEasing = FastOutSlowInEasing`; nada más. Se mantiene el respeto al ajuste del sistema «Quitar animaciones» (`PageTurnAnimation.kt:12-41`). **Indicación de pulsación**: opciones en D-02 (mantener _ripple_ de M3, quitarlo y mostrar pulsación estática, o quitarlo sin sustituto).

## 5. Catálogo de componentes y su implementación en Compose

Sin librerías nuevas: todo con `androidx.compose.foundation` y `ui` ya incluidos (`app/build.gradle.kts:163-175`); `material3` se queda solo para lo que no se sustituye (`TimeInput`, `MaterialTheme` como puente; hoy es una dependencia ya existente). Todos en `ui/theme/` (tokens) y `ui/components/` (componentes); ningún componente declara colores ni medidas propios, solo lee `DTOXTheme`.

### 5.1 Tokens como objetos y `CompositionLocal`

Idea (no es código a copiar; los nombres son propuesta):

```kotlin
object DTOXTheme {
    val colors: DTOXColors @Composable @ReadOnlyComposable get() = LocalDTOXColors.current // hoy ReadingPalette + textDisabled
    val type: DTOXType @Composable @ReadOnlyComposable get() = LocalDTOXType.current
    val spacing: DTOXSpacing get() = DTOXSpacing           // constantes, no cambian por tema
    val touch: DTOXTouch get() = DTOXTouch
    val motion: DTOXMotion get() = DTOXMotion
}
```

- `DTOXColors` = el actual `ReadingPalette` (`Color.kt:22-30`) renombrado + `textDisabled`; `ReadingPalettes.all` se mantiene (los tests de contraste lo usan). Transición: `DTOXTheme.palette` (`Theme.kt:51`) sigue existiendo como alias hasta migrar todas las pantallas.
- `DTOXType` se construye en `typographyOf(fontFamily)` (`Type.kt:77`) y se provee con `staticCompositionLocalOf` como el color; `MaterialTheme.typography` se rellena desde él (puente).
- `DTOXSpacing`, `DTOXTouch` y `DTOXMotion` son `object` con `val` en `Dp`/`Int`: no dependen del tema, así que no hace falta `CompositionLocal` (sin estado global mutable).
- Tests unitarios: contraste (ya), escala de espaciado (todo múltiplo de 4), `touch.minimum == 48.dp`, roles tipográficos con la familia elegida (existe `TypographyTest`).

### 5.2 Catálogo

| Componente                                                                                           | Estados / variantes                                                                                                                                          | Sustituye a                                                                                                                                    | Notas de implementación                                                                                                                                                                                                  |
| ---------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `DTOXTextButton(label, onClick, enabled, emphasis, singleLine)`                                      | normal · deshabilitado (`textDisabled`) · activo/«elegido» (`emphasis = Selected`: negrita + `semantics { selected }`) · pulsado (D-02) · foco (anillo 2 dp) | `ControlTextButton`, `TextAction`, `ConfirmationButton`, `EditorButton`, `PanelButton`, `BarAction`, `StepButton`, `TextButton` sueltos (§2.7) | `Modifier.clickable(role = Role.Button)` + `sizeIn(min = touch.minimum)`; `Text(type.body, color según estado)`. `singleLine = true` para la barra (hoy `maxLines=1`, `softWrap=false`, `ReaderControlsBar.kt:231-233`). |
| `DTOXChoice<T>(label, options, selected, onSelect)` y `DTOXMultiChoice`                              | elegido (negrita + `text`), no elegido (`textMuted`), deshabilitado                                                                                          | `ChoiceSetting`, `MultipleChoiceSetting`, opciones Sí/No de `switchLabels` (`SettingsScreen.kt:69`)                                            | Etiqueta `meta` + `FlowRow` de `DTOXTextButton(emphasis)`; `selectableGroup()` para que TalkBack anuncie «elemento 2 de 4».                                                                                              |
| `DTOXStepper(label, value, onStep)`                                                                  | − deshabilitado, + deshabilitado                                                                                                                             | `StepperSetting`, `StepButton` (`SettingsScreen.kt:264,282`)                                                                                   | Los símbolos `−`/`+` en `title`; `contentDescription` «Reducir X»/«Aumentar X» (ya existen strings).                                                                                                                     |
| `DTOXListRow(title, meta, overline, onClick, onLongClick, longClickLabel, selected)` + `DTOXDivider` | normal · pulsada (D-02) · seleccionada (negrita + prefijo opcional `· `) · con panel abierto                                                                 | `BookRow`, `ChapterRow`, `AnnotationRowItem`, `ResultRow`                                                                                      | `combinedClickable` + `heightIn(min = 48)` + `padding(vertical = spacing.medium)` + divisor al final; `mergeDescendants` para que TalkBack lea la fila entera.                                                           |
| `DTOXInlinePanel(content)`                                                                           | abierto (nunca animado)                                                                                                                                      | `RemoveConfirmation`, `AnnotationRowPanel` (marco), `NotePanel` (marco), marco de `HighlightBar`                                               | `Column` con fondo `background` y `DTOXDivider` en el borde del lado del contenido; sin sombra ni velo; `BackHandler` opcional. Ayudantes: `DTOXInlineConfirmation(question, confirmLabel, cancelLabel)`.                |
| `DTOXControlsBar(actions, notice)`                                                                   | visible/oculta (sin animación), con y sin aviso, con fila desplazable                                                                                        | `ReaderControlsBar` y `ControlButtons`/`NoticeLine`                                                                                            | Mantiene la lógica de ocultado a los 4 s (`READER_CONTROLS_AUTO_HIDE`) y la fila desplazable; solo cambia los botones por `DTOXTextButton`.                                                                              |
| `DTOXProgressLabel(text)`                                                                            | visible/oculto (ajuste)                                                                                                                                      | `ChapterPageIndicator` (`ReadingProgressIndicator.kt:47`)                                                                                      | `caption` en `textMuted`; no captura punteros (se mantiene `:41`).                                                                                                                                                       |
| `DTOXMessage(text, kind, action)`                                                                    | `Empty` · `Info` · `Error`                                                                                                                                   | `MutedText`, `NoAnnotations`, `ReaderMessage`, mensajes de importación/guardado                                                                | `meta` para `Info`; `body` para `Empty` y `Error`; `Error` en `text` (no atenuado), prefijo hablado «Error:», `liveRegion = Polite`. Sin icono ni color.                                                                 |
| `DTOXTextField(value, hint, singleLine)`                                                             | vacío (hint `textMuted`) · con texto · foco (subrayado a 2 dp) · deshabilitado                                                                               | `UnderlinedField`/`SearchField`, `NoteField`, `NoteEditor`                                                                                     | `BasicTextField` + `DTOXDivider` en `text`; `contentDescription` del hint como hoy (`BookSearchScreen.kt:139`).                                                                                                          |
| `DTOXScreen(title, onBack, scrolls, content)` y `DTOXSectionTitle(text)`                             | con y sin «Volver»; con y sin scroll                                                                                                                         | Columna base de las 6 pantallas (`fillMaxSize`+`background`+`safeDrawing`+margen) y los títulos sueltos                                        | Aplica `heading()` al título y a las secciones; «Volver» es `DTOXTextButton` solo en pantallas secundarias (D-07). `LazyColumn` en listas.                                                                               |
| `DTOXTimeInput`                                                                                      | normal · edición                                                                                                                                             | `TimeEditor`/`TimeSetting` (`ReminderSettingsSection.kt`)                                                                                      | Mantiene `TimeInput` de M3 (no hay alternativa en foundation); solo cambia los botones.                                                                                                                                  |

Reglas de contrato: (1) ningún componente usa `MaterialTheme.colorScheme.*` directamente; (2) ninguno anima nada propio; (3) cada uno declara su `semantics` (rol, `selected`, `heading`, `liveRegion`) en un único lugar.

## 6. UI de cada pantalla

Convenciones: `[Texto]` botón de texto; `────` divisor de 1 dp; `····` texto atenuado; `margin = 24`. «Cambia» indica diferencia con hoy; sin etiqueta, igual.

### 6.1 Biblioteca

```
┌───────────────────────────────┐
│ Biblioteca                    │  title 26 sp, heading()
│ [Añadir libro] [Ajustes]      │  fila de [Texto] (hoy en columna)
│ ···· mensaje de estado ····   │  DTOXMessage, liveRegion
│                               │
│ Crimen y castigo              │  body 18
│ ···· Fiódor Dostoyevski · 31 %│  meta 16  — CAMBIA: progreso tenue
│ ──────────────────────────────│
│ Meditaciones                  │
│ ···· Marco Aurelio · 4 %      │
│ ──────────────────────────────│
└───────────────────────────────┘
```

- **Cambia**: botones en una fila (menos altura de cromo), `meta` de 16 sp, progreso `31 %` (prometido en [04-design.md](../04-design.md); requiere un dato que `LibraryEntry` no tiene hoy: issue aparte), título con `heading()`, mensaje con `liveRegion`. Vacío: «Aún no hay libros…» + `[Añadir libro]` debajo del texto.
- Pulsación larga → `DTOXInlinePanel` bajo la fila (igual que hoy, `LibraryScreen.kt:204-236`); acción TalkBack «Quitar de la biblioteca».
- Orden de foco: título → botones → libros (orden visual).

### 6.2 Lector (página)

Sin cambios visuales: texto sobre `background`, columna ≤ 600 dp, indicador `12 / 148` en `caption` tenue (**cambia**: 11 → 14 sp). Los H1-H3 del libro llevan `heading()` para TalkBack (**cambia**, invisible). Márgenes y espaciados del texto: no se tocan (R1).

### 6.3 Barra de controles

```
┌─────────────────────────────────────────────┐
│ [Volver][Capítulos][Texto][Buscar][Marcar][Notas] │  una fila, desplazable
│ ···· Este PDF tiene poco texto: …           │  solo con aviso
│ [Ver el PDF original]                       │
│ ────────────────────────────────────────────│
└─────────────────────────────────────────────┘
```

- **Cambia**: sólo la implementación (un `DTOXTextButton`); el aspecto es el mismo. Relleno horizontal interno de 4 dp y `SpaceBetween` se mantienen.
- Pregunta de producto (D-06): «Texto» hoy abre los **ajustes completos** (`MainActivity.kt:480`) y sustituye al lector; [04-design.md](../04-design.md) habla de «ajustes de texto». Alternativa: panel `DTOXInlinePanel` en la parte inferior del lector con solo tema, fuente, tamaño, interlineado y márgenes; los cambios repaginan (RF-11) y exigen conservar la posición (ya se hace con el ancla, `ReaderScreen.kt:68-72`).
- Foco: Volver → Capítulos → Texto → Buscar → Marcar → Notas → aviso → «Ver el PDF original».

### 6.4 Selección, resaltado y notas

Sin cambios visuales. Franja «Resaltar · Nota» y panel de nota con `DTOXInlinePanel`/`DTOXTextButton`. El punto `·` de nota: acción TalkBack «Nota» (está en [04-design.md](../04-design.md); su implementación no la he podido ver en `NoteDots.kt`, comprobar en #119).

### 6.5 Lista de capítulos

```
┌───────────────────────────────┐
│ [Volver]                      │  CAMBIA: botón visible (D-07)
│ Capítulos                     │  title, heading()
│ · Capítulo 1: …               │  actual: negrita + «· »
│ ──────────────────────────────│
│ Capítulo 2: …                 │
└───────────────────────────────┘
```

Cambia: botón «Volver» (consistencia con ajustes), `DTOXListRow`, 24 dp de margen alrededor del título como hoy.

### 6.6 Búsqueda en el libro

Igual que hoy (título, campo subrayado con foco, filas con capítulo `meta` + extracto con la coincidencia en negrita). **Cambia**: botón «Volver», `DTOXMessage(Info)` para «Sin resultados.» con `liveRegion` (hoy 14 sp sin anuncio), subrayado del campo a 2 dp con foco.

### 6.7 Lista de marcas y notas

Igual: fila = tipo y capítulo (`meta`) + extracto + nota. **Cambia**: «Volver»; mensaje vacío unificado (`DTOXMessage(Empty)`); panel de fila con `DTOXInlinePanel`; botón «Exportar» (de `AnnotationExportAction`) como `DTOXTextButton`.

### 6.8 Ajustes

```
┌───────────────────────────────┐
│ [Volver]                      │
│ Ajustes                       │  title
│ Lectura                       │  section, heading()
│   Tema   ···· (meta)          │
│   [Sistema][Papel][Sepia][Noche]  elegido en negrita
│   Tamaño del texto            │
│   [−] 18 [+]                  │
│ Contenido / Avisos / Datos / Acerca de │ section
└───────────────────────────────┘
```

**Cambia**: `section` 22 sp con `heading()`; separación 24 entre bloques y 16 dentro; `DTOXChoice`/`DTOXMultiChoice`/`DTOXStepper` compartidos; mensajes de «No se pudo guardar» con `liveRegion`; fila «Contraste alto» entre los temas si se aprueba D-04.

### 6.9 Acerca de y licencias

Igual que ahora con `DTOXScreen` y `DTOXListRow` para cada atribución (hoy `TextAction`, `AboutScreen.kt:157`); licencia completa en `body` con scroll, sin cambios.

### 6.10 Visor del PDF original

Sin cambios de composición (sobre `background`, indicador `3 / 20`, páginas renderizadas). **Cambia**: el indicador sube a 14 sp (componente compartido) y el fallo usa `DTOXMessage(Error)`. No se añade botón «Volver» ni otro cromo: [04-design.md](../04-design.md) dice «Atrás vuelve al texto» y el visor es solo lectura (D-07 lo excluye a propósito).

### 6.11 Estados vacíos y de error

| Contexto                      | Frase actual / propuesta                                                            | Componente                   | Cambia                               |
| ----------------------------- | ----------------------------------------------------------------------------------- | ---------------------------- | ------------------------------------ |
| Biblioteca vacía              | «Aún no hay libros. Añade un EPUB, TXT o Markdown para empezar.» (`strings.xml:15`) | `DTOXMessage(Empty)` + botón | tamaño `body`, acción a continuación |
| Marcas y notas vacías         | «Este libro aún no tiene marcas ni notas.» (`strings_annotations_list.xml`)         | `DTOXMessage(Empty)`         | tamaño unificado                     |
| Sin resultados                | «Sin resultados.»                                                                   | `DTOXMessage(Info)`          | `meta` 16 sp, `liveRegion`           |
| Capítulo/PDF no disponible    | «No se pudo mostrar este capítulo.», «No se pudo abrir el PDF original.»            | `DTOXMessage(Error)`         | `text` (no atenuado), `liveRegion`   |
| Error de guardado/importación | mensajes de `LibraryMessage`/`settings_save_failed`                                 | `DTOXMessage(Error)`         | `liveRegion`                         |

Todas las frases siguen siendo breves, neutras, en español y sin exclamaciones (P7).

### 6.12 Lecturas (RF-35, futura)

Aún no existe. Diseño previsto con los mismos componentes: lista **finita** de `DTOXListRow` (título; `meta` «Autor · 8 min · categoría»), sin «cargar más»; vacío: `DTOXMessage(Empty)` «No hay más lecturas por hoy.» (texto de [04-design.md](../04-design.md) §Lecturas). Se diseña en su propio issue cuando exista la pantalla.

### 6.13 Accesibilidad transversal y #119

Reglas del sistema que sostienen RNF-07 y que #119 (revisión con TalkBack, 48 dp y escala de fuente) deberá verificar:

- **TalkBack**: `heading()` en `title`, `section` y H1-H3 del libro; `selectableGroup` en opciones; `selected` donde ya existe; `liveRegion` en `DTOXMessage`; etiquetas de acción de pulsación larga ya presentes (`LibraryScreen.kt:249`, `AnnotationListScreen.kt:162`); acción «Nota» del punto (§6.4); botón «Volver» visible en pantallas secundarias (D-07).
- **Escala de fuente**: probar 100/130/200 %; la barra de controles se desplaza en vez de partir etiquetas (`ReaderControlsBar.kt:152-160`); filas con altura mínima, no fija; evitar `maxLines` salvo extractos.
- **Contraste**: ya cubierto por `ReadingPaletteContrastTest`; añadir `textDisabled` ≥ 3:1 y, si se aprueba, el tema «Contraste alto» con `textMuted` ≥ 7:1.
- **Foco/teclado**: anillo de 2 dp (§4.4); orden de foco = orden visual (documentado por pantalla en §6.1-6.10).
- **Sugerencia sobre #119**: ejecutarlo **dos veces**: una ahora (línea base, antes de migrar; sus hallazgos alimentan la fase 3) y otra tras la fase 4. Hoy depende de #65 y menciona «lecturas», que no existe.

## 7. Plan de implementación

Reglas: un issue = una responsabilidad, ≤ ~150 líneas y ≤ 5 archivos (cuando se pueda); cada slug es propuesta. «Visible» indica si cambia lo que ve la persona usuaria. Los issues de la fase 3 son ~1 pantalla por issue para que cada migración sea revisable y reversible.

| #   | Fase | Slug propuesto                                        | Responsabilidad (una frase)                                                                                       | Depende de | Riesgo | Visible | Tests que la protegen                                                                                         |
| --- | ---- | ----------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------- | ---------- | ------ | ------- | ------------------------------------------------------------------------------------------------------------- |
| 1   | 0    | `DTOX(docs)/record_design_decisions`                  | Registrar en `docs/07-decisions.md` y `docs/04-design.md` las decisiones D-01…D-10 tomadas por el dev.            | decisiones | Bajo   | no      | Prettier; revisión                                                                                            |
| 2   | 1    | `DTOX(refactor)/add_spacing_touch_motion_tokens`      | Crear `DTOXSpacing`, `DTOXTouch`, `DTOXMotion` (objetos de constantes) con test de escala.                        | 1          | Bajo   | no      | test unitario nuevo (todo múltiplo de 4; `minimum == 48`)                                                     |
| 3   | 1    | `DTOX(feat)/add_text_disabled_color_token`            | Añadir `textDisabled` a `ReadingPalette` y a `ReadingPaletteContrastTest` (≥ 3:1 y distinto de `textMuted`).      | 1          | Bajo   | no      | `ReadingPaletteContrastTest` ampliado                                                                         |
| 4   | 1    | `DTOX(feat)/add_ui_type_roles`                        | Añadir la escala de 5 roles (`title`…`caption`) a `Type.kt` mapeada a Material y proveída por `CompositionLocal`. | 1          | Medio  | no      | `TypographyTest` ampliado (familia y pesos por rol); revisión visual en emulador por el dev                   |
| 5   | 2    | `DTOX(feat)/add_dtox_text_button`                     | Crear `DTOXTextButton` (estados, 48 dp, `semantics`) sin usarlo aún.                                              | 2, 3       | Bajo   | no      | test de Compose del componente (androidTest) + unitario de estilos                                            |
| 6   | 2    | `DTOX(feat)/add_dtox_list_row_and_divider`            | Crear `DTOXListRow` y `DTOXDivider` con pulsación larga etiquetada.                                               | 2, 4, 5    | Bajo   | no      | androidTest del componente                                                                                    |
| 7   | 2    | `DTOX(feat)/add_dtox_message_component`               | Crear `DTOXMessage` (`Empty`/`Info`/`Error`) con `liveRegion`.                                                    | 3, 4       | Bajo   | no      | androidTest (semántica `liveRegion`)                                                                          |
| 8   | 2    | `DTOX(feat)/add_dtox_inline_panel_and_field`          | Crear `DTOXInlinePanel`, `DTOXInlineConfirmation` y `DTOXTextField`.                                              | 5, 7       | Medio  | no      | androidTest                                                                                                   |
| 9   | 2    | `DTOX(feat)/add_dtox_screen_and_choice`               | Crear `DTOXScreen`, `DTOXSectionTitle`, `DTOXChoice`, `DTOXMultiChoice` y `DTOXStepper`.                          | 5, 6, 7    | Medio  | no      | androidTest                                                                                                   |
| 10  | 3    | `DTOX(refactor)/use_design_system_in_library`         | Migrar `LibraryScreen` a los componentes y tokens (botones en fila, `meta` 16 sp).                                | 5-9        | Medio  | **sí**  | `LibraryContentTest`, `LibraryFolderScanContentTest`, `LibraryViewModelTest`; captura PR                      |
| 11  | 3    | `DTOX(refactor)/use_design_system_in_chapters_search` | Migrar `ChapterList` y `BookSearchScreen` (botón «Volver», `DTOXMessage`).                                        | 5-9        | Bajo   | **sí**  | `ChapterListTest`, `BookSearchScreenTest`                                                                     |
| 12  | 3    | `DTOX(refactor)/use_design_system_in_annotations`     | Migrar `AnnotationListScreen`, `AnnotationRowPanel` y `AnnotationExportAction`.                                   | 5-9        | Medio  | **sí**  | `AnnotationListScreenTest`, `AnnotationListRowsTest`                                                          |
| 13  | 3    | `DTOX(refactor)/use_design_system_in_settings`        | Migrar `SettingsScreen` y secciones (Contenido, Avisos, Datos) a `DTOXChoice`/`DTOXStepper`/`DTOXScreen`.         | 5-9        | Medio  | **sí**  | `SettingsContentTest`, `ContentSettingsSectionTest`, `ReminderSettingsSectionTest`, `DataSettingsContentTest` |
| 14  | 3    | `DTOX(refactor)/use_design_system_in_about`           | Migrar `AboutScreen`.                                                                                             | 9          | Bajo   | no      | `AboutScreenTest`, `AttributionsTest`                                                                         |
| 15  | 3    | `DTOX(refactor)/use_design_system_in_reader_controls` | Migrar `ReaderControlsBar`, `BookmarkButton`, `HighlightBar` y `NotePanel`.                                       | 5, 8       | Medio  | no      | `ReaderControlsTest`, `ReaderBookmarkTest`, `PageTextSelectionTest`, `HighlightBarPlacementTest`              |
| 16  | 3    | `DTOX(refactor)/use_design_system_in_pdf_viewer`      | Migrar `OriginalPdfScreen`, `ReaderMessage` e indicador a 14 sp.                                                  | 7, 4       | Bajo   | **sí**  | `OriginalPdfScreenTest`, `ReadingProgressIndicatorTest`, `ChapterPageLabelTest`                               |
| 17  | 4    | `DTOX(feat)/mark_headings_for_talkback`               | Aplicar `heading()` a títulos de pantalla, secciones y H1-H3 del libro.                                           | 9, 15      | Bajo   | no      | androidTest de semántica por pantalla                                                                         |
| 18  | 4    | `DTOX(test)/review_accessibility_with_talkback`       | **#119 (existente)**: pasada con TalkBack, 48 dp y fuente 130/200 % tras la migración.                            | 10-17      | —      | no      | recorrido manual; hallazgos como issues                                                                       |
| 19  | 5    | `DTOX(feat)/add_high_contrast_theme`                  | (solo si D-04 = sí) Tema «Contraste alto» con test de contraste ≥ 7:1 en `textMuted`.                             | 3, 13      | Medio  | **sí**  | `ReadingPaletteContrastTest`, `ThemeChoiceTest`, `ReadingSettingsTest`                                        |
| 20  | 5    | `DTOX(feat)/add_text_settings_panel_in_reader`        | (solo si D-06 = sí) Panel de ajustes de texto dentro del lector.                                                  | 8, 15      | Alto   | **sí**  | `ReaderFontChangeTest`, `ReadingSettingsViewModelTest`, `ReaderControlsTest`                                  |

Fuera de este plan (necesitan su propio análisis): progreso `31 %` en la biblioteca (dato nuevo en `LibraryEntry`/`library.json`, [02-data-formats.md](../02-data-formats.md)), pantalla «Lecturas» (RF-35), cambio de espaciados de `ReadingStyles` (paginación).

### Riesgos

- **R1 · Paginación y caché.** Los valores de `ReadingStyles.kt:38-44` y la tipografía del lector determinan las páginas (D-31). Los tokens de interfaz **no deben** aplicarse al texto del lector; si un día se unifican, hay que invalidar `PageCache`.
- **R2 · Tests de interfaz fuera de CI.** `pr-checks.yml:110` ejecuta solo `lintDebug testDebugUnitTest`; los `androidTest` que protegen cada pantalla no corren en CI. Mitigación: el dev ejecuta los androidTest del issue en emulador antes de mergear (y la PR lleva captura, regla del proyecto).
- **R3 · Sin emulador aquí.** Los tamaños (14/16/22/26 sp) y los espaciados se justifican por código y por contraste, no por prueba visual; los issues 4, 10 y 13 exigen revisar en emulador con fuente grande.
- **R4 · Material 3 como puente.** Mientras se use `TimeInput` y `MaterialTheme`, el comportamiento por defecto de M3 (indicación de pulsación, estados) sigue ahí; sustituir los botones elimina la mayoría, no todo.
- **R5 · Cambio de tamaño de `meta`/`caption`.** Subir 14→16 y 11→14 sp añade altura a listas y barra; en 360 dp y fuente 200 % puede obligar a más scroll. Mitigación: desplazamiento ya previsto; D-05 permite quedarse en 14.

## 8. Decisiones que necesita del dev

Las marcadas ⚑ tocan una restricción de producto de [00-vision.md](../00-vision.md)/[04-design.md](../04-design.md) y requieren tu visto bueno explícito.

| #      | Decisión                                                                                               | Opciones (la primera, recomendada)                                                                                                                                                                                                                                                    |
| ------ | ------------------------------------------------------------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| D-01   | Paleta base                                                                                            | **A Continuidad** (+ `textDisabled`) · B Tinta neutra · C Contraste reforzado como sustituto (§4.1).                                                                                                                                                                                  |
| D-02 ⚑ | Indicación de pulsación (hoy el _ripple_ de Material 3, una animación)                                 | (a) **Pulsado estático**: sin _ripple_, fondo `highlight` mientras se pulsa (sin animar) → cumple «sin animaciones salvo el cambio de página»; (b) conservar el _ripple_ (retroalimentación habitual de Android, una excepción más); (c) sin ninguna indicación (peor accesibilidad). |
| D-03   | Selección temporal vs resaltado guardado                                                               | **Mismo sombreado** (hoy, `PageTextSelection.kt:89`) · sombreado distinto para la selección (más token, más estímulo).                                                                                                                                                                |
| D-04 ⚑ | Tema opcional «Contraste alto» (alternativa C; negro `#000000` solo en OLED y texto casi negro)        | **Sí, como 4.º tema opcional** · no (solo A). Toca «se evitan blanco y negro puros» y añade un valor persistido a `ReadingTheme`.                                                                                                                                                     |
| D-05   | Tamaños de interfaz: `meta` 14 → 16 sp y `caption` 11 → 14 sp                                          | **Subirlos** (§4.2) · mantener 14/11 y solo unificar roles.                                                                                                                                                                                                                           |
| D-06 ⚑ | Botón «Texto»: abrir ajustes completos (hoy) o un panel de texto dentro del lector                     | Mantener los ajustes completos (hoy; no toca nada) · **panel inline en el lector** (no sale del texto; alinea con [04-design.md](../04-design.md); es el issue 20, riesgo alto).                                                                                                      |
| D-07   | Botón «Volver» visible en capítulos, búsqueda, marcas y notas (no en el visor del PDF ni en el lector) | **Sí** (consistencia con ajustes; ayuda a TalkBack y a quien no usa gestos) · no (solo atrás del sistema, hoy).                                                                                                                                                                       |
| D-08   | Escala de espaciado: `settingSpacing` 20 → 24 entre bloques y 16 dentro de ellos                       | **Normalizar a 4/8/12/16/24/32** · mantener 20 como excepción.                                                                                                                                                                                                                        |
| D-09   | Errores sin color                                                                                      | **Texto en `text` (no atenuado) + prefijo hablado «Error:» + `liveRegion`** · seguir con atenuado.                                                                                                                                                                                    |
| D-10   | Sustituir `TextButton` de Material 3 por `DTOXTextButton` propio (foundation, sin librerías nuevas)    | **Sí** (control total de indicación, estados y 48 dp) · conservar `TextButton` y solo fijar colores.                                                                                                                                                                                  |

No se propone ninguna librería ni plugin nuevos (sin evaluar licencias): las fuentes ya están empaquetadas (D-13, D-37, D-38) y no se necesitan iconos (la regla es «iconos solo funcionales y de trazo fino, o texto» y hoy no hay ninguno).

## 9. Qué no he podido comprobar

- **No hay emulador**: la UI se ha reconstruido leyendo composables, `ui/theme/` y `res/`; no hay capturas y no he visto cómo se pinta ningún estado (pulsado, foco, deshabilitado, tamaño de fuente grande).
- Los tamaños de `bodyMedium` (14 sp) y `labelSmall` (11 sp) son los valores por defecto de Material 3 al no estar sobrescritos en `Type.kt:98,102`; no he leído el código de la versión del BOM `2026.02.01`.
- Si el `TextButton` de Material 3 ya impone 48 dp de zona táctil y qué indicación/alfa usa al deshabilitar, **no verificado** (se hace explícito el 48 dp en todos los botones).
- La semántica del punto de nota («Nota» para TalkBack) y el orden real de foco no están revisados; son parte de #119.
- Los contrastes son cálculos propios; los de los temas actuales coinciden con la tabla validada (#118). Los valores de `textDisabled`, de la alternativa B y de la C son **propuestas calculadas, no probadas con personas ni en pantalla**.
- No he comprobado cómo se persiste `ReadingTheme` (para D-04/issue 19); hay que revisarlo antes de añadir un valor.
