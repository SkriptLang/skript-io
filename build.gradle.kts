plugins {
    java
    id("xyz.jpenilla.run-paper") version "3.1.0"
}

group = "org.skriptlang"
version = "1.0.0"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.skriptlang.org/releases")
    maven("https://jitpack.io")
}

dependencies {
    implementation("net.kyori:adventure-api:4.26.1")
    implementation("org.jetbrains:annotations:26.1.0")
    implementation("com.github.Moderocky:Jupiter:1.0.3")
    implementation("com.github.Moderocky:Argo:1.1.4")

    compileOnly("io.papermc.paper:paper-api:1.21.5-R0.1-SNAPSHOT")
    compileOnly("com.github.SkriptLang:Skript:2.17.2")

    testImplementation("io.papermc.paper:paper-api:1.21.5-R0.1-SNAPSHOT")
    testImplementation("com.github.SkriptLang:Skript:2.17.2")
    testImplementation("junit:junit:4.13.2")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

tasks {
    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
    }

    jar {
        archiveFileName.set("skript.io.jar")
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE
        exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
        from({ configurations.runtimeClasspath.get().map { if (it.isDirectory) it else zipTree(it) } })
    }

    test {
        useJUnit()
    }

    runServer {
        minecraftVersion("1.21.5")
        jvmArgs("-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:6969")
    }
}
