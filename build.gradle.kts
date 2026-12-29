plugins {
    java
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spring.dependency.management)
}

group = "com.olusegunlight"
version = "0.0.1-SNAPSHOT"
description = "Matches bank statements against the ledger and tracks every break"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
}

springBoot {
    buildInfo()
}

dependencies {
    implementation(libs.spring.boot.starter.webmvc)
    implementation(libs.spring.boot.starter.validation)
    implementation(libs.springdoc.webmvc.ui)
    implementation(libs.bundles.persistence)
    implementation(libs.jackson.dataformat.csv)
    implementation(libs.jackson.dataformat.xml)
    implementation(libs.spring.boot.starter.kafka)
    implementation(libs.spring.boot.starter.batch.jdbc)
    implementation(libs.spring.boot.starter.data.mongodb)
    runtimeOnly(libs.postgresql)

    testImplementation(libs.spring.boot.test.webmvc)
    testImplementation(libs.spring.boot.test.validation)
    testImplementation(libs.bundles.persistence.test)
    testImplementation(libs.bundles.testcontainers.postgres)
    testImplementation(libs.spring.boot.test.kafka)
    testImplementation(libs.testcontainers.kafka)
    testImplementation(libs.awaitility)
    testImplementation(libs.spring.boot.test.batch)
    testImplementation(libs.spring.boot.test.data.mongodb)
    testImplementation(libs.testcontainers.mongodb)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<Test> {
    useJUnitPlatform()
}

tasks.register("serviceInfo") {
    group = "help"
    description = "Prints the service name, version and Java version"
    val name = project.name
    val version = project.version
    val javaVersion = java.toolchain.languageVersion
    doLast {
        println("$name $version (Java ${javaVersion.get()})")
    }
}
