plugins {
    id("com.gradleup.shadow") version "9.3.1" // bStats
    id("java-library")
    id("xyz.jpenilla.run-paper") version "3.0.2"
}

group = "pl.szczerbal.simplecommands"
// Version is defined in gradle.properties

// ============================================================
// Version Configuration
// ============================================================
val targetVersion = project.properties["mcVersion"]?.toString() ?: "1.21"

val supportedVersions = mapOf(
    "1.20" to "1.20-R0.1-SNAPSHOT",
    "1.20.1" to "1.20.1-R0.1-SNAPSHOT",
    "1.20.2" to "1.20.2-R0.1-SNAPSHOT",
    "1.20.4" to "1.20.4-R0.1-SNAPSHOT",
    "1.20.6" to "1.20.6-R0.1-SNAPSHOT",
    "1.21" to "1.21.1-R0.1-SNAPSHOT",
    "1.21.1" to "1.21.1-R0.1-SNAPSHOT",
    "1.21.3" to "1.21.3-R0.1-SNAPSHOT",
    "1.21.4" to "1.21.4-R0.1-SNAPSHOT",
    "1.21.5" to "1.21.5-R0.1-SNAPSHOT",
    "1.21.6" to "1.21.6-R0.1-SNAPSHOT",
    "1.21.7" to "1.21.7-R0.1-SNAPSHOT",
    "1.21.8" to "1.21.8-R0.1-SNAPSHOT",
    "1.21.9" to "1.21.9-R0.1-SNAPSHOT",
    "1.21.10" to "1.21.10-R0.1-SNAPSHOT",
    "1.21.11" to "1.21.11-R0.1-SNAPSHOT"
)

val selectedApi = supportedVersions[targetVersion]
    ?: supportedVersions["1.21"]
    ?: error("Unsupported version: $targetVersion. Supported: ${supportedVersions.keys}")

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    // LuckPerms API (optional integration)
    maven("https://repo.lucko.me/")
}

dependencies {
    implementation("org.bstats:bstats-bukkit:3.2.1") // bStats

    compileOnly("io.papermc.paper:paper-api:$selectedApi")
    // Soft dependency – only the API, never shaded into the JAR.
    compileOnly("net.luckperms:api:5.4")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(21)
}

tasks {
    // ============================================================
    // bStats Configuration (START)
    // ============================================================
    shadowJar {
        archiveFileName.set("SimpleCommands-${project.version}.jar")
        configurations = project.configurations.runtimeClasspath.map { setOf(it) }

        dependencies {
            // Only merge bStats into the final jar, no other dependencies
            exclude { it.moduleGroup != "org.bstats" }
        }

        // Relocate bStats into the plugin's package to avoid conflicts with other
        // plugins using bStats
        relocate("org.bstats", project.group.toString())
    }

    build {
        dependsOn(shadowJar)
    }
    // ============================================================
    // bStats Configuration (END)
    // ============================================================

    jar {
        // Zmieniono nazwę zwykłego pliku JAR, aby nie nadpisywał gotowego pliku z bStats
        archiveFileName.set("SimpleCommands-${project.version}-unshaded.jar")
    }

    processResources {
        val props = mapOf(
            "version" to project.version,
            "apiVersion" to "1.20"
        )
        inputs.properties(props)
        filesMatching("plugin.yml") {
            expand(props)
        }
    }

    runServer {
        minecraftVersion(targetVersion)
        jvmArgs("-Xms2G", "-Xmx2G", "-XX:+UseG1GC")
    }

    register("info") {
        group = "help"
        description = "Show build configuration"
        doLast {
            println("\n=== SimpleCommands Build Configuration ===")
            println("Target Minecraft Version: $targetVersion")
            println("Paper API: $selectedApi")
            println("Plugin Version: ${project.version}")
            println("Java: 21")
        }
    }
}
