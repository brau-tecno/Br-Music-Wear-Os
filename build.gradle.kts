// Br Music · configuración global
//
// Combinación verificada en este equipo (Android Studio flatpak):
//   AGP 8.13.2 + Gradle 8.13 + Kotlin 2.2.10 + jvmToolchain(17)
// No subir a AGP 9.x: el IDE falla en el sync (InternalPhasedActionAdapter).
plugins {
    id("com.android.application") version "8.13.2" apply false
    id("org.jetbrains.kotlin.android") version "2.2.10" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10" apply false
}

tasks.register("clean", Delete::class) {
    delete(rootProject.layout.buildDirectory)
}
