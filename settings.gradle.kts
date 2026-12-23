pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // GeckoView (motor de navegador propio, necesario en Wear OS).
        maven { url = uri("https://maven.mozilla.org/maven2/") }
    }
}

rootProject.name = "BrMusic"
include(":app")
