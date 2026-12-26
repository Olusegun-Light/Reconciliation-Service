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

	testImplementation(libs.spring.boot.test.webmvc)
	testImplementation(libs.spring.boot.test.validation)
	testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<Test> {
	useJUnitPlatform()
}
