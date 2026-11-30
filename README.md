# Polyznasilovante

Teclado multilingüe para Android: latín y AFI, griego, cirílico, mjedruli, árabe, hebreo y hangul jamo, con diacríticos combinables, modo Políglota, símbolos y emoji 18.0.

## Módulos

| Módulo | Tipo | Contenido |
|---|---|---|
| `:core:model` | Kotlin/JVM | Modelos, `Outcome`/`AppError`, `UiState`, ajustes, temas, JSON |
| `:core:unicode` | Kotlin/JVM | Diacríticos y NFC, catálogo Emoji 18.0, explorador de bloques Unicode |
| `:core:layouts` | Kotlin/JVM | Distribuciones en JSON (recursos) y su cargador |
| `:core:data` | Android | Repositorios sobre DataStore y Room |
| `:core:designsystem` | Android | Paleta del teclado (temas y Material You), fuentes Noto incluidas |
| `:ime` | Android | `InputMethodService` y teclado en Compose |
| `:app` | Android | App hub de configuración |

Los módulos de lógica son JVM puros para poder probarlos sin emulador.

## Datos

- **Ajustes y temas propios:** DataStore con JSON tipado (`settings.json`, `themes.json`). Un archivo corrupto se sustituye por los valores por defecto.
- **Room (`polyznasilovante.db`):** recientes, portapapeles, macros, memoria por app y distribuciones editadas.
- **Distribuciones:** personalizada → incluida → respaldo en código; cada sustitución lleva su motivo (`LoadedLayout.problem`).
- **Memoria por app:** solo actúa con `perAppMemoryEnabled`; al desactivarla se borra lo guardado.

## Alfabetos

