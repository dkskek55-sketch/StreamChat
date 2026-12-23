plugins {
    id("fabric-loom") version "1.18-SNAPSHOT"
    id("ploceus") version "1.18-SNAPSHOT"
    id("com.gradleup.shadow") version "9.2.2"
}

version = "${property("mod_version")}+mc${property("minecraft_version")}"
group = property("maven_group").toString()

base {
    archivesName.set(property("archives_base_name").toString())
}

repositories {
    maven("https://jitpack.io")
    mavenCentral()
}

val shade = configurations.create("shade")
configurations.named("implementation") {
    extendsFrom(shade)
}

dependencies {
    minecraft("com.mojang:minecraft:${property("minecraft_version")}")
    modImplementation("net.fabricmc:fabric-loader:${property("loader_version")}")
    mappings(ploceus.featherMappings(property("feather_build").toString()))

    shade("com.github.jwdeveloper.TikTok-Live-Java:Client:${property("tiktok_live_version")}") {
        isTransitive = true
    }
    shade("org.java-websocket:Java-WebSocket:1.5.5")
}

java {
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(8)
}

tasks.processResources {
    inputs.property("version", project.version)
    filesMatching("fabric.mod.json") {
        expand("version" to project.version)
    }
}

tasks.shadowJar {
    configurations = listOf(shade)
    archiveClassifier.set("dev-shadow")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    relocate("com.google.gson", "dev.streamchat.shadow.gson")
    relocate("com.google.protobuf", "dev.streamchat.shadow.protobuf")
    relocate("org.java_websocket", "dev.streamchat.shadow.websocket")
    relocate("org.slf4j", "dev.streamchat.shadow.slf4j")
    relocate("io.github.jwdeveloper", "dev.streamchat.shadow.tiktok")
    relocate("com.github.jwdeveloper", "dev.streamchat.shadow.tiktoklegacy")
    relocate("io.github.dependance", "dev.streamchat.shadow.dependance")
}

tasks.remapJar {
    dependsOn(tasks.shadowJar)
    inputFile.set(tasks.shadowJar.get().archiveFile)
    archiveClassifier.set("")
}

tasks.jar {
    archiveClassifier.set("thin")
}

tasks.named("build") {
    dependsOn(tasks.remapJar)
}
