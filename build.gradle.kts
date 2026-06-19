plugins {
	kotlin("jvm") version "1.9.25"
	kotlin("plugin.spring") version "1.9.25"
	id("org.springframework.boot") version "3.5.15"
	id("io.spring.dependency-management") version "1.1.7"
	jacoco
}

group = "com.allica"
version = "0.0.1-SNAPSHOT"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(21)
	}
}

repositories {
	mavenCentral()
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-data-r2dbc")
	implementation("org.springframework.boot:spring-boot-starter-webflux")
	implementation("org.springframework.boot:spring-boot-starter-security")
	implementation("org.springframework.boot:spring-boot-starter-oauth2-resource-server")
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springframework.boot:spring-boot-starter-actuator")
	// Flyway runs schema migrations over JDBC (it has no R2DBC support); H2 is in core.
	implementation("org.flywaydb:flyway-core")
	// Used directly by JwtService to mint/parse JWTs; version pinned by the Spring Boot BOM.
	implementation("com.nimbusds:nimbus-jose-jwt")
	// OpenAPI / Swagger UI for WebFlux (not managed by the Boot BOM, so versioned here).
	implementation("org.springdoc:springdoc-openapi-starter-webflux-ui:2.8.17")
	// Reactive Redis: distributed rate-limit backend (ratelimit.backend=redis).
	implementation("org.springframework.boot:spring-boot-starter-data-redis-reactive")
	implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
	implementation("io.projectreactor.kotlin:reactor-kotlin-extensions")
	implementation("org.jetbrains.kotlin:kotlin-reflect")
	implementation("org.jetbrains.kotlinx:kotlinx-coroutines-reactor")
	// On the compile classpath (not just runtime) for the H2 audit Trigger implementation.
	implementation("com.h2database:h2")
	runtimeOnly("io.r2dbc:r2dbc-h2")
	testImplementation("org.springframework.boot:spring-boot-starter-test")
	testImplementation("org.springframework.security:spring-security-test")
	testImplementation("io.projectreactor:reactor-test")
	testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
	testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test")
	testImplementation("io.mockk:mockk:1.13.13")
	testImplementation("org.testcontainers:junit-jupiter")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin {
	compilerOptions {
		freeCompilerArgs.addAll("-Xjsr305=strict")
	}
}

tasks.withType<Test> {
	useJUnitPlatform()
	// Dedicated test secret so tests never depend on a committed default.
	environment("JWT_SECRET", "integration-test-secret-that-is-at-least-32-bytes-long")
	// Disable rate limiting for the suite; RateLimitIntegrationTest re-enables it explicitly.
	environment("RATELIMIT_ENABLED", "false")
	finalizedBy(tasks.jacocoTestReport)
}

// Local-dev convenience only: `gradlew bootRun` gets a throwaway secret. The packaged app
// (java -jar) ships no default and requires JWT_SECRET to be set in the environment.
tasks.named<org.springframework.boot.gradle.tasks.run.BootRun>("bootRun") {
	environment("JWT_SECRET", "local-dev-secret-not-for-production-use-only-0123456789")
}

jacoco {
	toolVersion = "0.8.12"
}

tasks.jacocoTestReport {
	dependsOn(tasks.test)
	reports {
		xml.required.set(true)
		csv.required.set(true)
		html.required.set(true)
	}
}
