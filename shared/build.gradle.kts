plugins {
    kotlin("multiplatform")
    id("com.android.library")
}
kotlin {
    androidTarget()
    jvm()
    sourceSets {
        val jvmTest by getting {
            dependencies { implementation("junit:junit:4.13.2") }
        }
    }
}
android {
    namespace = "com.lockrion.app.shared"
    compileSdk = (findProperty("android.compileSdk") as String).toInt()
    defaultConfig { minSdk = (findProperty("android.minSdk") as String).toInt() }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    kotlinOptions.jvmTarget = "17"
}
tasks.withType<JavaCompile>().configureEach {
    sourceCompatibility = "17"
    targetCompatibility = "17"
}
