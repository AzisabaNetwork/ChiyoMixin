plugins {
    id("java")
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
    compileOnly("net.blueberrymc:native-util:2.2.0")
    compileOnly("org.spongepowered:mixin:0.8.7")
    compileOnly("org.jetbrains:annotations:26.1.0")
}
