plugins {
    // The add-on conventions: group and version, soundstage-api, JUnit, the licence files and checkTranslations.
    id("armalib.addon")
    id("me.modmuss50.mod-publish-plugin")
}

base {
    archivesName.set("soundstage-visualizers")
}

armalibAddon {
    hostApi("com.nachtraben.soundstage:soundstage-api:${providers.gradleProperty("soundstage_api_version").get()}")
}

repositories {
    // Unreleased versions of soundstage-api are published as snapshots.
    maven("https://repo.armadeus.dev/snapshots") { content { includeGroup("com.nachtraben.soundstage") } }
}

// A language may lag behind English while its first version is machine-made; the game shows those keys in English.
armalibTranslations {
    allowIncomplete.set(true)
}

// Uploads to Modrinth and CurseForge: a dry run unless -Ppublish.live is given, which also needs both projects' ids.
val publishVersion = project.version.toString()
val publishLive = providers.gradleProperty("publish.live").isPresent
val modrinthProjectId = providers.gradleProperty("modrinth_project_id").orElse("")
val curseforgeProjectId = providers.gradleProperty("curseforge_project_id").orElse("")
val modrinthToken = providers.environmentVariable("MODRINTH_TOKEN").orElse(providers.gradleProperty("modrinth.token"))
val curseforgeToken = providers.environmentVariable("CURSEFORGE_TOKEN").orElse(providers.gradleProperty("curseforge.token"))
val publishChangelog = providers.fileContents(layout.projectDirectory.file("CHANGELOG.md")).asText.map { text ->
    val lines = text.lines()
    val start = lines.indexOfFirst { it.trim() == "## $publishVersion" }
    require(start >= 0) { "CHANGELOG.md has no section headed \"## $publishVersion\"" }
    val end = (start + 1 until lines.size).firstOrNull { lines[it].startsWith("## ") } ?: lines.size
    lines.subList(start + 1, end).joinToString("\n").trim()
}

publishMods {
    file.set(tasks.jar.flatMap { it.archiveFile })
    version.set(publishVersion)
    displayName.set("Soundstage Visualizers $publishVersion")
    changelog.set(publishChangelog)
    type.set(when (providers.gradleProperty("publish.type").orNull ?: "release") {
        "beta" -> BETA
        "alpha" -> ALPHA
        else -> STABLE
    })
    modLoaders.addAll("forge", "neoforge", "fabric")
    dryRun.set(!publishLive)
    val publishMinecraftVersions = providers.gradleProperty("publish_minecraft_versions").map { list -> list.split(',').map { it.trim() } }
    modrinth {
        accessToken.set(modrinthToken.orElse("dry-run"))
        projectId.set(modrinthProjectId)
        minecraftVersions.addAll(publishMinecraftVersions)
        environment.set(CLIENT_ONLY_SERVER_OPTIONAL)
        projectDescription.set(providers.fileContents(layout.projectDirectory.file("README.md")).asText
            .map { it.substringAfter("\n").trimStart() })
        requires { slug.set("soundstage") }
    }
    curseforge {
        accessToken.set(curseforgeToken.orElse("dry-run"))
        projectId.set(curseforgeProjectId)
        minecraftVersions.addAll(publishMinecraftVersions)
        javaVersions.addAll(JavaVersion.VERSION_17, JavaVersion.VERSION_21, JavaVersion.VERSION_25)
        client.set(true)
        requires(providers.gradleProperty("curseforge_soundstage_slug").get())
    }
}

// A live upload names its project and has a token; a dry run needs neither.
class Site(val label: String, val task: String, val key: String, val id: Provider<String>, val token: Provider<String>)
val sites = listOf(
    Site("Modrinth", "publishModrinth", "modrinth_project_id", modrinthProjectId, modrinthToken),
    Site("CurseForge", "publishCurseforge", "curseforge_project_id", curseforgeProjectId, curseforgeToken))

tasks.matching { it.name in setOf("publishMods", "publishModrinth", "publishCurseforge") }.configureEach {
    dependsOn("assemble")
    val snapshot = publishVersion.endsWith("-SNAPSHOT")
    val uploads = sites.filter { name == "publishMods" || name == it.task }
    doFirst {
        require(!snapshot) { "a -SNAPSHOT version is never uploaded to Modrinth or CurseForge" }
        if (publishLive) uploads.forEach { site ->
            require(site.id.get().isNotBlank()) { "${site.key} in gradle.properties is empty: ${site.label} has no project" }
            require(site.token.isPresent) { "no ${site.label} token: set it in the environment, never in the repository" }
        }
    }
}
