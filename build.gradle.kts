plugins {
    java
    id("com.gradleup.shadow") version "9.6.1"
}

group = "dev.xcrafttm"
version = "1.0.0"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.okaeri.cloud/releases")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.3.build.277-stable")

    implementation("eu.okaeri:okaeri-configs-yaml-snakeyaml:6.1.0-beta.4")

    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("io.papermc.paper:paper-api:26.3.build.277-stable")
}

tasks {
    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(25)
        options.compilerArgs.addAll(listOf("-Xlint:unchecked", "-Xlint:deprecation"))
    }

    processResources {
        val props = mapOf("version" to project.version.toString())
        inputs.properties(props)
        filteringCharset = "UTF-8"
        filesMatching("plugin.yml") {
            expand(props)
        }
    }

    test {
        useJUnitPlatform()
    }

    jar {
        archiveClassifier.set("thin")
    }

    shadowJar {
        archiveClassifier.set("")
        relocate("eu.okaeri", "dev.xcrafttm.xclobby.libs.okaeri")
        relocate("org.yaml.snakeyaml", "dev.xcrafttm.xclobby.libs.snakeyaml")
        exclude("META-INF/versions/*/module-info.class")
        exclude("META-INF/maven/**")
    }

    assemble {
        dependsOn(shadowJar)
    }
}
