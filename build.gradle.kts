plugins {
    kotlin("jvm") version "2.5.0-Beta2"
    id("com.gradleup.shadow") version "9.6.1"
}

repositories {
    google()
    mavenCentral()
    maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/")
    maven("https://repo.codemc.io/repository/maven-releases/")
    maven("https://repo.codemc.io/repository/maven-snapshots/")
    maven("https://repo.extendedclip.com/releases/")
}

dependencies {
    // everything we require
    compileOnly("org.spigotmc:spigot-api:26.1.1-R0.1-SNAPSHOT")
    implementation("org.bstats:bstats-bukkit:3.2.1")
    implementation("org.jetbrains.kotlin:kotlin-stdlib-jdk8")
    compileOnly("com.github.retrooper:packetevents-spigot:2.14.0")

    // integrations
    compileOnly("me.clip:placeholderapi:2.12.3")
}

kotlin {
    jvmToolchain(25)
}

tasks {
    test {
        useJUnitPlatform()
    }

    build {
        dependsOn(shadowJar)
    }

    processResources {
        val props = mapOf("version" to version)
        filesMatching("plugin.yml") {
            expand(props)
        }
    }

    // the plain jar has none of the dependencies in it, so it can't run on its own. the shadow jar is the one that can
    jar {
        enabled = false
    }

    shadowJar {
        minimizeJar = true
        archiveClassifier = ""

        dependencies {
            exclude { it.moduleGroup != "org.bstats" }
        }

        relocate("org.bstats", project.group.toString())

        // set deployDir in ~/.gradle/gradle.properties (or pass -PdeployDir=...) to build the jar straight into a plugins folder
        providers.gradleProperty("deployDir").orNull?.let { destinationDirectory = file(it) }
    }
}
