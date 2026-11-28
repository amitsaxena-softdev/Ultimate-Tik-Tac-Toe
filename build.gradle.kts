plugins {
    application
    jacoco
}

group = "uttt"
version = "1.0.0"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 17
    options.encoding = "UTF-8"
    options.compilerArgs.add("-Xlint:all")
}

jacoco {
    toolVersion = "0.8.16"
}

tasks.test {
    useJUnitPlatform()
    finalizedBy(tasks.jacocoTestReport)
    systemProperty("java.awt.headless", "true") // UI tests render off-screen, also on CI
    testLogging {
        events("failed", "skipped")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

tasks.jacocoTestReport {
    reports {
        xml.required = true
        html.required = true
    }
}

application {
    mainClass = "uttt.Main"
}

// A self-contained, double-clickable JAR: the game has no runtime dependencies.
tasks.jar {
    manifest {
        attributes(
            "Main-Class" to application.mainClass,
            "Implementation-Title" to "Ultimate Tic-Tac-Toe",
            "Implementation-Version" to project.version,
        )
    }
}
