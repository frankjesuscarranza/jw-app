import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.jetbrains.compose)
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(project(":core"))
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.components.resources)
    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.jetbrains.lifecycle.viewmodel.compose)
    implementation(libs.jetbrains.lifecycle.runtime.compose)
    implementation(libs.coil3.compose)
    implementation(libs.coil3.network.okhttp)
    testImplementation(libs.junit)
}

compose.desktop {
    application {
        mainClass = "es.frank.jwtablet.desktop.MainKt"
        jvmArgs += listOf(
            "-Dfile.encoding=UTF-8",
        )
        nativeDistributions {
            targetFormats(TargetFormat.Deb, TargetFormat.AppImage)
            packageName = "jw-app"
            packageVersion = "0.6.20"
            description = "JW App — Texto diario y Biblia de estudio para Linux"
            vendor = "JW App"
            // Módulos necesarios para TLS/HTTPS contra jw.org, wol.jw.org y b.jw-cdn.org en jlink:
            modules(
                "java.instrument",
                "java.net.http",
                "java.security.jgss",
                "jdk.crypto.ec",
                "jdk.unsupported",
            )
            linux {
                shortcut = true
                menuGroup = "Education"
            }
        }
    }
}
