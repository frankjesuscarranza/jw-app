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
    implementation(libs.composemediaplayer)
    testImplementation(libs.junit)
    testImplementation(compose.desktop.uiTestJUnit4)
}

val versionApp = "0.6.34"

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
            targetFormats(TargetFormat.Deb, TargetFormat.AppImage)
            packageName = "jw-app"
            packageVersion = versionApp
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
                iconFile.set(project.file("src/main/resources/icono-jw-app.png"))
                debMaintainer = "JW App"
            }
        }
    }
}

tasks.register<Exec>("packageReleaseLinuxAppImage") {
    group = "compose desktop"
    description = "Empaqueta la distribución release en un fichero portátil .AppImage para Linux (x86_64)."
    dependsOn("createReleaseDistributable")
    workingDir = projectDir
    commandLine(
        "bash",
        rootProject.file("scripts/build-appimage.sh").absolutePath,
        versionApp,
        layout.buildDirectory.dir("compose/binaries/main-release/app/jw-app").get().asFile.absolutePath,
        layout.buildDirectory.dir("compose/binaries/main-release/appimage").get().asFile.absolutePath,
        file("src/main/resources/icono-jw-app.png").absolutePath,
    )
}
