plugins {
    java
    id("com.gradleup.shadow") version "9.4.0"
}

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

repositories {
    mavenCentral()
}

dependencies {
    compileOnly("net.portswigger.burp.extensions:montoya-api:2025.10")
    implementation("com.fasterxml.jackson.core:jackson-databind:2.18.3")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.shadowJar {
    archiveBaseName.set("crossparamchecker")
    archiveClassifier.set("")
    mergeServiceFiles()

    relocate("com.fasterxml.jackson", "crossparamchecker.shaded.jackson")

    manifest {
        attributes["Implementation-Title"] = "CrossParam Checker"
        attributes["Implementation-Version"] = "1.0.0"
    }
}

tasks.jar {
    dependsOn(tasks.shadowJar)
    enabled = false
}