| Pestaña | Distribución | Mayús | Bloques en variantes |
|---|---|---|---|
| ABC | QWERTY español | mayúsculas | Latin-1, Ext-A/B/C/D, Additional |
| ɐʃ | AFI por tipo de sonido | — | IPA Ext., Spacing Modifiers, Phonetic Ext. (+Suppl.), Latin Ext-F/G |
| Ελ | griego estándar | mayúsculas | Greek & Coptic, Greek Extended (politónico) |
| Кир | ЙЦУКЕН | mayúsculas | Cyrillic, Supplement, Ext-B, Ext-C |
| ქა | mjedruli fonético | mtavruli | Georgian (asomtavruli), Georgian Supplement (nuskhuri) |
| عر | árabe estándar | harakat | Arabic, Arabic Supplement (persa, urdu, kurdo, pastún…) |
| עב | hebreo estándar | niqqud | Hebrew (te'amim, letras yídish) |
| 한 | dubeolsik | consonantes dobles | Hangul Jamo (con jamo arcaicos) |

Las distribuciones se generan con `tools/gen_latin.py`, `tools/gen_numbers.py` y `tools/gen_scripts.py`.
En hangul, el motor convierte las consonantes en finales y, con «Componer sílabas» activado
(por defecto), une los jamo en sílabas; desactivado, el texto queda en jamo conjuntivos del bloque Hangul Jamo.

## Diacríticos y modo Políglota

- **Barra rápida** sobre las letras en latín, AFI, griego, cirílico, mjedruli y Políglota: modo, recientes, marcas habituales del alfabeto y «⋯» para el panel completo.
- **Panel completo** (pestaña ◌́): 277 marcas de Combining Diacritical Marks, su Supplement y Extended, Half Marks y los combinantes cirílicos (bloque, Extended-A y B), por secciones según su clase combinante, con nombre y código Unicode.
- **Dos modos**: «después de la letra» (estándar Unicode) o «tecla muerta» (la marca espera a la siguiente letra; con espacio da el acento suelto ´ ` ^ ~ ¨).
- **NFC** opcional: e + ◌́ → é; ⌫ justo después quita solo la marca.
- **Políglota (⊕)**: selector de alfabeto y tecla ⊕ para recorrerlos; cada tecla ofrece primero sus equivalentes en los demás alfabetos (a → ɑ α а ა).

Catálogo generado con `tools/gen_unicode.py`.

## Símbolos, emoji y portapapeles

- **Símbolos** en 5 subpestañas: puntuación, unidades, matemáticas, monedas (incluidas U+20C2 rufiyaa y U+20C3 dírham de Unicode 18) y ordenantes textuales (º ª, 1.º, numeración circular y romana, viñetas, casillas).
- **Emoji 18.0** completo (1.923 emoji base, 332 con tonos de piel), nombres y palabras clave en español (CLDR), búsqueda con el propio teclado, recientes y tono por defecto. Datos: `tools/gen_emoji.py`.
- **Portapapeles**: historial con fijados; no guarda lo marcado como sensible ni lo copiado en campos de contraseña o incógnito.
- **Fuentes incluidas** (`tools/gen_fonts.py`): Noto recortadas a los caracteres del teclado (~0,6 MB) y Noto Color Emoji 18.0 (~4,9 MB, Android 13+). En Android 8–12, EmojiCompat con su fuente empaquetada.

## Personalización (app)

| Pantalla | Qué ajusta |
|---|---|
| Apariencia y tacto | Alturas (vertical/horizontal), separación, redondeo, tamaño de rótulos, margen; modo completo, a una mano, **flotante** (se arrastra por el asa) y **partido en horizontal**; fila de números, pistas, vista previa; vibración con **intensidad**, sonido y volumen, retardo de pulsación larga; gestos |
| Temas | Elegir, duplicar, editar, borrar, **exportar/importar** en JSON |
| Editor de tema | 13 colores con selector HSV + opacidad + hex y **contraste medido**; «Arreglar contraste»; forma, fuente, bordes, sombras; fondo liso, degradado o **imagen** (desenfoque y oscurecido) |
| Pestañas y alfabetos | Orden, visibilidad y alfabetos del Políglota (nunca deja el teclado sin letras) |
| Distribuciones | Editor visual: mover, intercambiar, cambiar texto/Mayús/variantes, anchos, insertar, borrar, deshacer y restablecer |

Todas las pantallas muestran una **vista previa en vivo** con el mismo código del teclado.

## Resto del hub

| Pantalla | Contenido |
|---|---|
| Escritura | Modo de diacríticos, NFC, barra rápida, sílabas hangul, mayúscula automática, doble espacio, macros, tono de piel por defecto, ocultar emoji no compatibles |
| Macros de texto | Crear, editar, activar/desactivar y borrar; pack inicial de AFI |
| Explorador Unicode | 40 bloques del teclado; búsqueda por código (U+0283), carácter pegado o nombre en inglés o español («agudo combinante», «letra minúscula griega alfa»); ficha con descomposición y copiar |
| Privacidad y memoria | Memoria por app (interruptor que borra al desactivar, lista de apps, olvidar), historial del portapapeles, recientes |
| Copia de seguridad | Exportar/importar ajustes, temas, distribuciones y macros; informe de lo importado y lo descartado |
| Acerca de | Versión, fuentes y licencias |

## Probar el teclado

1. Instala la app y ábrela.
2. «Abrir ajustes de teclados» → activa **Polyznasilovante**.
3. «Elegir teclado» → selecciónalo.
4. Escribe en el área de prueba (texto, búsqueda, correo, número, contraseña).

Gestos: pulsación larga = variantes (desliza para elegir) · ⌫ mantenido = borrado continuo · ⌫ deslizado a la izquierda = borrar palabra · deslizar el espacio = mover el cursor · mantener el espacio = selector de teclados · doble toque en ⇧ = Bloq Mayús · mantener ☺ = diacríticos.

## Sacar el APK

**Requisitos:** JDK 17 o superior (el de Android Studio vale) y Android SDK con la plataforma 36.

### Opción A · Android Studio
1. *File → Open* → carpeta `Polyznasilovante`. Espera a que termine *Gradle Sync*.
2. Para probar: botón ▶ con el móvil conectado (depuración USB activada).
3. Para el APK: *Build → Build App Bundle(s) / APK(s) → Build APK(s)*.
   Sale en `app/build/outputs/apk/debug/app-debug.apk`.

### Opción B · Terminal
```bash
./gradlew test                 # 104+ tests unitarios
./gradlew :app:assembleDebug   # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:assembleRelease # app/build/outputs/apk/release/app-release.apk (R8, más pequeño)
```
El APK release se firma con la clave de depuración salvo que definas tu keystore:
`POLY_KEYSTORE_FILE`, `POLY_KEYSTORE_PASSWORD`, `POLY_KEY_ALIAS`, `POLY_KEY_PASSWORD`.

### Opción C · GitHub Actions (sin instalar nada)
Sube el proyecto a un repositorio de GitHub. El workflow **Compilar APK** pasa los tests, genera
ambos APK, comprueba que el manifiesto final no tiene permiso de Internet y los adjunta como
artefacto (*Actions → ejecución → Artifacts → polyznasilovante-apk*). Para firmar con tu clave,
añade los secretos `POLY_KEYSTORE_BASE64`, `POLY_KEYSTORE_PASSWORD`, `POLY_KEY_ALIAS` y `POLY_KEY_PASSWORD`.

### Si la compilación falla
Copia el primer error de la pestaña *Build* (o de `./gradlew … --stacktrace`) y pásamelo: los
módulos de lógica se han compilado y probado, pero la UI en Compose no se pudo compilar en el
entorno donde se escribió (sin acceso a los repositorios de Google).

## Arquitectura

- **MVVM + flujo unidireccional.** Cada pantalla expone `StateFlow<UiState<T>>` (cargando, vacío,
  datos, error con reintento); el teclado, un único `ImeUiState` desde `KeyboardController`.
- **Errores sin excepciones.** Repositorios y cargadores devuelven `Outcome<T>`/`AppError`; un JSON roto
  o una base de datos inaccesible degradan a valores por defecto o distribuciones de respaldo con aviso.
- **Lógica pura en módulos JVM** (`:core:model`, `:core:unicode`, `:core:layouts`) y en `ime/engine`,
  probada sin emulador. Android solo en los bordes (servicio, Compose, Room, DataStore).
- **Datos como recursos**: distribuciones, emoji y diacríticos en JSON generados por `tools/*.py`
  desde fuentes oficiales (Unicode, CLDR).

## Estado

- [x] Fase 1 — proyecto y `:core:model`
- [x] Fase 2 — capa de datos
- [x] Fase 3 — teclado base con latín
- [x] Fase 4 — resto de alfabetos
- [x] Fase 5 — diacríticos y modo Políglota
- [x] Fase 6 — símbolos, emoji y portapapeles
- [x] Fase 7 — personalización
- [x] Fase 8 — app hub
- [x] Fase 9 — revisión, R8, CI y tests finales (104 tests de lógica)
