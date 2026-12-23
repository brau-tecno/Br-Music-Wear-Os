# Br Music

Reproductor de música para **Wear OS** con búsqueda online, inspirado en la idea de
Harmony-Music pero diseñado para pantalla redonda de reloj y con el estilo visual de Br Sport.
No es una copia: es una app nativa Wear OS en Kotlin + Compose for Wear OS (Wear Material 3).

## Qué hace

- Lee la música del reloj (MP3, FLAC, M4A/AAC, OGG, WAV…) y la muestra en una biblioteca,
  abierta desde el icono de smartwatch de Inicio (Inicio solo tiene accesos grandes).
- Dos búsquedas separadas desde Inicio: **música** (icono de nota musical) y **audiolibros**
  (icono de libro), más un icono de smartwatch que abre el audio almacenado en el reloj.
- Música online en catálogos gratuitos y legales: **Audius** (streaming), **Internet Archive**
  (streaming y descarga), **Openverse** (música Creative Commons, solo online) y **ccMixter**
  (música Creative Commons, descargable).
- **Audiolibros** de dominio público de **LibriVox** (por capítulos, descargables) e Internet
  Archive (colección LibriVox).
- Indica en cada resultado si se puede descargar (flecha) o solo escuchar online (nube).
- Reproduce en segundo plano con sesión multimedia (Media3/ExoPlayer), tanto archivos locales
  como pistas online, con botones de volumen −/+ junto a los controles.
- Atrás pausa la música y retrocede; el botón Inicio del sistema la deja sonando en segundo plano.
- Descargas con diálogo de progreso (porcentaje) y aviso de error con «Copiar error» si fallan;
  la canción descargada aparece en Descargas (se comparan las URIs por id de MediaStore).
- **Guardar para después**: al pausar música o un audiolibro se puede guardar la posición,
  se sugiere guardarla en una carpeta (o crear una nueva) y al volver a abrir la pista se
  reanuda en ese punto.
- Favoritos, también de pistas online.
- Carpetas (listas) propias: crear, añadir canciones, quitar canciones y borrar carpeta.
- Descarga canciones a la carpeta compartida `Música/Br Music` (MediaStore), accesible para
  otros reproductores, avisando antes del tamaño y del espacio libre, y permite borrar las
  descargas para liberar espacio.
- Carátulas: del archivo local o de la miniatura online.
- Ajustes: tema (oscuro por defecto / claro / sistema), tamaño de letra, idioma
  (español de España, inglés, alemán), color de los bordes, color de los botones,
  advertencias legales, registro de errores y créditos.
- Advertencias legales sobre música, derechos de autor y copyright.
- Créditos.
- Diálogo emergente de error con «Copiar error» y registro de errores local.

## Estado actual

- [x] Proyecto creado y compilando (Gradle 8.13 + AGP 8.13.2 + Kotlin 2.2.10 + JDK 17).
- [x] Release con R8/ofuscación compilado (`assembleRelease`).
- [x] Probado en emulador Wear OS redondo pequeño (~192 dp) y grande (~227 dp).
- [ ] Sync en la ventana de Android Studio: la apertura del proyecto necesita interacción
      en la GUI y no se pudo confirmar en el log. Sí se comprobó que el proyecto resuelve y
      compila usando el mismo directorio Gradle del IDE (`~/.var/app/.../gradle-home`).

## Identidad

- Nombre: **Br Music**
- Paquete: `com.brautecno.brmusic`
- Ubicación: `/home/brau/Documentos/Proyecto predeterminado/BrMusic`

## Decisiones técnicas

- **Kotlin + Compose for Wear OS** con `androidx.wear.compose:compose-material3` 1.6.0.
- **Media3** 1.11.1 (ExoPlayer + `MediaSessionService`) para reproducción y notificación.
- Combinación de build verificada en este equipo: **AGP 8.13.2 + Gradle 8.13 +
  Kotlin 2.2.10 + `jvmToolchain(17)`** (JDK 17 en `~/.jdks/jbr-17.0.14`). No subir a AGP 9.x.
