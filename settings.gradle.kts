pluginManagement {
    providers.gradleProperty("armalib.buildLogic").orNull?.let { includeBuild(it) }
    val armalibVersion = providers.gradleProperty("armalib_version").get()
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://repo.armadeus.dev/snapshots") {
            content { includeGroupByRegex("dev\\.armadeus.*|armalib\\..*") }
        }
        maven("https://repo.armadeus.dev/releases") {
            content { includeGroupByRegex("dev\\.armadeus.*|armalib\\..*") }
        }
        // ArmaLib's plugin jar brings ModDevGradle.
        maven("https://maven.neoforged.net/releases/")
    }
    plugins {
        id("armalib.addon") version armalibVersion
        id("me.modmuss50.mod-publish-plugin") version "2.2.1"
    }
}

rootProject.name = "soundstage-visualizers"
