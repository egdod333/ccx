plugins {
    id("java")
}
group = "ccx"
version = "0.0"
repositories {
    maven(url = "https://repo.papermc.io/repository/maven-public/") {
        name = "papermc"
    }
    mavenCentral()
    maven("https://repo.momirealms.net/releases/")
}
dependencies {
    compileOnly("io.papermc.paper:paper-api:26.3.build.+")
    compileOnly("net.momirealms:craft-engine-core:26.11")
    compileOnly("net.momirealms:craft-engine-bukkit:26.11")
    //compileOnly("net.momirealms:craft-engine-bukkit-proxy:26.11")
}
