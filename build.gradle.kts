import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent

plugins {
    id("io.papermc.paperweight.patcher") version "2.0.0-beta.24"
}

paperweight {
    upstreams.paper {
        ref = providers.gradleProperty("paperRef")

        patchFile {
            path = "paper-server/build.gradle.kts"
            outputFile = file("chiyomixin-server/build.gradle.kts")
            patchFile = file("chiyomixin-server/build.gradle.kts.patch")
        }
        patchFile {
            path = "paper-api/build.gradle.kts"
            outputFile = file("chiyomixin-api/build.gradle.kts")
            patchFile = file("chiyomixin-api/build.gradle.kts.patch")
        }
        patchDir("paperApi") {
            upstreamPath = "paper-api"
            excludes = setOf("build.gradle.kts")
            patchesDir = file("chiyomixin-api/paper-patches")
            outputDir = file("paper-api")
        }
    }
}

val paperMavenPublicUrl = "https://repo.papermc.io/repository/maven-public/"

subprojects {
    apply(plugin = "java-library")
    apply(plugin = "maven-publish")

    extensions.configure<JavaPluginExtension> {
        toolchain {
            languageVersion = JavaLanguageVersion.of(25)
        }
    }

    repositories {
        mavenCentral()
        maven(paperMavenPublicUrl)
    }

    tasks.withType<AbstractArchiveTask>().configureEach {
        isPreserveFileTimestamps = false
        isReproducibleFileOrder = true
    }
    tasks.withType<JavaCompile> {
        options.encoding = Charsets.UTF_8.name()
        options.release = 25
        options.isFork = true
        options.compilerArgs.addAll(listOf("-Xlint:-deprecation", "-Xlint:-removal"))
    }
    // ChiyoMixin - Paper's checkstyle rules live in its paper-checkstyle project, which is not part of this build
    tasks.withType<Checkstyle>().configureEach {
        enabled = false
    }
    tasks.withType<Javadoc> {
        options.encoding = Charsets.UTF_8.name()
    }
    tasks.withType<ProcessResources> {
        filteringCharset = Charsets.UTF_8.name()
    }
    tasks.withType<Test> {
        testLogging {
            showStackTraces = true
            exceptionFormat = TestExceptionFormat.FULL
            events(TestLogEvent.STANDARD_OUT)
        }
    }

    extensions.configure<PublishingExtension> {
        repositories {
            /*
            maven("https://repo.papermc.io/repository/maven-snapshots/") {
                name = "paperSnapshots"
                credentials(PasswordCredentials::class)
            }
             */
        }
    }
}

// ChiyoMixin start - the distributable jar
//
// The jar is the normal Paper-style paperclip jar (it downloads the vanilla server from Mojang and patches it on
// first start). Mixin and MixinExtras are libraries of the server, and the server jar's main class
// (world.chiyomixin.mixin.launch.ChiyoMixinLauncher) loads the server through Mixin. Mixin modules go into
// <server root>/modules.
tasks.register<Copy>("createChiyoMixinJar") {
    group = "chiyomixin"
    description = "Creates the ChiyoMixin paperclip jar"

    val projectVersion = project.version.toString()
    dependsOn(":chiyomixin-server:createPaperclipJar")
    from(layout.projectDirectory.file("chiyomixin-server/build/libs/chiyomixin-paperclip-$projectVersion.jar"))
    rename { "ChiyoMixin-paperclip-$projectVersion.jar" }
    into(layout.buildDirectory.dir("libs"))
}
// ChiyoMixin end
