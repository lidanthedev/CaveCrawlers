plugins {
    java
    `maven-publish`
    id("com.gradleup.shadow") version "8.3.6"
    id("io.freefair.lombok") version "8.11"
    id("com.modrinth.minotaur") version "2.8.7"
}

group = "me.lidan"
version = project.findProperty("version")?.toString()?.takeUnless { it == "unspecified" } ?: "dev"

repositories {
    mavenCentral()
    mavenLocal()
    maven {
        url = uri("https://hub.spigotmc.org/nexus/content/repositories/snapshots/")
    }
    maven {
        name = "papermc-repo"
        url = uri("https://repo.papermc.io/repository/maven-public/")
    }
    maven {
        name = "sonatype"
        url = uri("https://oss.sonatype.org/content/groups/public/")
    }
    maven { url = uri("https://jitpack.io") }
    maven {
        name = "CodeMC"
        url = uri("https://repo.codemc.io/repository/maven-public/")
    }
    maven { url = uri("https://mvn.lumine.io/repository/maven-public/") }
    maven {
        url = uri("https://repo.extendedclip.com/content/repositories/placeholderapi/")
    }
    maven {
        url = uri("https://repo.granny.dev/snapshots/")
    }
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
    compileOnly("com.zaxxer:HikariCP:5.1.0")
    compileOnly("org.jdbi:jdbi3-core:3.45.4")
    compileOnly("org.jdbi:jdbi3-sqlobject:3.45.4")
    compileOnly("org.jetbrains:annotations:23.0.0")
    // waiting until dev.triumphteam:triumph-gui is updated for now using my fork
    implementation("com.github.lidanthedev:triumph-gui:3.1.14") {
        exclude(group = "com.google.code.gson", module = "gson")
    }
    implementation("io.github.revxrsal:lamp.common:4.0.0")
    implementation("io.github.revxrsal:lamp.bukkit:4.0.0")
    implementation("io.github.revxrsal:lamp.brigadier:4.0.0")
    compileOnly("net.dmulloy2:ProtocolLib:5.1.0")
    compileOnly("com.googlecode.json-simple:json-simple:1.1.1")
    compileOnly("com.github.MilkBowl:VaultAPI:1.7") {
        exclude(group = "org.bukkit", module = "bukkit")
    }
    compileOnly("io.lumine:Mythic-Dist:5.11.2")
    compileOnly("me.clip:placeholderapi:2.11.6")
    compileOnly("net.luckperms:api:5.4")
    compileOnly("com.github.drtshock:PlayerVaults:4.2.15") {
        isTransitive = false
    }
    implementation("com.github.cryptomorin:XSeries:13.7.0")
    implementation("dev.dejvokep:boosted-yaml:1.3.7")
    implementation("dev.dejvokep:boosted-yaml-spigot:1.5")
    implementation("com.github.Robotv2:PlaceholderAnnotationLib:v1.1.0")
    implementation("org.bstats:bstats-bukkit:3.2.1")

    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("com.h2database:h2:2.3.232")
    testImplementation("org.testcontainers:testcontainers-mysql:2.0.5")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter:2.0.5")
    testRuntimeOnly("com.mysql:mysql-connector-j:8.4.0")
    testRuntimeOnly("com.googlecode.json-simple:json-simple:1.1.1")
    testImplementation("org.mockito:mockito-core:5.14.2")
    testImplementation("com.github.MilkBowl:VaultAPI:1.7") {
        exclude(group = "org.bukkit", module = "bukkit")
    }
    testImplementation("io.lumine:Mythic-Dist:5.11.2")
    testImplementation("com.github.drtshock:PlayerVaults:4.2.15") {
        isTransitive = false
    }
    // MockBukkit publishes a JUnit 6 runtime edge; keep the existing JUnit 5 platform aligned.
    testImplementation("org.mockbukkit.mockbukkit:mockbukkit-v1.21:4.110.0") {
        exclude(group = "org.junit.jupiter", module = "junit-jupiter-api")
    }
    testImplementation("com.zaxxer:HikariCP:5.1.0")
    testImplementation("org.jdbi:jdbi3-core:3.45.4")
    testImplementation("org.jdbi:jdbi3-sqlobject:3.45.4")
    testImplementation("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
}

tasks.compileJava {
    options.compilerArgs.add("-parameters")
}

tasks.test {
    useJUnitPlatform()
}

// An isolated probe plugin for real Paper/ProtocolLib checks, never included in the main jar.
val compatibility by sourceSets.creating {
    compileClasspath += sourceSets.main.get().output + sourceSets.main.get().compileClasspath
}

tasks.register<Jar>("absorptionCompatibilityJar") {
    from(compatibility.output)
    from(sourceSets.main.get().output) {
        include("me/lidan/cavecrawlers/stats/Absorption*.class")
    }
    archiveClassifier.set("absorption-probe")
}

tasks.shadowJar {
    archiveClassifier.set(null as String?)
    relocate("revxrsal.commands", "me.lidan.cavecrawlers.lamp")
    relocate("dev.triumphteam.gui", "me.lidan.cavecrawlers.gui")
    relocate("com.cryptomorin.xseries", "me.lidan.cavecrawlers.xseries")
    relocate("dev.dejvokep.boostedyaml", "me.lidan.cavecrawlers.boostedyaml")
    relocate("fr.robotv2.placeholderannotationlib", "me.lidan.cavecrawlers.placeholderannotationlib")
    relocate("org.bstats", "me.lidan.cavecrawlers.bstats")
}

tasks.jar {
    enabled = false
}

tasks.named("build") {
    dependsOn(tasks.shadowJar)
}

val targetJavaVersion = 21
java {
    val javaVersion = JavaVersion.toVersion(targetJavaVersion)
    sourceCompatibility = javaVersion
    targetCompatibility = javaVersion
    if (JavaVersion.current() < javaVersion) {
        toolchain.languageVersion.set(JavaLanguageVersion.of(targetJavaVersion))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    if (targetJavaVersion >= 10 || JavaVersion.current().isJava10Compatible) {
        options.release.set(targetJavaVersion)
    }
}

tasks.processResources {
    val version = project.version.toString()
    val pluginVersion = if (version == "dev") {
        val commit = providers.exec { commandLine("git", "rev-parse", "--short", "HEAD") }.standardOutput.asText.get().trim()
        "$version+$commit"
    } else version
    val props = mapOf("version" to pluginVersion)
    inputs.properties(props)
    filteringCharset = "UTF-8"
    filesMatching("plugin.yml") {
        expand(props)
    }
}

tasks.register<Jar>("sourcesJar") {
    from(sourceSets.main.get().allSource)
    archiveClassifier.set("sources")
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            artifact(tasks.shadowJar)
            artifact(tasks.named("sourcesJar"))
            groupId = project.group.toString()
            artifactId = project.name
            version = project.version.toString()
        }
    }
}

modrinth {
    token.set(System.getenv("MODRINTH_TOKEN"))
    projectId.set("cavecrawlers")
    versionNumber.set(project.version.toString())
    versionName.set("CaveCrawlers ${project.version}")
    uploadFile.set(tasks.shadowJar)
    // shortcut: hand-kept list, add each new Minecraft release here
    gameVersions.addAll(
        "1.20", "1.20.1", "1.20.2", "1.20.3", "1.20.4", "1.20.5", "1.20.6",
        "1.21", "1.21.1", "1.21.2", "1.21.3", "1.21.4", "1.21.5", "1.21.6",
        "1.21.7", "1.21.8", "1.21.9", "1.21.10", "1.21.11",
        "26.1", "26.1.1", "26.1.2", "26.2", "26.3",
    )
    loaders.addAll("paper", "purpur")
    changelog.set("https://github.com/lidanthedev/CaveCrawlers/releases/tag/v${project.version}")
}
