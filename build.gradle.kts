import com.github.benmanes.gradle.versions.updates.DependencyUpdatesTask

plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kover) apply false
    alias(libs.plugins.vanniktechPublishing) apply false
    alias(libs.plugins.ktlint) apply false

    alias(libs.plugins.download)
    alias(libs.plugins.versions)
}

// ./gradlew checkAll — run before opening a PR / committing: the checks CI runs (.github/workflows/dev.yml `check`), plus type-resolved detekt and ktlint on the root *.gradle.kts files, minus assemble and publishing.
tasks.register("checkAll") {
    group = "verification"
    description = "Run detekt (with type resolution), ktlint, the ABI check, and all unit tests (with coverage verification) like CI does"
    dependsOn(
        ":dbtools-room:detektAll",
        ":dbtools-room:check", // allTests (jvm, androidHostTest, linuxX64) + checkKotlinAbi + koverVerify + detekt + ktlintCheck
        ":ktlintCheck" // root *.gradle.kts files
    )
}

// ===== ktlint =====
// download the shared .editorconfig (ktlint rules + IntelliJ code style) to the project root; one file covers every module
// delete .editorconfig to pick up a newer version from the server (./gradlew clean does not remove it)
tasks.register<de.undercouch.gradle.tasks.download.Download>("downloadEditorConfig") {
    download {
        onlyIf { !rootProject.file(".editorconfig").exists() }
        src("https://mobile-cdn.churchofjesuschrist.org/android/build/ktlint/v1/editorconfig-latest")
        dest(rootProject.file(".editorconfig"))
    }
}

// ./gradlew ktlintCheck or ./gradlew ktlintFormat (rules configured in .editorconfig)
allprojects {
    apply(plugin = rootProject.libs.plugins.ktlint.get().pluginId)

    configure<org.jlleitschuh.gradle.ktlint.KtlintExtension> {
        version.set(rootProject.libs.versions.ktlintEngine.get())
        filter {
            exclude { it.file.path.contains("${File.separator}build${File.separator}") }
        }
    }

    // ktlint (and Android Studio) only find .editorconfig in the project dir or its parents, so it is downloaded to the root (git ignored)
    tasks.withType<org.jlleitschuh.gradle.ktlint.tasks.BaseKtLintCheckTask>().configureEach {
        dependsOn(":downloadEditorConfig")
    }
    // ktlint 2.x depends on Guava (via the Kotlin Analysis API), which publishes both android and jre variants.
    // The ktlint-gradle plugin's configurations don't request a JVM environment, so Gradle can't choose; ask for the jre one.
    configurations.matching { it.name.startsWith("ktlint") }.configureEach {
        attributes {
            attribute(TargetJvmEnvironment.TARGET_JVM_ENVIRONMENT_ATTRIBUTE, objects.named(TargetJvmEnvironment.STANDARD_JVM))
        }
    }
}

// ===== Gradle Dependency Check =====
// ./gradlew dependencyUpdates -Drevision=release
// ./gradlew dependencyUpdates -Drevision=release --refresh-dependencies
tasks.withType<DependencyUpdatesTask> {
    rejectVersionIf {
        isNonStable(
            version = candidate.version,
            includeStablePreRelease = false
        )
    }
}

fun isNonStable(version: String, includeStablePreRelease: Boolean): Boolean {
    val stablePreReleaseKeyword = listOf("RC", "BETA").any { version.uppercase().contains(it) }
    val stableKeyword = listOf("RELEASE", "FINAL", "GA").any { version.uppercase().contains(it) }
    val regex = "^[0-9,.v-]+$".toRegex()
    val isStable = if (includeStablePreRelease) {
        stableKeyword || regex.matches(version) || stablePreReleaseKeyword
    } else {
        stableKeyword || regex.matches(version)
    }
    return isStable.not()
}
