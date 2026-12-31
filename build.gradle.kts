import java.util.jar.JarFile

plugins {
    kotlin("jvm") version(libs.versions.kotlin.get())
    alias(libs.plugins.shadow)
    alias(libs.plugins.pv.entrypoints)
    alias(libs.plugins.pv.java.templates)
    `maven-publish`
}

repositories {
    mavenCentral()
    mavenLocal()

    maven("https://repo.plasmoverse.com/snapshots")
    maven("https://repo.plasmoverse.com/releases")
    maven("https://jitpack.io/")
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://maven.lavalink.dev/snapshots")
    maven("https://maven.lavalink.dev/releases")
    maven("https://maven.topi.wtf/releases")
}

// Shadow's built-in "shadow" configuration lists its dependencies as external JARs
// in the manifest. These libraries are bundled and relocated inside the add-on.
val bundled = configurations.create("bundled") {
    isCanBeConsumed = false
}

dependencies {
    compileOnly(kotlin("stdlib-jdk8"))

    compileOnly(libs.pv.server)
    compileOnly(libs.pv.proxy)
    compileOnly("com.destroystokyo.paper:paper-api:1.16.5-R0.1-SNAPSHOT")

    bundled(libs.lavaplayer.youtube)

    bundled(libs.lavasrc) {
        exclude("org.jetbrains.kotlin")
        exclude("org.jetbrains.kotlinx")
    }

    bundled(libs.lavaplayer) {
        exclude("org.slf4j")
    }

    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks {
    java {
        toolchain.languageVersion.set(JavaLanguageVersion.of(11)) // lavaplayer supports only java 11
        withSourcesJar()
    }

    jar {
        archiveClassifier.set("dev")
    }

    val entrypoints = named("generateLoadersEntrypoints") {
        dependsOn("generateTemplates") // The generator reads BuildConstants.VERSION.
    }

    named<Jar>("sourcesJar") {
        // Gradle snapshots the generated resource roots even with a source-only filter.
        dependsOn(entrypoints)
        include("**/*.java", "**/*.kt")
    }

    val bukkitEntryPoint = "su/plo/voice/lavaplayer/BukkitEntryPoint.class"
    processResources {
        dependsOn(entrypoints)
        // Keep the compiled, optional integration instead of the generated hard dependency.
        exclude(bukkitEntryPoint)
        filesMatching("plugin.yml") {
            filter { line ->
                line.replaceFirst(Regex("""^depend\s*:"""), "softdepend:")
            }
        }
    }

    shadowJar {
        configurations = listOf(bundled)
        mergeServiceFiles()

        // The entrypoint generator declares PlasmoVoice as required. Check the shipped descriptor.
        doLast {
            JarFile(archiveFile.get().asFile).use { jar ->
                val entry = checkNotNull(jar.entries().asSequence().singleOrNull { it.name == "plugin.yml" }) {
                    "Expected exactly one plugin.yml in the shaded JAR"
                }
                val descriptor = jar.getInputStream(entry).bufferedReader().use { it.readText() }
                check(!Regex("""(?m)^depend\s*:""").containsMatchIn(descriptor))
                check(Regex("""(?m)^softdepend\s*:\s*(?:\[\s*|-[ \t]*)['"]?PlasmoVoice['"]?\s*]?\s*$""")
                    .containsMatchIn(descriptor)) { "Expected optional PlasmoVoice dependency in plugin.yml" }
                check(jar.entries().asSequence().count { it.name == bukkitEntryPoint } == 1) {
                    "Expected exactly one Bukkit entry point in the shaded JAR"
                }
                check(jar.manifest.mainAttributes.getValue("Class-Path") == null) {
                    "The shaded JAR must not reference external dependency JARs"
                }
            }
        }

        archiveBaseName.set(rootProject.name)
        archiveClassifier.set("")
        archiveAppendix.set("")

        relocate("org.apache", "su.plo.voice.lavaplayer.libs.org.apache")
        relocate("org.jsoup", "su.plo.voice.lavaplayer.libs.org.jsoup")
        relocate("com.fasterxml", "su.plo.voice.lavaplayer.libs.com.fasterxml")
        relocate("net.iharder", "su.plo.voice.lavaplayer.libs.net.iharder")
        relocate("ibxm", "su.plo.voice.lavaplayer.libs.ibxm")
        relocate("net.sourceforge", "su.plo.voice.lavaplayer.libs.net.sourceforge")
        relocate("org.json", "su.plo.voice.lavaplayer.libs.org.json")
        relocate("org.intellij", "su.plo.voice.lavaplayer.libs.org.intellij")
        relocate("org.jetbrains", "su.plo.voice.lavaplayer.libs.org.jetbrains")
        relocate("org.mozilla", "su.plo.voice.lavaplayer.libs.org.mozilla")

        relocate("dev.lavalink", "su.plo.voice.lavaplayer.libs.dev.lavalink")
        relocate("com.grack", "su.plo.voice.lavaplayer.libs.com.grack")
        relocate("com.github.topi314", "su.plo.voice.lavaplayer.libs.com.github.topi314")
        relocate("com.auth0", "su.plo.voice.lavaplayer.libs.com.auth0")
        relocate("dev.schlaubi", "su.plo.voice.lavaplayer.libs.dev.schlaubi")

        exclude("lavalink-plugins/**")

        relocate("com.sedmelluq", "su.plo.voice.lavaplayer.libs.com.sedmelluq") {
            exclude("com/sedmelluq/discord/lavaplayer/natives/**")
        }
        relocate("mozilla", "su.plo.voice.lavaplayer.libs.mozilla")
        relocate("certificates", "su.plo.voice.lavaplayer.libs.certificates")
    }

    test {
        useJUnitPlatform()
        val addonJar = shadowJar.flatMap { it.archiveFile }
        inputs.file(addonJar)
        systemProperty("addon.jar", addonJar.get().asFile)
    }

    build {
        dependsOn(shadowJar)
    }
}

shadow {
    addShadowVariantIntoJavaComponent = false
}

listOf("apiElements", "runtimeElements").forEach { configurationName ->
    configurations[configurationName].outgoing {
        artifacts.clear()
        artifact(tasks.shadowJar)
    }
}

configure<PublishingExtension> {
    publications.create<MavenPublication>(project.name) {
        from(components["java"])
    }

    repositories {
        // CI supplies the full snapshot version. Keep supporting the original -Psnapshot flag.
        if (project.version.toString().endsWith("-SNAPSHOT") || providers.gradleProperty("snapshot").isPresent) {
            maven("https://repo.plasmoverse.com/snapshots") {
                name = "PlasmoVerseSnapshots"

                credentials {
                    username = System.getenv("MAVEN_USERNAME")
                    password = System.getenv("MAVEN_PASSWORD")
                }
            }
        } else {
            maven("https://repo.plasmoverse.com/releases") {
                name = "PlasmoVerseReleases"

                credentials {
                    username = System.getenv("MAVEN_USERNAME")
                    password = System.getenv("MAVEN_PASSWORD")
                }
            }
        }
    }
}
