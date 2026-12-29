import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    kotlin("jvm")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

group = "com.toowhite.tool"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
    maven("https://maven.pkg.jetbrains.space/public/p/compose/dev")
    google()
}

dependencies {
    // Note, if you develop a library, you should use compose.desktop.common.
    // compose.desktop.currentOs should be used in launcher-sourceSet
    // (in a separate module for demo project and in testMain).
    // With compose.desktop.common you will also lose @Preview functionality
    implementation(compose.desktop.currentOs)
    implementation("org.jetbrains.compose.material:material-icons-extended:1.7.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation(platform("io.insert-koin:koin-bom:4.1.1"))
    implementation("io.insert-koin:koin-compose")
    implementation("io.insert-koin:koin-compose-viewmodel")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.9.0")
    implementation("com.github.javakeyring:java-keyring:1.0.4")

    testImplementation(kotlin("test-junit"))
    testImplementation("org.jetbrains.compose.ui:ui-test-junit4:${property("compose.version")}")
}

tasks.test {
    project.findProperty("logStressCount")?.toString()?.let {
        systemProperty("logStressCount", it)
    }
    project.findProperty("logStressBatchSize")?.toString()?.let {
        systemProperty("logStressBatchSize", it)
    }
    testLogging.showStandardStreams = true
}

compose.desktop {

    application {
        mainClass = "MainKt"

        nativeDistributions {
            modules("java.prefs", "jdk.unsupported", "jdk.crypto.ec")
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "加固签名渠道工具箱"
            packageVersion = "1.0.6"
            // 转换工具 https://convertico.com/
            windows {
                iconFile.set(project.file("src/main/resources/icon/app_icon.ico"))
            }
            // 转换工具 https://cloudconvert.com/
            macOS {
                iconFile.set(project.file("src/main/resources/icon/app_icon.icns"))
            }

            linux {
                iconFile.set(project.file("src/main/resources/icon/app_icon.png"))
            }
        }
        

        buildTypes.release.proguard {
            version.set("7.4.2")
            obfuscate.set(false)
            optimize.set(false)
            configurationFiles.from(project.file("compose-desktop.pro"))
        }
    }
}
