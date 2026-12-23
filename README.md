# Br Music Wear Os

ICONO:


<img width="112" height="112" alt="icono" src="https://github.com/user-attachments/assets/071b6b62-97f6-4ae3-aab5-2c7a619c97ca" />

Pantalla de Inicio: 



<img width="184" height="184" alt="01_inicio" src="https://github.com/user-attachments/assets/623c5aa7-ad55-4330-87e2-09f3d12fe050" />







*Único reproductor para Wear Os de música y audio de YouTube sin API con motor propio.

Reproductor de música para **Wear OS** con búsqueda online, diseñado para la pantalla redonda del reloj, con el estilo visual de Brau Tecno Sport.

## Funciones

- **Música del reloj**: biblioteca local, búsqueda, favoritos y carpetas.
- **Fuentes online gratuitas y legales**: Audius, Internet Archive, Openverse, ccMixter
  y audiolibros de LibriVox.
- **Radio en directo**: ~50 000 emisoras del directorio Radio Browser.
- **Podcasts**: directorio iTunes + fyyd, con episodios desde el RSS.
- **YouTube solo audio** con GeckoView (motor propio; en Wear OS )
- **Descargas** de las fuentes que lo permiten, en la carpeta compartida Music/Br Music,
  con vista de tamaño y espacio libre antes de descargar.
- **Vibración al ritmo** de lo que suena (HapticGenerator, Android 12+).
- **Ajustes**: tema (oscuro por defecto), tamaño de letra, idioma (es-ES, en, de),
  colores, iconos de Inicio configurables, advertencias legales, registro de errores y créditos.

## Compilar

Requisitos: JDK 17 y Android SDK (compileSdk 37).

```
./gradlew :app:assembleDebug
```

El APK sale en `app/build/outputs/apk/debug/`. Incluye GeckoView, así que pesa bastante:
el proyecto genera un APK por arquitectura (ABI splits).

## Créditos

Aplicación creada por el Youtuber [brau_tecno_sport](https://www.youtube.com/@brau_tecno_sport).
Puede colaborar con el proyecto acudiendo al canal y haciendo un regalo o donación.

Un enorme agradecimiento a elJedai (https://github.com/eljedai), por su gran apoyo incondicional y colaboración.

## Licencia

GNU General Public License v3.0 (ver [LICENSE](LICENSE)).

## Aviso legal

Br Music no incluye ni distribuye música. Las descargas solo se ofrecen en las fuentes
cuya licencia o artista lo permiten. Respeta los derechos de autor.
