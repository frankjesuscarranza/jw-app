import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.compose.desktop.application.tasks.AbstractJLinkTask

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
    implementation(libs.composemediaplayer)
    testImplementation(libs.junit)
    testImplementation(compose.desktop.uiTestJUnit4)
}

val versionApp = "0.6.35"

// Del módulo de idiomas, solo los de la app y no los cientos que trae.
tasks.withType<AbstractJLinkTask>().configureEach {
    freeArgs.add("--include-locales=es,ca,en")
}

compose.desktop {
    application {
        mainClass = "es.frank.jwtablet.desktop.MainKt"
        jvmArgs += listOf(
            "-Dfile.encoding=UTF-8",
        )
        buildTypes.release.proguard {
            isEnabled.set(false)
        }
        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe)
            packageName = "JW App"
            packageVersion = versionApp
            description = "JW App — Texto diario y Biblia de estudio para Windows"
            vendor = "JW App"
            // Módulos necesarios para TLS/HTTPS contra jw.org, wol.jw.org y b.jw-cdn.org en jlink:
            modules(
                "java.instrument",
                "java.net.http",
                "java.security.jgss",
                "jdk.crypto.ec",
                "jdk.localedata", // los días y los meses en español y en catalán
                "jdk.unsupported",
            )
            windows {
                menu = true
                menuGroup = "JW App"
                shortcut = true
                dirChooser = true
                perUserInstall = true
                upgradeUuid = "8f4b2c19-7a3d-4e5b-9c21-6d4e8f1a2b3c"
                iconFile.set(project.file("src/main/resources/icono-jw-app.ico"))
            }
        }
    }
}
