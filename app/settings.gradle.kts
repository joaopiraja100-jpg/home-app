pluginManagement {
    repositories {
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        google()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        // Google's mirror of Maven Central, first because the original refuses downloads when a cloud session asks for many.
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        google()
        mavenCentral()
    }
}

rootProject.name = "home-app"

include(":shared", ":android", ":desktop")