- `compileSdk`/`targetSdk` 37, `minSdk` 30 (Wear OS 3).
- Permiso de Internet solo para los catálogos online (sin cuentas ni claves de API).
- **Fuentes online**: Audius (`https://api.audius.co`), Internet Archive (`archive.org`),
  Openverse (`api.openverse.org`, sin clave; 20 por página para uso anónimo, se piden 2 páginas),
  ccMixter (`ccmixter.org/api`) y LibriVox (`librivox.org/api`). Sin cuentas ni claves.
  Wikimedia Commons no se añadió: su búsqueda devuelve error «too busy» de forma constante (su
  audio llega igualmente por Openverse).
  - Audius: búsqueda y streaming. La descarga de Audius exige cuenta autenticada, así que
    no se ofrece (nunca se finge una descarga que fallaría).
  - Internet Archive: búsqueda, streaming, descarga y audiolibros.
  - YouTube se descartó: bloquea el streaming de terceros (no devuelve URL de audio sin
    token propio), así que no se muestra como fuente para no dar resultados que no suenan.
- Descargas vía **MediaStore** en `Música/Br Music` (almacenamiento compartido).
- Datos propios (favoritos, carpetas, mapa de descargas, metadatos online, posiciones
  guardadas, ajustes) en `SharedPreferences` + JSON.
- Español siempre de España (`es-ES`), textos en recursos `values`, `values-es`, `values-de`.
- Carátulas con `MediaMetadataRetriever` + caché en memoria reducida (96 px máx.), sin librerías.
- Estilo Br Sport: fondo degradado `#0B1F2A → #123E4A`, acento **naranja oscuro** `#FF6D00`,
  texto blanco y secundario `#B0BEC5`, tarjetas, botones y pop-ups redondeados con
  **borde de 2 dp**, títulos centrados y secciones agrupadas.
- Color por defecto de los **bordes: cian** `#00E5FF`; de los **botones/texto de acento:
  naranja oscuro** `#FF6D00` (ambos cambiables en Ajustes con 5 colores cada uno, guardados).
- Botones compactos: 38/40 dp visuales mínimo que crecen con el texto si el tamaño de
  letra es grande (la petición del usuario de hacerlos más pequeños prevalece sobre el
  mínimo de 48 dp de la guía en esos controles).
- Filas de canción de 38 dp mínimo (letra normal) y 54 dp mínimo con letra aumentada; si el
  texto es largo la fila crece en vez de recortar letras.
- Cajón de búsqueda compacto de una sola línea (36 dp).
- Diálogos: tarjeta en forma de píldora con scroll interno; el texto nunca se corta por el
  borde redondo (se desplaza).

## Reglas de Wear OS aplicadas

- Scroll vertical en todas las pantallas, con 16 dp arriba y 24 dp abajo dentro del contenido.
- Nada recortado en la pantalla redonda pequeña (~192 dp), letra normal y aumentada (1.3).
- Teclado: el botón atrás cierra primero el teclado y no sale de la pantalla.
- Botón atrás: pausa la canción y retrocede de verdad en la app; en Inicio, además, pide
  confirmación antes de salir.
- Botón Inicio del sistema: la reproducción continúa en segundo plano (servicio multimedia
  con notificación).
- Pantalla siempre encendida, liberada en modo ambiente y en segundo plano
  (`AmbientLifecycleObserver`).
- Modo oscuro por defecto.
- Al salir: se libera la sesión multimedia y se detiene el servicio (sin procesos residuales;
  el proceso en caché que mantiene el sistema no ejecuta nada).

## Pruebas realizadas en emulador

AVDs propios creados para la tarea y **borrados al terminar** (`BrMusicWear` 384×384 ~192 dp y
`BrMusicWearLarge` 454×454 ~227 dp).

- Instalación y arranque en ambos perfiles.
- Biblioteca con 6 pistas MP3 de prueba (3 con carátula incrustada).
- Reproducción real verificada con `dumpsys media_session` (estado PLAYING).
- Búsqueda con teclado Wear (entrada de texto) y sin reabrir el teclado al volver de una pista.
- Búsqueda de música y búsqueda de libros separadas (solo audiolibros en la segunda).
- Icono de smartwatch que abre «Audio almacenado» con la música del dispositivo.
- Búsqueda online real verificada con «piano» y «michael jackson»: resultados de Audius,
  Internet Archive y audiolibros, cada uno con su icono (nube = solo online, flecha = descarga).
