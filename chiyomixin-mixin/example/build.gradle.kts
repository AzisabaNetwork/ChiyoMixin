plugins {
    id("java")
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.24"
}

group = "com.example"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    paperweight.paperDevBundle("26.3.build.273-stable")
    compileOnly("net.fabricmc:sponge-mixin:0.17.5+mixin.0.8.7") // Fabric's Mixin fork, which supports Java 22-25
    compileOnly(annotationProcessor("io.github.llamalad7:mixinextras-common:0.5.5")!!)
}

tasks {
    jar {
        manifest {
            attributes(mapOf(
                "MixinConfigs" to "example.mixins.json",
            ))
        }
    }
}
