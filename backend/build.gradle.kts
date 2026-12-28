plugins {
    java
    id("org.springframework.boot") version "4.2.1"
}

group = "com.agendamentoestetica"
version = "0.1.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(platform(org.springframework.boot.gradle.plugin.SpringBootPlugin.BOM_COORDINATES))
    implementation(platform("org.springframework.modulith:spring-modulith-bom:2.2.0"))

    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-data-redis")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation("org.springframework.boot:spring-boot-starter-mail")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.modulith:spring-modulith-starter-core")
    // Só para saber se o servidor de e-mail recusou o endereço ou pediu para tentar depois.
    implementation("org.eclipse.angus:angus-mail")
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:3.3.1")
    implementation("org.dhatim:fastexcel:0.20.4")
    // A versão 4 exige Java 25.
    implementation("com.github.librepdf:openpdf:3.0.8")
    // Exigido pelo Argon2PasswordEncoder.
    runtimeOnly("org.bouncycastle:bcprov-jdk18on:1.87")
    runtimeOnly("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.postgresql:postgresql")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.boot:spring-boot-starter-security-test")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.springframework.modulith:spring-modulith-starter-test")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testImplementation("com.icegreen:greenmail:2.1.19")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-parameters", "-Xlint:all,-processing", "-Werror"))
}

tasks.test {
    useJUnitPlatform()
}

tasks.jar {
    enabled = false
}

/** Grava em packages/api-client o contrato OpenAPI que a API publica hoje. */
tasks.register<Test>("updateOpenApi") {
    group = "documentation"
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform()
    filter { includeTestsMatching("*OpenApiContractTests") }
    systemProperty("openapi.update", "true")
    outputs.upToDateWhen { false }
}
