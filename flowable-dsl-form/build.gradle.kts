plugins {
    kotlin("plugin.serialization")
}

dependencies {
    implementation(project(":flowable-dsl-core"))
    implementation("org.flowable:flowable-form-model:8.0.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
}