- Streaming online verificado (estado PLAYING de una pista de Audius y de Archive).
- Descarga real de un audiolibro de Internet Archive a `Música/Br Music` (2.120.545 bytes,
  completo y visible por adb y MediaStore) con aviso previo de tamaño y espacio libre.
- Diálogo de confirmación de descarga legible y con los botones enteros en la pantalla pequeña.
- Guardar posición al pausar, sugerencia de carpeta, creación de carpeta nueva con la pista
  dentro («Relax») y reanudación verificada al reabrir la pista (empieza en 00:22).
- Favoritos (alta y baja).
- Carpeta nueva «Rock» y alta de canción en la carpeta (persistido en preferencias).
- Descarga local a `Música/Br Music` y borrado liberando espacio.
- Ajustes: tema claro, tamaño de letra grande (1,4), idioma español y alemán de recursos,
  color de bordes y color de botones (persistidos).
- Ajustes con secciones plegables (pulsas el botón y aparecen/desaparecen sus opciones,
  una abierta a la vez) y botones compactos (30-32 dp).
- Créditos, advertencias legales y registro de errores.
- Pantalla de error provocada con un fallo real: se muestra en proceso aparte con versión,
  fecha, dispositivo, traza y botón de copiar; el registro queda guardado en
  `files/logs/errores.log`.
- Salida de la app: servicio de reproducción detenido (0 `ServiceRecord`).
- Volumen −/+ del reproductor comprobado con `cmd media_session volume` (12 → 14 → 13)
  y con el porcentaje visible al pulsar (80 %).

## Build y prueba

```bash
cd /home/brau/Documentos/Proyecto predeterminado/BrMusic
JAVA_HOME=$HOME/.jdks/jbr-17.0.14 ./gradlew :app:assembleDebug
JAVA_HOME=$HOME/.jdks/jbr-17.0.14 ./gradlew :app:assembleRelease
```

## Advertencias legales (resumen in-app)

Br Music no incluye ni distribuye música. Se buscan catálogos gratuitos y legales (Audius e
Internet Archive) y solo se descarga lo que el artista o la licencia permiten. Hay que respetar
los derechos de autor. La app no recoge ni envía datos.

## Pendientes

- Confirmar el sync de Android Studio en una sesión con GUI.
- Antes de instalar en un dispositivo real: decidir si se borran datos de una instalación
  anterior o se conservan (regla 11.14). Ahora mismo no hay instalación previa en el reloj.
- Al pulsar «añadir a carpeta» en el reproductor, si la canción no está en ninguna carpeta existente, se ofrece la opción «Nueva carpeta» (o «Carpeta» en alemán / «Carpeta» en español) para crear una nueva y añadir la canción a ella.
- Prueba con «Dai Dai» de Shakira (2026-12-21): la entrada antigua de YouTube guardada en favoritos
  (youtube:fcnDmrtj6Sk) ya no lanza ERROR_CODE_IO_BAD_HTTP_STATUS: resolveStream solo intenta
  la uri si es una URL http real y, si no, muestra el aviso limpio «No se pudo reproducir».
  La búsqueda real encuentra 3 variantes en Audius, pero las tres responden 403
  «cid is blacklisted by this node»: el audio fue retirado del servidor de Audius y no se puede
  reproducir desde ninguna fuente libre (verificado también con curl desde el PC).
- Pistas retiradas del servidor: antes de reproducir se comprueba la fuente (1 byte). Si responde
  403/404/410, se oculta de los resultados (se guarda en `unavailable` de Store, persiste) y se
  avisa «La censura la ha retirado del servidor». Si no hay red, aviso de conexión.
  Verificado en emulador con «Dai Dai»: Audius devuelve 403 «cid is blacklisted»; tras el aviso
  las 3 variantes desaparecen de la búsqueda.
