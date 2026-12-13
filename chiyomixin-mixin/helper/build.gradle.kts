plugins {
    id("java")
    id("com.gradleup.shadow") version "9.4.1"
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

val asmVersion = "9.11.1"

dependencies {
    compileOnly(project(":bridge"))
    implementation("net.blueberrymc:native-util:2.2.0")
    implementation("org.ow2.asm:asm:${asmVersion}")
    implementation("org.ow2.asm:asm-util:${asmVersion}")
    implementation("org.ow2.asm:asm-tree:${asmVersion}")
    implementation("org.ow2.asm:asm-analysis:${asmVersion}")
    implementation("org.ow2.asm:asm-commons:${asmVersion}")
    compileOnly("net.fabricmc:sponge-mixin:0.17.5+mixin.0.8.7") // Fabric's Mixin fork, which supports Java 22-25
    compileOnly("org.jetbrains:annotations:26.1.0")
}
