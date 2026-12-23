# Br Music

# El Application y el servicio de reproducción se instancian por nombre.
-keep class com.brautecno.brmusic.BrMusicApp { *; }
-keep class com.brautecno.brmusic.playback.PlaybackService { *; }
-keep class com.brautecno.brmusic.ui.ErrorActivity { *; }

# GeckoView: conserva sus clases y evita el error de clases de escritorio (java.beans).
-keep class org.mozilla.geckoview.** { *; }
-dontwarn java.beans.**
-dontwarn org.yaml.snakeyaml.**
-dontwarn org.mozilla.geckoview.**
