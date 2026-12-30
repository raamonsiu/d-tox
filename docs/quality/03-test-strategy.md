# 03 · Estrategia de tests

Estado: propuesta (issue #222). Es un documento de análisis: no cambia código, tests ni dependencias. Cifras medidas el 2026-12-30 sobre `main` (`71b557f`); lo que no se pudo medir se marca como **no medido**. Las decisiones que necesitan al dev están en el [§8](#8-decisiones-que-necesita-del-dev-y-riesgos).

## 1. Resumen ejecutivo

- **Estado:** 128 archivos de test (103 JVM + 25 instrumentados) con **632 `@Test` JVM** (640 casos al expandir el parametrizado del corpus) y **96 instrumentados**. `./gradlew testDebugUnitTest` se ejecuta en 1 min 25 s en frío (los tests en sí suman 1,8 s): 640 casos, **3 fallan, 9 se saltan**. Los 3 fallos son del entorno (root), no del código ([§6](#6-problemas-del-entorno-y-tests-frágiles)).
- **Lo sólido:** dominio, parsers, paginador, formatos de datos y ViewModels tienen cobertura de comportamiento y buenos casos de error (corrupción, versión nueva, escritura atómica, ZIP malicioso).
- **Hueco 1 · CI no ejecuta ni compila los 96 tests instrumentados.** Solo corre `lintDebug testDebugUnitTest ktlintCheck detekt` (`.github/workflows/pr-checks.yml:110-113`); la tarea `compileDebugAndroidTestKotlin` no está en el grafo. Un cambio de API puede romper los 25 archivos sin que CI lo note.
- **Hueco 2 · Los 9 tests del corpus grande nunca corren en CI** (`assumeTrue` en `EpubCorpusTest.kt:56`): los EPUB no están versionados y CI no ejecuta `make corpus`. Tampoco hay ningún test de extremo a extremo con un EPUB real.
- **Hueco 3 · Sin trazabilidad ni medición:** no hay cobertura de código, ni vínculo test↔requisito, ni tests de rendimiento (RNF-04), accesibilidad (RNF-07) o ajustes de manifiesto/tamaño (RNF-02, RNF-08, RNF-09). El APK debug pesa 23,6 MB frente al límite de 25 MB (RNF-09).
- **Hueco 4 · v2 casi no es probable todavía:** `data/feed` tiene tests, pero no está conectado a la app (ni `AppContainer` ni UI, ni planificador de avisos); los criterios de #117 solo se pueden automatizar en su parte de datos.
- **Hacer primero (sin librerías, ≤ 5 archivos cada uno):** 1) compilar los instrumentados en CI; 2) arreglar los 3 tests que dependen de no ser root; 3) etiquetar tests con RF/RNF y generar la matriz; 4) tests de formatos «golden» y de interrupción de escritura; 5) un flujo importar→leer→anotar→exportar en JVM. Después, decidir emulador en CI y cobertura ([§5](#5-ejecutar-los-instrumentados-en-ci-y-medir-cobertura)).

## 2. Inventario real

### 2.1 Tests por paquete

Recuento de `@Test` con `grep` y de casos ejecutados con los XML de `app/build/test-results/testDebugUnitTest` (94 clases; los 9 archivos restantes de `src/test` son fakes y fixtures).

| Paquete (`dev.d1ito.dtox.…`) | Archivos JVM | `@Test` JVM | Fallos | Saltados | Instrumentados (archivos / `@Test`) |
| ---------------------------- | -----------: | ----------: | -----: | -------: | ----------------------------------: |
| (raíz: `AppContainer`)       |            2 |           4 |      0 |        0 |                               1 / 1 |
| `data.export`                |            6 |          34 |      0 |        0 |                                   – |
| `data.feed`                  |            6 |          40 |      0 |        0 |                                   – |
| `data.importing`             |           24 |         152 |      0 |        9 |                               1 / 4 |
| `data.pdf`                   |            1 |           6 |      0 |        0 |                               1 / 5 |
| `data.storage`               |           17 |         111 |      3 |        0 |                                   – |
| `domain` (+ `domain.feed`)   |           10 |          88 |      0 |        0 |                                   – |
| `pagination`                 |            6 |          48 |      0 |        0 |                                   – |
| `ui.library`                 |            1 |          11 |      0 |        0 |                              2 / 14 |
| `ui.pdf`                     |            – |           – |      – |        – |                               1 / 3 |
| `ui.reader`                  |           17 |          77 |      0 |        0 |                             11 / 37 |
| `ui.settings`                |            9 |          48 |      0 |        0 |                              8 / 32 |
| `ui.theme`                   |            4 |          13 |      0 |        0 |                                   – |
| **Total**                    |      **103** |     **632** |  **3** |    **9** |                         **25 / 96** |

Los 640 casos son los 632 `@Test` menos 1 (`EpubCorpusTest`) más sus 9 parámetros. El código de producción tiene 136 archivos `.kt` en `app/src/main`.

### 2.2 Calidad de los tests

- **Prueban comportamiento, no implementación.** Los nombres describen el efecto observable (`corruptFile_isSetAsideAndReadsAsNoData`, `oneCorruptBookFile_rejectsTheWholeZip_writingNothing`) y las aserciones miran estado y archivos resultantes. No se usa ninguna librería de mocks (`mockk`/`mockito` no están en `libs.versions.toml`): solo fakes escritos a mano.
- **Fakes y fixtures existentes:** `FakeDocumentTree`, `FakeWatchedFolderStore`, `FakeWatchedFolderDocuments`, `FakeFeedServer`/`FakeResponse` (servidor HTTP local real), `InMemoryBookDataStore`, `RecordingLibraryIndex`, `EpubTestArchives` (construye EPUB en memoria), `ImportFixtures`, `TestReaderViewModel`/`SampleBookLoader`. Los tests de escritura usan `TemporaryFolder` y el `SyncedAtomicFileWriter` real, lo cual es lo correcto para RNF-06.
- **Duplicación de helpers:** hay 21 `private fun anchor(` repetidos en 21 archivos de test, 5 `private fun identifier(` y `FakeMeasurer`/`CountingMeasurer` privados dentro de `PaginatorTest`/`CachingPaginatorTest`. Los fixtures no se comparten con los instrumentados: `PageTextSelectionTest` vuelve a definir `anchor`.
- **Tiempo:** `ReadingProgressKeeper` y `ReaderAnnotations` reciben un `Clock` inyectado (los tests pasan `Clock.systemUTC()`, no uno fijo). No se detectaron `Thread.sleep` ni `delay` en `src/test` ni `src/androidTest`. La única medición de tiempo es informativa (`EpubCorpusTest` imprime `bestMs`, no afirma nada).
- **No hay `kotlinx-coroutines-test`:** `testImplementation` solo tiene JUnit (`app/build.gradle.kts:176`). Las corrutinas se controlan con `Dispatchers.Unconfined`, `CompletableDeferred` y `runBlocking`, que funciona pero no permite controlar tiempo virtual.
- **El paginador JVM no mide texto real.** `PaginatorTest` usa un `FakeMeasurer` (línea 212); la medición real (`ComposeBlockMeasurer`) solo se ejercita en `PageContentFitTest`, instrumentado.
- **Sin mapa de cobertura por línea:** no hay JaCoCo; la tabla siguiente es una heurística por nombres, no una medición. Clases de producción sin ninguna referencia en tests (comprobado con `grep`): `ReaderGestures` (toque en bordes y cambio de capítulo), `NoteDots`, `NotePanel`, `AnnotationRowPanel`, `AnnotationExportAction`, `SavedReaderState`, `ContentResolverDocumentTree` (el SAF real), `LineCollectingStripper`, `MainActivity` (518 líneas, solo conectado a mano). Varias se ejercitan de forma indirecta a través de pantallas instrumentadas; solo JaCoCo lo confirmaría.

### 2.3 El corpus (`app/src/test/resources/corpus/`)

- `manifest.json` lista 23 entradas: **10 versionadas** (76 KB en total: 4 TXT, 1 MD, 3 EPUB deliberadamente malformados, 2 PDF mínimos) y **13 descargables** (9 EPUB, 1 TXT, 3 PDF; 22,7 MB en total, el Mahabharata ocupa 11 MB) con `sha256`, licencia y qué cubren.
- `make corpus` (`scripts/corpus.sh`) descarga con User-Agent identificable, pausa entre descargas y verifica `sha256` con escritura atómica. `downloads/` está en `.gitignore`.
- Lo que se usa: `EpubCorpusTest` (parametrizado, solo EPUB descargables, 9 casos que se saltan sin descarga), `EpubBookParserRobustnessTest` y `ParsedBookCacheTest` (EPUB malformados versionados) y `PdfBoxTextExtractorInstrumentedTest` (los 2 PDF versionados, solo en dispositivo). **Los 4 TXT y el MD versionados no los referencia ningún test** (`grep` de `corpus/files` en `src/test` y `src/androidTest`), y los 3 PDF y el TXT descargables tampoco tienen test de corpus.
- **Riesgo:** de las 9 URLs de EPUB, 4 apuntan a `web.archive.org`, 4 a `github.com` y 1 a `archive.org`; si un origen cambia o desaparece, el checksum falla y el test se vuelve inútil. No hay EPUB «típico» versionado y pequeño que garantice un recorrido real en CI.

### 2.4 Cómo corre hoy CI

| Workflow / job                  | Qué hace                                                                               | Qué NO cubre                                                                                                  |
| ------------------------------- | -------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------- |
| `pr-checks.yml` · `conventions` | Slug de PR/rama/commits; `VERSION` intacto; etiquetas `version:*`                      | –                                                                                                             |
| `pr-checks.yml` · `approvals`   | Exige `deps-approved` si cambian `libs.versions.toml` o cualquier `build.gradle(.kts)` | Se dispara también con cambios que no añaden librerías (p. ej. configurar JaCoCo): hay que prever la etiqueta |
| `pr-checks.yml` · `format`      | Prettier fijo                                                                          | –                                                                                                             |
| `pr-checks.yml` · `semgrep`     | `p/security-audit`, `p/kotlin`, `.semgrep/`                                            | –                                                                                                             |
| `pr-checks.yml` · `android`     | `lintDebug testDebugUnitTest ktlintCheck detekt` (JDK 21, `ubuntu-latest`)             | Instrumentados (ni compilan), corpus descargable, cobertura, `assembleDebug`/`assembleRelease`, tamaño de APK |
| `version-bump.yml`              | Sube `VERSION` al mergear                                                              | –                                                                                                             |
| `scripts/test-version.sh`       | Tests del script de versión                                                            | **No lo ejecuta ningún workflow** (solo la skill `check`, a mano): `grep` en `.github/` sin resultados        |

Solo hay disparador `pull_request`: no hay ejecución en `main` ni programada (nocturna). Los hooks locales (`pre-commit`) no ejecutan tests.

Medido en este entorno: `testDebugUnitTest` 1 min 25 s; `compileDebugAndroidTestKotlin` 23 s con el proyecto ya configurado; `assembleDebug` no se cronometró (APK generado correctamente). Los tiempos de CI en GitHub **no se midieron**.

## 3. Matriz de trazabilidad

Leyenda: ✅ cubierto con tests automáticos; 🟡 cubierto en parte; ❌ sin test; ➖ no implementado aún (no se puede testear); **J** = JVM, **I** = instrumentado (solo compila en el entorno de los agentes; no pude ejecutarlo). Los archivos son nombres de clase de test en `app/src/test` o `app/src/androidTest`.

### 3.1 Requisitos funcionales implementados

| RF    | Estado | Tests existentes                                                                                                                                               | Huecos                                                                                                                       |
| ----- | :----: | -------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------- |
| RF-01 |   🟡   | J `BookImporterTest`, `EpubBookParserTest`, `TextBookParserTest`, `AppContainerTest`; I `LibraryContentTest`                                                   | El selector del sistema (`MainActivity`) no se prueba; ningún EPUB real en CI                                                |
| RF-02 |   ✅   | J `LibraryViewModelTest`, `LibraryIndexTest`; I `LibraryContentTest`                                                                                           | –                                                                                                                            |
| RF-03 |   ✅   | J `Sha256BookIdentifierCalculatorTest`, `DocumentModelTest`                                                                                                    | –                                                                                                                            |
| RF-04 |   🟡   | J `LibraryBookRemoverTest` (2 de 6 fallan como root), `LibraryViewModelTest`                                                                                   | Verificar que el archivo original nunca se toca (el test usa copia interna)                                                  |
| RF-05 |   🟡   | J `WatchedFolderScannerTest`, `FileWatchedFolderStoreTest`, `WatchedFoldersViewModelTest`, `DocumentTreeBookFileStorageTest`; I `LibraryFolderScanContentTest` | SAF real (`ContentResolverDocumentTree`) sin test                                                                            |
| RF-06 |   ✅   | J `PdfBookParserTest`, `PdfTextCleaningTest`, `PdfTextQualityTest`, `PdfHeadingDetectionTest`; I `PdfBoxTextExtractorInstrumentedTest`                         | PDF del corpus grande sin test; `PdfEdgeLines`/`LineCollectingStripper` solo indirectos                                      |
| RF-07 |   🟡   | J `FitInsideTest`; I `SystemPdfPageSourceTest`, `OriginalPdfScreenTest`                                                                                        | Todo en dispositivo                                                                                                          |
| RF-08 |   ✅   | J `EpubPackageReaderTest`, `EpubBookParserTest`, `TextBookParserTest`                                                                                          | –                                                                                                                            |
| RF-10 |   ✅   | J `XhtmlBlockReader*Test` (4), `TextBlockReaderTest`, `EpubChapterSplittingTest`                                                                               | Citas/listas de MD sin test de corpus                                                                                        |
| RF-11 |   🟡   | J `PaginatorTest`, `CachingPaginatorTest`, `PageAnchorsTest`, `PageCacheTest`; I `PageContentFitTest`                                                          | Paginación con medidas reales solo instrumentada; no hay test de invariantes (sin texto perdido ni duplicado) con libro real |
| RF-12 |   🟡   | J `PageTurnAnimationTest`; I `PageTurnAnimationSettingTest`                                                                                                    | Que la transición sea un deslizamiento horizontal solo se comprueba en dispositivo                                           |
| RF-13 |   🟡   | I `ReaderControlsTest` (toque central), `PageTurnAnimationSettingTest` (borde derecho)                                                                         | `ReaderGestures` sin test JVM; deslizar para cambiar de página y pasar de capítulo sin test                                  |
| RF-14 |   🟡   | J `ReadingSettingsTest`, `ReadingSettingsViewModelTest`, `FileReadingSettingsStoreTest`, `TypographyTest`; I `ReaderFontChangeTest`, `SettingsContentTest`     | Que la fuente empaquetada se carga de verdad (recursos) solo con dispositivo                                                 |
| RF-15 |   ✅   | J `ThemeChoiceTest`, `ReadingPaletteContrastTest`, `LaunchWindowColorTest`                                                                                     | –                                                                                                                            |
| RF-16 |   🟡   | J `EpubTableOfContentsTest`, `ChapterPageLabelTest`, `ReaderNavigationTest`; I `ChapterListTest`, `ReaderChapterSwitchTest`                                    | –                                                                                                                            |
| RF-17 |   ✅   | J `ReadingProgressKeeperTest`, `ReaderViewModelTest`, `ReaderNavigationTest` (incluye muerte del proceso); I `ReaderFontChangeTest`                            | Falta el recorrido «cerrar app, reabrir» con almacenamiento real                                                             |
| RF-18 |   🟡   | J `ReadingPercentTest`; I `ReadingProgressIndicatorTest`                                                                                                       | –                                                                                                                            |
| RF-19 |   🟡   | J `BookSearchTest`; I `BookSearchScreenTest`                                                                                                                   | Rendimiento de búsqueda en libro grande                                                                                      |
| RF-20 |   🟡   | J `ReaderHighlightTest`, `PageHighlightsTest`, `BookAnnotationTest`; I `PageTextSelectionTest`                                                                 | Selección real solo instrumentada (la parte más arriesgada)                                                                  |
| RF-21 |   🟡   | J `ReaderNoteTest`, `ReaderAnnotationsTest`; I `AnnotationListScreenTest`                                                                                      | `NotePanel`, `NoteDots` sin test                                                                                             |
| RF-22 |   🟡   | J `ReaderAnnotationsTest`; I `ReaderBookmarkTest`                                                                                                              | –                                                                                                                            |
| RF-23 |   ✅   | J `AnnotationListRowsTest`; I `AnnotationListScreenTest`                                                                                                       | –                                                                                                                            |
| RF-24 |   ✅   | J `ReaderAnnotationsEditTest`, `BookDataAnnotationRepositoryTest`                                                                                              | –                                                                                                                            |
| RF-25 |   ✅   | J `BookDataFormatTest`, `BookDataFormatAnnotationsTest`, `FileBookDataStoreTest`, `SyncedAtomicFileWriterTest`, `AnchorRelocationTest`                         | Sin archivos «golden» de versiones anteriores; sin prueba de interrupción entre `fsync` y `rename`                           |
| RF-26 |   ✅   | J `AnnotationMarkdownTest`, `AnnotationExportViewModelTest`; I `ExportDataContentTest`                                                                         | `AnnotationExportAction` (compartir/guardar) sin test                                                                        |
| RF-27 |   🟡   | J `BookDataFolderTest`, `DataFolderViewModelTest`, `DocumentTreeBookFileStorageTest`; I `DataFolderContentTest`                                                | Sincronización real con una carpeta externa no probada                                                                       |
| RF-40 |   🟡   | J `*ViewModelTest` de ajustes; I `SettingsContentTest`, `DataSettingsContentTest`, `AboutScreenTest`                                                           | –                                                                                                                            |
| RF-41 |   ✅   | J `UserDataExporterTest`, `UserDataImporterTest`, `UserDataImportRejectionTest` (12 rechazos), `UserDataZipTest`, `BookDataMergeTest`                          | Ida y vuelta «exportar → desinstalar → importar» en una instalación limpia solo manual                                       |

### 3.2 Lecturas cortas (v2) y avisos

| RF       | Estado | Qué hay                                                                                                                                                  | Qué falta                                                                                                                   |
| -------- | :----: | -------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------- |
| RF-30    |   ➖   | –                                                                                                                                                        | Sin pack empaquetado (no hay `assets/` ni `content/` en el repo)                                                            |
| RF-31    |   🟡   | J `FeedClientTest`, `HttpUrlConnectionFeedTransportTest` (servidor local), `ShortReadFeedFormatTest`, `ShortReadsCacheTest`, `ShortReadsCacheFormatTest` | Solo la capa de datos: `data/feed` no está conectada a `AppContainer` ni hay trabajo periódico                              |
| RF-32    |   🟡   | J `ContentPreferencesTest`, `FileContentPreferencesStoreTest`, `ContentPreferencesViewModelTest`; I `ContentSettingsSectionTest`                         | No se aplican a una selección real                                                                                          |
| RF-33    |   🟡   | J `ReminderSettingsTest` (16), `ReminderSettingsViewModelTest`, `FileReminderSettingsStoreTest`; I `ReminderSettingsSectionTest`                         | Solo ajustes: no existe planificador (ni `WorkManager` ni alarmas en `main`), no se puede probar «el aviso llega a la hora» |
| RF-34    |   🟡   | J `ReminderSettingsTest`; `NotificationPermissionStepsTest`                                                                                              | Igual que RF-33                                                                                                             |
| RF-35–38 |   ➖   | –                                                                                                                                                        | Pantalla «Lecturas», marcar leída, atribución en lectura y guardar en biblioteca no existen                                 |
| RF-37    |   🟡   | J `AttributionsTest`; I `AboutScreenTest` (atribución de la app, no de cada lectura)                                                                     | –                                                                                                                           |

### 3.3 Requisitos no funcionales

| RNF    | Estado | Cómo se comprueba hoy                                                                                                                | Cómo llevarlo a test automático                                                                                                                                  |
| ------ | :----: | ------------------------------------------------------------------------------------------------------------------------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| RNF-01 |   ❌   | `build.gradle.kts` (`minSdk = 26`)                                                                                                   | Test JVM que lea `app/build.gradle.kts`/manifiesto (patrón de `LaunchWindowColorTest`) y verifique `minSdk` y `targetSdk`; CI con API 26 en emulador es opcional |
| RNF-02 |   🟡   | `AppContainerTest` no mira red; el manifiesto declara `INTERNET` y `POST_NOTIFICATIONS` (`AndroidManifest.xml:5-6`)                  | Test que lea el manifiesto y exija solo esos dos permisos; regla Semgrep contra SDKs de analítica                                                                |
| RNF-03 |   ❌   | –                                                                                                                                    | Test del cliente de feed con red caída (ya hay base en `FeedClientTest`); recorrido sin red en emulador con red desactivada                                      |
| RNF-04 |   ❌   | `EpubCorpusTest` imprime tiempos sin afirmar; nadie mide 60 fps                                                                      | JVM: presupuesto de trabajo (nº de bloques medidos al abrir) en lugar de milisegundos; dispositivo: Macrobenchmark ([§4.6](#46-rendimiento-rnf-04-rnf-05))       |
| RNF-05 |   🟡   | `CachingPaginatorTest` (paginación por capítulo)                                                                                     | Test que fije que abrir un libro no pagina todos los capítulos y que `ParsedBookCache` carga por capítulo                                                        |
| RNF-06 |   ✅   | `SyncedAtomicFileWriterTest`, `FileBookDataStoreTest.corruptFile_…`, `LibraryIndexTest.corruptOrNewerIndex_…`, `ParsedBookCacheTest` | Añadir interrupción en cada paso (temp escrito, sin renombrar) y archivos «golden»                                                                               |
| RNF-07 |   🟡   | `ReadingPaletteContrastTest` (contraste AAA/AA de las paletas), `TypographyTest`                                                     | Tests Compose de tamaño táctil ≥ 48 dp, `contentDescription` y escala de fuente 2.0 ([§4.7](#47-accesibilidad-rnf-07)); TalkBack solo manual                     |
| RNF-08 |   ❌   | –                                                                                                                                    | Test de manifiesto: sin `<service>` en primer plano, sin `SCHEDULE_EXACT_ALARM`                                                                                  |
| RNF-09 |   ❌   | –                                                                                                                                    | Paso de CI que construya el APK y compare su tamaño con 25 MB. Medido: **debug 23 565 044 bytes** (≈ 94 % de 25 000 000); release **no medido**                  |
| RNF-10 |   🟡   | `AttributionsTest`, `AboutScreenTest`                                                                                                | Test que compare las dependencias de `libs.versions.toml` con las atribuciones de `Attributions.kt`                                                              |
| RNF-11 |   ❌   | `lintDebug` (parcial)                                                                                                                | Regla de lint `HardcodedText` como error; test de que cada `R.string` usado existe                                                                               |
| RNF-12 |   ✅   | Parser, paginador y formatos tienen tests; lint, ktlint y detekt en CI                                                               | –                                                                                                                                                                |
| RNF-13 |   🟡   | `XhtmlBlockReaderTest` (descarta `<script>`, `<style>`, `<noscript>`, `<img>`)                                                       | Añadir `onclick`, `javascript:` en enlaces y EPUB con `<iframe>`; test de que no hay `WebView` en `main` (regla Semgrep)                                         |

### 3.4 Criterios de salida a llevar a tests

**MVP (#65, Fase 1)** — criterios del issue y de `docs/01-requirements.md` (§Criterios de aceptación del MVP):

| Criterio                                                              | Qué se puede automatizar                                                                                                                                                                 | Qué queda manual                   |
| --------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------- |
| Importar y leer un EPUB con capítulos y títulos                       | **E2E JVM** con EPUB pequeño versionado: `BookImporter` → `LibraryBookLoader` → `Paginator` → comprobar títulos distintos (nuevo, [§4.4](#44-flujos-de-extremo-a-extremo-con-el-corpus)) | Impresión visual con tema y fuente |
| Cerrar, reabrir, mismo párrafo; también tras cambiar tamaño de fuente | JVM ya cubre ancla (`ReadingProgressKeeperTest`, `ReaderNavigationTest`); instrumentado `ReaderFontChangeTest`. Falta: cierre/reapertura con `DefaultAppContainer` real                  | –                                  |
| 60 fps en cambio de página; apertura < 2 s                            | Apertura: **medida con Macrobenchmark** en dispositivo; en JVM solo presupuesto de trabajo. 60 fps solo en dispositivo (`FrameTimingMetric`)                                             | Gama media real                    |
| Sin permisos peligrosos ni red                                        | Test de manifiesto (RNF-02); `INTERNET` ya está declarado para el feed: **el criterio literal ya no se cumple**, se debe reformular a «sin red salvo el feed»                            | –                                  |
| Tests del parser, paginador y formato en verde                        | Ya automático; falta que CI también compile los instrumentados                                                                                                                           | –                                  |

**v1 (#88, Fase 2):** «leer, anotar, exportar y recuperar notas tras reinstalar».

| Tramo                                      | Automatizable                                                                                                                                                                                                                                     |
| ------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Anotar (resaltar, nota, marcador)          | JVM: `ReaderAnnotations*Test`; selección: I `PageTextSelectionTest`                                                                                                                                                                               |
| Exportar a Markdown y exportar todo en ZIP | JVM: `AnnotationMarkdownTest`, `UserDataExporterTest`                                                                                                                                                                                             |
| Recuperar tras reinstalar                  | JVM: crear datos → exportar ZIP → importar en **otra** carpeta vacía → comparar anotaciones y progreso (nuevo, flujo de [§4.4](#44-flujos-de-extremo-a-extremo-con-el-corpus)); `UserDataImporterTest` cubre piezas pero no el recorrido completo |
| PDF (RF-06/07), carpetas vigiladas (RF-05) | JVM parte de datos; el visor y SAF real son dispositivo                                                                                                                                                                                           |

**v2 (#117, Fase 3):** «lecturas sin red, feed actualizado con red y avisos correctos».

| Tramo                                        | Automatizable hoy                                                                                                     | Bloqueo                                                                                    |
| -------------------------------------------- | --------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------ |
| Lecturas sin red (RF-30, 35)                 | No                                                                                                                    | Pack y pantalla no existen                                                                 |
| Feed actualizado con red (RF-31)             | Sí en datos: `FeedClientTest` + `FakeFeedServer`; falta el recorrido «descargar → cachear → listar» cuando se conecte | Integración con `AppContainer` y UI pendiente                                              |
| Avisos en hora, silencio, límites (RF-33/34) | Reglas puras (`ReminderSettingsTest`) ya cubiertas; la entrega real no                                                | No hay planificador; con `WorkManager` se probaría con `work-testing` (librería a aprobar) |

## 4. Estrategia por capas

Principio: **empujar lo más posible a JVM** (segundos, sin dispositivo, ejecutable por agentes y en CI) y dejar en instrumentado solo lo que depende de Android real (Compose con medidas reales, SAF, `PdfRenderer`, selección de texto, rendimiento).

### 4.1 Unitarios JVM (dominio, parsers, paginador, ViewModels)

- **Qué:** `domain`, `pagination`, `data/importing`, `ui/**/ViewModel` y lógica pura de UI (`*Rows`, `*Markdown`).
- **Cómo:** JUnit 4; nombres `elemento_condicion_resultado` (ya es la convención, p. ej. `close_savesThePosition`); un comportamiento por test; fakes manuales en lugar de mocks.
- **Convenciones nuevas propuestas:** (a) mover helpers repetidos (`anchor`, `identifier`, `paragraph`, `bookWithChapters`, `FakeMeasurer`) a un paquete de fixtures compartido; (b) etiquetar cada test de requisito con su ID (§4.8); (c) preferir tiempo inyectado (`Clock`) y dispatchers inyectados, como ya hace `AppContainer`.
- **CI:** sí (ya). **Dispositivo:** no.
- **Mejora a evaluar:** `kotlinx-coroutines-test` para tiempo virtual (debounce de `ReadingProgressKeeper`, reintentos del feed).

### 4.2 Datos y formatos

- **Qué:** `BookDataFormat`, `LibraryIndexFormat`, `SettingsDocument`, `UserDataZip*`, `ShortRead*Format`, `AtomicFileWriter`.
- **Ya cubierto:** campos desconocidos preservados (`BookDataFormatTest.roundTrip_…`), versión nueva rechazada, archivo corrupto apartado, ZIP con rutas fuera de la exportación, entradas inesperadas y límites.
- **Falta:**
  1. Archivos **golden** versionados en `src/test/resources/formats/v1/` (uno por formato) que el código actual debe seguir leyendo; es la red de seguridad para cualquier migración futura. Todavía no hay releases publicadas (`gh api releases` devuelve 0), así que v1 = lo actual.
  2. **Interrupción de escritura:** simular fallo tras escribir el temporal y antes del `rename`, y comprobar que el original queda intacto y no sobra ningún `.tmp`. `SyncedAtomicFileWriterTest.failureMidWrite_…` cubre el fallo durante la escritura, no cada paso.
  3. **Propiedad ida y vuelta** con datos variados (Unicode, saltos de línea, offsets en el límite de bloques): decode(encode(x)) == x, sin librería, con un generador determinista con semilla fija.
- **CI:** sí. **Dispositivo:** solo `ContentResolverDocumentTree` (SAF real).

### 4.3 UI Compose

- **JVM (sin librerías nuevas):** la lógica de pantalla extraída a funciones puras y ViewModels (ya se hace: `AnnotationListRows`, `ChapterPageLabel`, `HighlightBarPlacement`). Es la vía recomendada: cada composable no trivial debería tener su lógica en una función probada en JVM.
- **JVM con Robolectric** (a valorar, [§5.4](#54-librerías-y-plugins-a-valorar)): permitiría ejecutar `createComposeRule` en JVM (22 archivos instrumentados usan `ComposeContentTestRule`). Coste: dependencia nueva y fidelidad menor que un dispositivo; no sustituye a las pruebas de medidas reales.
- **Instrumentados (hoy):** 25 archivos, 96 tests: pantallas de biblioteca, lector, ajustes, PDF. Convención actual: un archivo por pantalla o comportamiento (`ReaderControlsTest`, `ReaderBookmarkTest`).
- **Reglas:** localizar nodos por texto o `contentDescription` (194 usos de `onNode…` / `testTag` en `androidTest`), nunca por posición; pantallas de prueba con `ReaderUiState` falso, no con `MainActivity`.
- **CI:** hoy ni compila. **Propuesta:** compilar siempre; ejecutar en emulador solo cuando el dev lo apruebe ([§5](#5-ejecutar-los-instrumentados-en-ci-y-medir-cobertura)).

### 4.4 Flujos de extremo a extremo con el corpus

- **Objetivo:** probar el recorrido real con piezas reales, sin UI: **importar → leer → anotar → exportar** (y **exportar ZIP → importar en carpeta vacía**).
- **Cómo:** test JVM con `DefaultAppContainer` real sobre `TemporaryFolder` (como ya hace `AppContainerTest.anImportedBook_opensFromTheLibrary_…`), `ReaderViewModel` de `testReaderViewModel`, `ReaderAnnotations`, `AnnotationMarkdown` y `UserDataExporter/Importer`. Se añade a la carpeta versionada un **EPUB pequeño y válido** (≈ 20–50 KB, dominio público, con 3 capítulos, títulos jerarquizados, verso y notas) además de los 3 malformados; así el recorrido corre siempre en CI.
- **Corpus grande:** mantener `EpubCorpusTest` para tiempo y robustez, pero en una ejecución **nocturna** con caché de `downloads/` (clave = hash del manifiesto), no en cada PR. Añadir el mismo test parametrizado para los 3 PDF y el TXT descargables.
- **Invariantes a afirmar con libro real** (en lugar de textos exactos): suma de caracteres de las páginas = suma de los bloques; ninguna página vacía salvo capítulo vacío; el ancla guardada vuelve a la misma página tras repaginar con otro tamaño.
- **CI:** el flujo con EPUB versionado, sí; el corpus grande, programado. **Dispositivo:** nada.

### 4.5 Una capa de «contrato» para v2

Cuando se conecte `data/feed` a la app: tests de contrato con `FakeFeedServer` (feed válido, 304, truncado, certificado inválido, feed demasiado grande), y, cuando exista `content/`, validar el feed generado contra `ShortReadFeedFormat`. Hasta entonces, no escribir tests de integración sobre algo sin integrar.

### 4.6 Rendimiento (RNF-04, RNF-05)

- **Wall-clock en CI es frágil** (máquinas compartidas); no afirmar milisegundos en tests JVM.
- **JVM, determinista:** afirmar **trabajo**, no tiempo: nº de llamadas a `BlockMeasurer` al abrir, capítulos paginados al abrir (RNF-05), nº de lecturas del archivo. `CachingPaginatorTest.CountingMeasurer` ya es la base.
- **Dispositivo:** Macrobenchmark (`StartupTimingMetric` para «abrir < 2 s», `FrameTimingMetric` para 60 fps) en un módulo `benchmark` aparte. Es una librería nueva ([§5.4](#54-librerías-y-plugins-a-valorar)) y necesita dispositivo real o emulador; en emulador sin GPU los números no valen para fps. El criterio del MVP exige «gama media»: queda **manual con cifras en la PR** salvo que el dev tenga un dispositivo conectado en CI.
- **Informativo:** imprimir en el log los tiempos de `EpubCorpusTest` ya existe; guardarlos como artefacto de la ejecución nocturna para ver tendencias, sin fallar.

### 4.7 Accesibilidad (RNF-07)

- **Ya:** contraste de todas las paletas (`ReadingPaletteContrastTest`).
- **Instrumentado sin librerías:** tamaño táctil ≥ 48 dp (`assertWidthIsAtLeast`/`assertHeightIsAtLeast`), `contentDescription` en botones de icono (solo 6 archivos de `main` lo usan: a revisar si todos los iconos lo tienen), y pantallas con `fontScale = 2.0` sin recortar texto (`PageContentFit` ya parametriza tamaños).
- **A valorar:** las comprobaciones automáticas de accesibilidad de Compose (`enableAccessibilityChecks`, basadas en Accessibility Test Framework de Google, Apache 2.0). **No verifiqué** que la versión de Compose del proyecto (BOM 2026.02.01) las incluya sin dependencia extra: es una pregunta a cerrar en el issue correspondiente.
- **TalkBack real:** manual, documentado en la PR de Fase 4.

### 4.8 Trazabilidad por etiquetas

Convención propuesta, sin librerías: KDoc `@see RF-20` o una anotación propia `@Covers("RF-20", "RF-24")` (sin efecto en ejecución) en clase de test; un script `scripts/trace-matrix.sh` recorre `app/src/test` y `app/src/androidTest`, y compara con los ID de `docs/01-requirements.md`. En CI avisa (no falla) de RF/RNF Must implementados sin ningún test; más adelante puede fallar. Así esta matriz deja de ser manual y se regenera.

### 4.9 Resumen: qué corre dónde

| Capa                        |       JVM local/CI       | Compila en CI | Emulador/dispositivo | Frecuencia propuesta          |
| --------------------------- | :----------------------: | :-----------: | :------------------: | ----------------------------- |
| Dominio, parsers, paginador |            ✅            |      ✅       |          –           | cada PR                       |
| Datos y formatos            |            ✅            |      ✅       |    solo SAF real     | cada PR                       |
| ViewModels                  |            ✅            |      ✅       |          –           | cada PR                       |
| Flujo E2E con EPUB pequeño  |            ✅            |      ✅       |          –           | cada PR                       |
| Corpus grande               |         opcional         |       –       |          –           | nocturna con caché            |
| UI Compose                  | (Robolectric, a valorar) |  ✅ (nuevo)   |          ✅          | PR compila; emulador nocturno |
| Rendimiento                 |      trabajo (JVM)       |       –       |    Macrobenchmark    | manual / nocturna             |
| Accesibilidad               |      contraste JVM       |  ✅ (nuevo)   |   Compose + manual   | PR compila; TalkBack manual   |

## 5. Ejecutar los instrumentados en CI y medir cobertura

Solo evaluación: **no se añade nada** (regla D-22). Los tiempos son **estimaciones** basadas en el tamaño actual (96 tests, 25 archivos); no se pudieron medir porque el entorno no tiene emulador ni KVM.

### 5.1 Emulador en GitHub Actions con KVM

- El repo es público (`private: false`), así que los runners `ubuntu-latest` tienen KVM disponible (hay que habilitarlo con una regla `udev` en el job).
- **Opción A · action `reactivecircus/android-emulator-runner`:** la más usada; arranca el AVD y lanza `./gradlew connectedDebugAndroidTest`. Con caché de AVD, arranque de ≈ 1–2 min la primera vez; **estimado** 6–12 min por ejecución total entre compilación, instalación y 96 tests.
- **Opción B · Gradle Managed Devices (GMD, parte de AGP):** `managedDevices { localDevices { create("pixel") {…} } }` y `./gradlew pixelDebugAndroidTest`. Sin acción de terceros, mismo emulador; descarga la imagen del sistema en cada job sin caché (≈ 1 GB). Estimado 8–15 min.
- **Opción C · Firebase Test Lab / granjas de dispositivos:** descartada por defecto: exige cuenta y servicios de Google/de terceros, contra el espíritu de «sin Firebase/GMS» de `CLAUDE.md`, y tiene coste.
- **Opción D · dispositivo propio** (self-hosted runner): sería la única forma de medir 60 fps reales; descartada por mantenimiento mientras no sea necesaria.
- **Matriz de APIs:** una (p. ej. API 34) en PR y, nocturna, API 26 (`minSdk`) y la última.
- **Cuándo ejecutar:** no en cada PR (lento y con riesgo de flakiness): con etiqueta `run-instrumented`, en `main` tras cada merge o nocturno. El **paso barato** que se debería hacer ya es **compilar** los instrumentados (`compileDebugAndroidTestKotlin`, 23 s medidos) en el job existente.
- **Flakiness a vigilar:** `PageTurnAnimationSettingTest` espera «unos fotogramas» (`tapRightEdgeAndWaitAFewFrames`), `ReaderFontChangeTest.waitForProgressText` espera por condición. Con emulador, desactivar animaciones del sistema y usar `waitUntil` de Compose.
- **Cambios de build a aprobar:** GMD toca `app/build.gradle.kts` → el job `approvals` exige `deps-approved` aunque no se añada ninguna librería.

### 5.2 Cobertura

| Opción                       | Qué aporta                                                                   | Coste / dependencia                                                                                                                                                      |
| ---------------------------- | ---------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| JaCoCo vía AGP               | `enableUnitTestCoverage` / `enableAndroidTestCoverage` y un informe XML/HTML | Agente JaCoCo y plugin `jacoco` de Gradle (el plugin viene con Gradle; el agente lo descarga AGP): **a aprobar** como herramienta de build (EPL 2.0; no entra en el APK) |
| Kover (JetBrains)            | Cobertura de Kotlin con informes más sencillos                               | Plugin nuevo (Apache 2.0); soporte de tests instrumentados limitado                                                                                                      |
| Sin herramienta (heurística) | Lo de la §2.2                                                                | Cero; ya vimos que es poco fiable                                                                                                                                        |

Recomendación: **JaCoCo vía AGP, solo informe** (sin umbral al principio), primero sobre tests JVM (1–2 min extra estimados). Publicar el resumen como comentario/artefacto y fijar un umbral por paquete (dominio/pagination/data) solo cuando haya una línea base medida. **No medido** hoy.

### 5.3 Qué medir en la nocturna

`connectedDebugAndroidTest` con cobertura combinada, los 9 EPUB del corpus grande (y los PDF/TXT cuando tengan test), y tiempos del parseo (`bestMs`) como artefacto.

### 5.4 Librerías y plugins a valorar

Datos de origen, licencia y mantenimiento **escritos de memoria; el dev debe verificar versión, última release y licencia** al aprobar (D-22). Todas deben ser compatibles con GPL-3.0-or-later (solo `testImplementation`/build, nunca en el APK).

| Nombre                                                   | Origen oficial                      | Licencia (a verificar) | Qué aportaría frente a lo actual                                                           | Alternativas / dudas                                                  |
| -------------------------------------------------------- | ----------------------------------- | ---------------------- | ------------------------------------------------------------------------------------------ | --------------------------------------------------------------------- |
| `kotlinx-coroutines-test`                                | JetBrains (`org.jetbrains.kotlinx`) | Apache 2.0             | Tiempo virtual y `runTest` para debounce/reintentos; hoy se usa `runBlocking`/`Unconfined` | Seguir como hasta ahora; ya hay `kotlinx-coroutines-core` 1.9.0       |
| Robolectric                                              | `robolectric/robolectric`           | MIT                    | Tests Compose y de `Context` en JVM (22 archivos instrumentados usan `createComposeRule`)  | Mantener instrumentados; peso de dependencias y fidelidad menor       |
| Paparazzi o Roborazzi                                    | Cash App / `takahirom`              | Apache 2.0             | Capturas de referencia por pantalla/tema en JVM (regresión visual de 3 temas × tamaños)    | Capturas manuales en PR (`scripts/pr-media.sh`); golden files grandes |
| `androidx.work:work-testing`                             | AndroidX                            | Apache 2.0             | Probar el planificador de avisos de v2 (requiere antes aprobar `work-runtime`)             | Reloj inyectado y planificador propio                                 |
| `androidx.benchmark:benchmark-macro-junit4`              | AndroidX                            | Apache 2.0             | Medir apertura y fps en dispositivo (módulo aparte)                                        | Medida manual con `adb shell dumpsys gfxinfo` documentada en la PR    |
| Turbine                                                  | Cash App                            | Apache 2.0             | Probar `StateFlow`/`Flow` con menos código                                                 | Colecta manual con `first()`; no urgente                              |
| JaCoCo (agente) / Kover                                  | Eclipse / JetBrains                 | EPL 2.0 / Apache 2.0   | Cobertura ([§5.2](#52-cobertura))                                                          | Sin cobertura                                                         |
| `reactivecircus/android-emulator-runner` (GitHub Action) | `ReactiveCircus`                    | MIT                    | Emulador con KVM en Actions                                                                | GMD (sin acción de terceros)                                          |

## 6. Problemas del entorno y tests frágiles

1. **Tres tests dependen de no ser root** (fallan en este entorno, que ejecuta como root; en CI y en el portátil del dev pasan):
   - `LibraryBookRemoverTest.aCopyThatCannotBeDeleted_failsWithIOException_…` (`LibraryBookRemoverTest.kt:111`) y `aLibraryThatCannotBeListed_failsWithIOException_…` (`:127`).
   - `ParsedBookCacheTest.remove_failsWithIOException_whenTheEntryCannotBeDeleted` (`ParsedBookCacheTest.kt:117`).
   - Causa: usan `setWritable(false)`/`setReadable(false)` sobre un directorio, y root ignora esos permisos. **Propuesta para que no dependan del usuario:** provocar el error con un caso que falle también como root, p. ej. sustituir la entrada por un **directorio no vacío** (`File.delete()` devuelve `false` incluso con root) o inyectar un `FileSystem`/operación de borrado falsa en `LibraryBookRemover` y `ParsedBookCache`. Mientras tanto, como parche mínimo: `Assume.assumeFalse(runsAsRoot)`; pero un test saltado ya no protege nada, por eso es la peor opción.
2. **9 tests saltados siempre en CI** (corpus grande sin descargar): ver [§2.3](#23-el-corpus-apptestresourcescorpus). El log solo muestra «skipped»; conviene un resumen explícito.
3. **Dependencia del reloj real:** `FakeDocumentTree` usa `System.currentTimeMillis()` como origen (`FakeDocumentTree.kt:26`). No es frágil hoy, pero conviene inyectar el reloj.
4. **Tests con hilos reales:** `BookDataAnnotationRepositoryTest` usa `Dispatchers.IO` y `Dispatchers.Default` (líneas 40, 154, 160) para comprobar concurrencia; es correcto, pero es el candidato más probable a intermitencias. `HttpUrlConnectionFeedTransportTest` abre sockets locales (`FakeFeedServer`): puertos efímeros, sin red externa; es el test JVM más lento (0,22 s).
5. **Instrumentados con esperas de fotogramas** ([§5.1](#51-emulador-en-github-actions-con-kvm)); `PageContentFitTest` es parametrizado y depende de las fuentes empaquetadas.
6. **Duplicación de helpers** (21 `anchor`): no es frágil, pero cualquier cambio de la firma de `Anchor.create` obliga a tocar 21 archivos.
7. **Gradle y el proxy:** en la primera ejecución Gradle no resolvió el plugin `org.jlleitschuh.gradle.ktlint` ni `io.gitlab.arturbosch.detekt` y un reintento lo resolvió: error transitorio del entorno (red), no de la configuración; no se reproduce con caché de Gradle caliente.
8. **Límite del entorno de agentes:** sin emulador ni KVM, los 96 instrumentados solo compilan (comprobado: `compileDebugAndroidTestKotlin` OK en 23 s). Cualquier cambio de UI queda sin ejecutar hasta que el dev lo pruebe a mano o exista CI con emulador.

## 7. Plan en issues pequeños

Orden por riesgo cubierto y por dependencias. Objetivo ≤ ~150 líneas y ≤ 5 archivos por issue. «Dep.» = issue previo del plan. Slugs propuestos en formato D-18 (el número se asigna al crear el issue).

| #   | Slug propuesto                                         | Responsabilidad (una frase)                                                                                                                        | Archivos (aprox.)                                          | Dep.    | Riesgo                                   |
| --- | ------------------------------------------------------ | -------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------- | ------- | ---------------------------------------- |
| T1  | `DTOX(ci)/compile_instrumented_tests_in_ci`            | Añadir `compileDebugAndroidTestKotlin` al job `android` para que los 96 instrumentados no se rompan sin aviso                                      | `pr-checks.yml` (+1 línea)                                 | –       | Bajo                                     |
| T2  | `DTOX(test)/fix_root_dependent_tests`                  | Provocar los fallos de borrado/listado sin depender de permisos (directorio no vacío o fake inyectado)                                             | `LibraryBookRemoverTest`, `ParsedBookCacheTest`            | –       | Bajo                                     |
| T3  | `DTOX(ci)/run_version_script_tests`                    | Ejecutar `scripts/test-version.sh` en CI                                                                                                           | `pr-checks.yml`                                            | –       | Bajo                                     |
| T4  | `DTOX(test)/add_requirement_trace_tags`                | Definir la anotación/KDoc `@Covers` y etiquetar los tests de RF Must existentes                                                                    | 1 anotación + ~10 tests                                    | –       | Bajo                                     |
| T5  | `DTOX(test)/generate_traceability_report`              | `scripts/trace-matrix.sh` que lista RF/RNF sin test y avisa en CI                                                                                  | script + `pr-checks.yml` + doc                             | T4      | Bajo                                     |
| T6  | `DTOX(test)/share_test_fixtures`                       | Mover `anchor`, `identifier`, `paragraph`, `bookWithChapters`, `FakeMeasurer` a un paquete compartido (también para `androidTest` vía `srcDir`)    | Fixtures + 2 `build.gradle.kts`\* + migrar tests por lotes | –       | Medio (toca build; ver D-5)              |
| T7  | `DTOX(test)/add_small_epub_fixture`                    | Versionar un EPUB pequeño de dominio público (3 capítulos, títulos, verso) en el corpus y su entrada en el manifiesto                              | 1 EPUB + manifest + doc de fuentes                         | –       | Bajo (licencia: D-11/05-content-sources) |
| T8  | `DTOX(test)/add_import_read_annotate_export_flow_test` | Recorrido importar → leer → anotar → exportar Markdown con contenedor real y el EPUB de T7                                                         | 1 test (~120 líneas)                                       | T7      | Medio                                    |
| T9  | `DTOX(test)/add_backup_restore_flow_test`              | Exportar ZIP → importar en carpeta vacía → comparar anotaciones y progreso (criterio de #88)                                                       | 1 test                                                     | T7      | Medio                                    |
| T10 | `DTOX(test)/add_format_golden_files`                   | Archivos golden v1 de `books/*.json`, índice, ajustes y ZIP; el código actual debe leerlos                                                         | 4–5 recursos + 1 test                                      | –       | Medio                                    |
| T11 | `DTOX(test)/test_atomic_write_interruption`            | Fallo simulado tras el temporal y antes del `rename`: original intacto, sin `.tmp` (RNF-06)                                                        | `SyncedAtomicFileWriterTest` (+ seam)                      | –       | Medio                                    |
| T12 | `DTOX(test)/add_manifest_requirements_test`            | Test JVM que lee `AndroidManifest.xml`/`build.gradle.kts`: permisos permitidos, sin servicios en primer plano, `minSdk`/`targetSdk` (RNF-01/02/08) | 1 test                                                     | –       | Bajo                                     |
| T13 | `DTOX(ci)/check_apk_size_limit`                        | Construir el APK y comparar con 25 MB (RNF-09; debug ya en 23,6 MB)                                                                                | `pr-checks.yml` + script                                   | –       | Medio (puede fallar ya)                  |
| T14 | `DTOX(test)/test_page_turn_gestures`                   | Probar `ReaderGestures` (toques de borde, deslizar, cambio de capítulo): extraer la lógica a una función pura y testearla en JVM                   | `ReaderGestures` + 1 test                                  | –       | Medio                                    |
| T15 | `DTOX(test)/add_pagination_invariants_on_epub`         | Invariantes del paginador con el EPUB de T7 (sin texto perdido, ancla estable al cambiar tamaño)                                                   | 1 test                                                     | T7, T6  | Medio                                    |
| T16 | `DTOX(test)/test_book_open_work_budget`                | Afirmar trabajo, no tiempo: capítulos paginados y mediciones al abrir (RNF-04/05)                                                                  | 1 test                                                     | T6      | Bajo                                     |
| T17 | `DTOX(test)/extend_html_sanitization_tests`            | Más casos de RNF-13: `onclick`, `javascript:`, `iframe`                                                                                            | `XhtmlBlockReaderTest`                                     | –       | Bajo                                     |
| T18 | `DTOX(test)/add_touch_target_and_font_scale_checks`    | Tests Compose: ≥ 48 dp, `contentDescription` y `fontScale = 2.0` en lector y ajustes (RNF-07)                                                      | 2 instrumentados                                           | T1      | Medio                                    |
| T19 | `DTOX(ci)/cache_and_run_corpus_nightly`                | Flujo programado: `make corpus` con caché + `EpubCorpusTest` y tiempos como artefacto                                                              | 1 workflow                                                 | –       | Medio (URLs de web.archive.org)          |
| T20 | `DTOX(test)/add_pdf_and_txt_corpus_tests`              | Parametrizar los 3 PDF y el TXT descargables, como `EpubCorpusTest`                                                                                | 1 test                                                     | T19     | Bajo                                     |
| T21 | `DTOX(build)/measure_unit_test_coverage`               | JaCoCo vía AGP, informe sin umbral                                                                                                                 | `build.gradle.kts` + workflow                              | D-1     | Medio (aprobación)                       |
| T22 | `DTOX(ci)/run_instrumented_tests_on_emulator`          | Ejecutar los instrumentados con emulador (acción o GMD) con etiqueta/nocturna                                                                      | 1 workflow (+ `build.gradle.kts` si GMD)                   | D-2, T1 | Alto (flakiness, tiempo)                 |
| T23 | `DTOX(build)/add_coroutines_test_library`              | Añadir `kotlinx-coroutines-test` y migrar los tests con espera (`ReadingProgressKeeperTest`)                                                       | `libs.versions.toml`, `build.gradle.kts`, 1 test           | D-3     | Bajo                                     |
| T24 | `DTOX(test)/add_feed_contract_tests`                   | Contrato del feed y de la caché cuando se conecte `data/feed` a la app (v2)                                                                        | tests de `data/feed`                                       | v2      | Medio                                    |
| T25 | `DTOX(test)/measure_open_and_fps_with_macrobenchmark`  | Módulo `benchmark` para apertura (< 2 s) y fps (RNF-04)                                                                                            | módulo nuevo                                               | D-4     | Alto (librería y dispositivo)            |
| T26 | `DTOX(test)/verify_release_criteria_checklist`         | Convertir #65, #88 y #117 en una lista ejecutable (qué test las prueba y qué es manual)                                                            | docs                                                       | T4–T9   | Bajo                                     |

\* Tocar `build.gradle.kts` exige la etiqueta `deps-approved` en la PR aunque no se añada librería (job `approvals`).

Primera tanda recomendada (valor máximo, riesgo mínimo): **T1, T2, T3, T12, T4**. Segunda: **T7, T8, T9, T10, T11**. El resto según prioridad.

## 8. Decisiones que necesita del dev y riesgos

Decisiones (marcadas D-n para el plan):

1. **D-1 · Cobertura:** ¿aprobar JaCoCo vía AGP (solo informe, sin umbral) o Kover, o no medir? Recomendación: JaCoCo vía AGP.
2. **D-2 · Instrumentados en CI:** ¿emulador en GitHub Actions? Opciones: acción `reactivecircus/android-emulator-runner` (más rápida, tercero), GMD (sin tercero, más lenta, toca `build.gradle.kts`) o seguir solo con ejecución manual. ¿Con qué frecuencia: etiqueta, `main` o nocturna? Recomendación: compilar siempre (T1) y emulador nocturno con etiqueta.
3. **D-3 · `kotlinx-coroutines-test`:** ¿aprobarla para tiempo virtual?
4. **D-4 · Macrobenchmark:** ¿aprobar el módulo `benchmark` y quién ejecuta las mediciones de 60 fps/apertura en gama media (manual o dispositivo)?
5. **D-5 · Fixtures compartidos entre JVM e instrumentados:** ¿OK tocar `build.gradle.kts` (con `deps-approved`) para añadir un `srcDir` común, o se duplican fixtures?
6. **D-6 · Robolectric/Paparazzi/Roborazzi:** ¿se valoran ahora o se aplaza hasta que haya más UI? Recomendación: aplazar.
7. **D-7 · EPUB pequeño en el repo (T7):** ¿OK versionar un EPUB de dominio público (~50 KB)? Necesita verificar fuente/licencia según `docs/05-content-sources.md`.
8. **D-8 · Criterio MVP «sin red»:** el manifiesto ya declara `INTERNET` para el feed (RF-31): ¿reformular el criterio de #65 a «sin red salvo el feed» y actualizar `docs/01-requirements.md`?
9. **D-9 · Umbral de tamaño del APK (T13):** 25 MB, ¿en MB (25 000 000 B) o MiB? El debug mide 23,6 MB sin optimizar; `release` tiene `optimization.enable = false` (`build.gradle.kts:137`) y no se midió.

Riesgos:

- **Falsa confianza en UI:** 96 instrumentados sin ejecutar ni compilar en CI; una regresión de pantalla puede llegar a `main` (mitigación: T1, T22).
- **Corpus externo frágil:** URLs de `web.archive.org` y descargas de 11 MB; mitigación con EPUB pequeño versionado (T7) y corpus grande solo nocturno (T19).
- **Medición de rendimiento:** RNF-04 no se puede cerrar con tests en emulador sin GPU; seguirá siendo parcialmente manual.
- **Cobertura mal interpretada:** un porcentaje alto no valida RNF-07 ni RF-13; la matriz por requisito es la métrica principal, la cobertura es apoyo.
- **v2 sin integrar:** planificar tests de avisos antes de decidir el mecanismo (WorkManager/alarmas) produciría tests inservibles; esperar a la implementación.
- **Límite de este análisis:** no se ejecutaron los instrumentados, no se midió el tiempo de CI en GitHub ni la cobertura real; las estimaciones del [§5](#5-ejecutar-los-instrumentados-en-ci-y-medir-cobertura) y los datos de librerías del [§5.4](#54-librerías-y-plugins-a-valorar) son de referencia y deben confirmarse.
