# Br Music Wear Os

     ICONO:


<img width="112" height="112" alt="icono" src="https://github.com/user-attachments/assets/071b6b62-97f6-4ae3-aab5-2c7a619c97ca" />

     Pantalla de Inicio       


<img width="184" height="184" alt="01_inicio" src="https://github.com/user-attachments/assets/623c5aa7-ad55-4330-87e2-09f3d12fe050" />

          Ajustes             

<img width="184" height="184" alt="06_ajustes" src="https://github.com/user-attachments/assets/970141a8-ebbd-473b-a003-fb6f5f5ddc9b" /> 

          Podcast           

<img width="184" height="184" alt="05_podcasts" src="https://github.com/user-attachments/assets/d2e535a5-84c0-489d-a482-28396991f3b6" /> 

        Audiolibros


<img width="184" height="184" alt="04_audiolibros" src="https://github.com/user-attachments/assets/28d7e8cd-d996-4483-9e6f-ed4b84f2ad88" /> 





      Radio en Directo    
<img width="184" height="184" alt="03_radio" src="https://github.com/user-attachments/assets/d8443aa9-d424-468b-bfab-1782e92fd008" /> 


    Musica & Youtube Music 



<img width="184" height="184" alt="02_busqueda" src="https://github.com/user-attachments/assets/12b286e6-ed57-468e-b54a-e7c332430865" />
















*Único reproductor para Wear Os de música y audio de YouTube sin API y con motor propio.

Reproductor de música para **Wear OS** con búsqueda online, diseñado para la pantalla redonda del reloj, con el estilo visual de Brau Tecno Sport.




## Funciones

- **Música del reloj**: biblioteca local, búsqueda, favoritos y carpetas.
- **Fuentes online gratuitas y legales**: Audius, Internet Archive, Openverse, ccMixter
  y audiolibros de LibriVox.
- **Radio en directo**: ~50 000 emisoras del directorio Radio Browser.
- **Podcasts**: directorio iTunes + fyyd, con episodios desde el RSS.
- **YouTube solo audio** con motor propio en Wear OS.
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

(La aplicación ocupa un poco por youtube, tardará algo en instalar - Disfrutarla)

## Descargas: [Descargar APK](https://github.com/brau-tecno/Br.-Music-Wear-Os./releases).

Aplicación creada por el Youtuber [brau_tecno_sport](https://www.youtube.com/@brau_tecno_sport).
Puede COLABORAR con el proyecto acudiendo al canal y haciendo un REGALO O DONACION.


Un enorme agradecimiento a elJedai (https://github.com/eljedai), por su gran apoyo incondicional y colaboración.

## Licencia

GNU General Public License v3.0 (ver [LICENSE](LICENSE)).

## Aviso legal

Br Music no incluye ni distribuye música. Las descargas solo se ofrecen en las fuentes
cuya licencia o artista lo permiten. Respeta los derechos de autor.
