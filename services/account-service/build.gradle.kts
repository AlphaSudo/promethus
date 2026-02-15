plugins {
    java
    id("org.springframework.boot") version "3.2.3"
    id("io.spring.dependency-management") version "1.1.4"
    id("com.google.cloud.tools.jib") version "3.4.1"
}

group = "com.prometheus"
version = "0.0.1-SNAPSHOT"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

repositories {
    mavenCentral()
}

dependencies {
    // Spring Boot Starters
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    
    // Redis
    implementation("org.springframework.boot:spring-boot-starter-data-redis")
    
    // Security (OAuth2 Resource Server for Casdoor OIDC)
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-oauth2-resource-server")
    
    // OpenAPI Documentation
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:2.3.0")
    
    // Database
    runtimeOnly("org.postgresql:postgresql")
    
    // Flyway for migrations (PostgreSQL support included in flyway-core for Flyway 9.x / Spring Boot 3.2.x)
    implementation("org.flywaydb:flyway-core")
    
    // Rate Limiting
    implementation("com.bucket4j:bucket4j-core:8.7.0")
    
    // AOP for rate limit annotation
    implementation("org.springframework.boot:spring-boot-starter-aop")
    
    // JSON processing
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310")
    
    // DevTools for hot reload
    developmentOnly("org.springframework.boot:spring-boot-devtools")
    
    // Testing
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.security:spring-security-test")
    
    // Testcontainers
    testImplementation("org.testcontainers:testcontainers")
    testImplementation("org.testcontainers:junit-jupiter")
    testImplementation("org.testcontainers:postgresql")
}

tasks.withType<Test> {
    useJUnitPlatform()
}

// Enable Virtual Threads for bootRun
tasks.named<org.springframework.boot.gradle.tasks.run.BootRun>("bootRun") {
    jvmArgs = listOf(
        "-Dspring.threads.virtual.enabled=true"
    )
}

jib {
    from {
        // Use Docker Hub instead of ECR to avoid "No such host: public.ecr.aws" on restricted networks
        image = "eclipse-temurin:21-jre-alpine"
    }
    to {
        image = "account-service:latest"
    }
    outputPaths {
        tar = "build/jib-image.tar"
    }
    container {
        mainClass = "com.prometheus.account.AccountServiceApplication"
        ports = listOf("8080")
        jvmFlags = listOf("-Dspring.threads.virtual.enabled=true")
    }
}
