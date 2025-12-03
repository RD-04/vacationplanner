    plugins {
    id("java-library")
    alias(libs.plugins.jetbrains.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}
java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}
kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11
    }
}

dependencies {
    implementation(libs.koog.agents)
    implementation(libs.koog.tools)
    implementation(libs.koog.executor.openai.client)
    implementation(libs.koog.features.event.handler)
    testImplementation(kotlin("test"))
    testImplementation(project(":model"))
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
    // For Groovy Gradle
    implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.7.1")
}

tasks.test {
    useJUnitPlatform() // use Junit as the test runner when possible
}