- Avisos de error cortos: en pantalla solo se muestra un mensaje breve («La censura la ha retirado
  del servidor» o «No se pudo reproducir…»); el detalle técnico completo queda en el registro de
  errores de Ajustes. Las pistas muertas se detectan también en segundo plano al buscar y se
  quitan solas de los resultados (verificado en emulador: desaparece en ~10 s sin tocarla).
- Radio (Radio Browser) y Podcasts (iTunes + fyyd) añadidos con sus iconos; verificado en emulador:
  Top 10 al entrar en cada pantalla, emisora sonando y episodio de podcast sonando.
- Las cargas de red de Radio/Podcasts/Top 10 se hacen en Dispatchers.IO (corregido NetworkOnMainThread).
- Inicio: pulsación larga en un icono para moverlo (izquierda/derecha); desde Ajustes > Iconos de
  Inicio se ocultan los que no se usen y el resto se recoloca sin huecos. Mínimo 4 iconos y Ajustes
  siempre visible. Verificado en emulador.
- gPodder (catálogo de podcasts) está caído (404); fyyd funciona sin clave y se usa como segundo
  directorio junto a iTunes.
- YouTube (investigado 2026-12-22): la búsqueda sin clave funciona por instancias públicas (Piped),
  pero el AUDIO está bloqueado en todas las vías probadas (Piped: 0 audioStreams; Invidious: 0;
  innertube WEB/ANDROID/IOS/TV: UNPLAYABLE sin poToken). Sin audio no se puede escuchar.
- YouTube con GeckoView (motor propio dentro del APK, WebView no existe en Wear OS):
  lista de vídeos (tendencias + los 3 más vistos del canal UCO5ZoqJHkcTKKDVRqq-DtMg intercalados),
  buscador y reproductor. Sin autoplay: el usuario pulsa play en la web móvil de YouTube;
  al pulsar se reinicia el contador del ciclo que oculta la imagen (solo audio) y se muestra
  «Reproduciendo solo audio». Verificado en emulador: AAudio started a 44,1 kHz con la imagen oculta.
- Vibración al ritmo en todas las reproducciones Media3 con HapticGenerator (Android 12+),
  enganchado a la sesión de audio del reproductor (verificado: efecto haptic_generator cargado).
  Además, barras animadas mientras suena en el reproductor.
- GeckoView omni 134 (la versión ya probada en Wear en este equipo), con useLegacyPackaging,
  y fijadas las versiones androidx/kotlin que exige la configuración AGP 8.13.2 validada.
  El APK de debug pesa ~556 MB por incluir todas las arquitecturas; con ABI splits se reduciría.
- Cierre 2026-12-22: release con R8 compilado (assembleRelease OK, reglas de GeckoView en proguard-rules.pro).
  ABI splits activados: arm64-v8a ~84 MB, armeabi-v7a ~81 MB, x86_64 ~89 MB (antes 556 MB universal).
  YouTube sin descarga (solo streaming; sus términos y derechos de autor no lo permiten).
- YouTube afinado 2026-12-22: la pantalla de consentimiento se acepta sola por el motor propio
  (URI javascript: que pulsa «Aceptar»; la cookie queda guardada y no vuelve a salir). Verificado
  en emulador: consentimiento superado, play del usuario, audio AAudio a 44,1 kHz con la imagen
  oculta y el aviso «Reproduciendo solo audio». El ciclo de limpieza se reinicia al pulsar play.
- YouTube mejorado 2026-12-22: tras pulsar play, nuestro reproductor tapa la web entera
  (título, barras animadas, pausa/play y volumen) para que no se puedan elegir otros vídeos.
  Bloqueo de anuncios/rastreadores integrado de Gecko + salto de anuncios en vídeo por inyección.
  Verificado en emulador: pausa (AAudio paused) y reanudación (started) funcionando.
- Radio sin emisoras caídas 2026-12-22: antes de ofrecer cada emisora se comprueba la fuente en paralelo
  (máx. 6 a la vez); si no responde 2xx/3xx no se muestra. Verificado: la primera emisora del Top 10 suena.
- Tarjeta del reproductor de YouTube centrada verticalmente y render más ligero (sin fuentes web,
  sin inflado de texto) con inyecciones cada 8 s para que vaya más fluido.
