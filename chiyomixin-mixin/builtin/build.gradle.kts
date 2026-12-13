plugins {
    id("java")
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.24"
}

group = "net.azisaba"
version = "1.0.0"

repositories {
    mavenCentral()
    // ChiyoMixin - PaperMC's repository mirrors Mixin, so a Sponge outage does not break the build
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.spongepowered.org/repository/maven-public/") {
        content { includeGroup("org.spongepowered") }
    }
}

dependencies {
    paperweight.paperDevBundle("26.3.build.273-stable")
    compileOnly(project(":bridge"))
    compileOnly(project(":helper"))
    compileOnly("net.blueberrymc:native-util:2.2.0")
    compileOnly("net.fabricmc:sponge-mixin:0.17.5+mixin.0.8.7") // Fabric's Mixin fork, which supports Java 22-25
    compileOnly(annotationProcessor("io.github.llamalad7:mixinextras-common:0.5.5")!!)
    compileOnly("org.jetbrains:annotations:26.1.0")
}
