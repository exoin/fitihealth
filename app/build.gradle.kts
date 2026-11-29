import com.android.build.api.artifact.SingleArtifact
import javax.xml.parsers.DocumentBuilderFactory
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.w3c.dom.Element

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.fiti.sense"

    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.fiti.sense"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0-m0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.ui)

    testImplementation(libs.junit)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
}

abstract class VerifyNoInternetPermissionTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val mergedManifest: RegularFileProperty

    @TaskAction
    fun verify() {
        val manifestFile = mergedManifest.get().asFile
        val doc = DocumentBuilderFactory.newInstance()
            .apply { isNamespaceAware = true }
            .newDocumentBuilder()
            .parse(manifestFile)

        val permissionTags = listOf("uses-permission", "uses-permission-sdk-23")
        for (tag in permissionTags) {
            val nodes = doc.getElementsByTagName(tag)
            for (i in 0 until nodes.length) {
                val element = nodes.item(i) as Element
                val name = element.getAttributeNS(ANDROID_NS, "name")
                    .ifEmpty { element.getAttribute("android:name") }
                if (name == INTERNET_PERMISSION) {
                    throw GradleException(
                        "Manifest guard failed (R-002): Merged manifest contains forbidden " +
                            "permission '$INTERNET_PERMISSION' (disallowed before M12). " +
                            "File: ${manifestFile.absolutePath}"
                    )
                }
            }
        }
        logger.lifecycle(
            "Manifest guard passed (R-002): no $INTERNET_PERMISSION in ${manifestFile.name}"
        )
    }

    private companion object {
        const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
        const val INTERNET_PERMISSION = "android.permission.INTERNET"
    }
}

abstract class VerifyM0ManifestRulesTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val mergedManifest: RegularFileProperty

    @TaskAction
    fun verify() {
        val manifestFile = mergedManifest.get().asFile
        val doc = DocumentBuilderFactory.newInstance()
            .apply { isNamespaceAware = true }
            .newDocumentBuilder()
            .parse(manifestFile)

        // R-001: allowBackup must be explicitly false and backup exclusion rules must be set.
        val appNodes = doc.getElementsByTagName("application")
        if (appNodes.length != 1) {
            throw GradleException("Manifest check failed (R-001): expected exactly one <application> element.")
        }
        val appElement = appNodes.item(0) as Element
        val allowBackup = appElement.getAttributeNS(ANDROID_NS, "allowBackup")
            .ifEmpty { appElement.getAttribute("android:allowBackup") }
        if (allowBackup != "false") {
            throw GradleException(
                "Manifest check failed (R-001): android:allowBackup must be \"false\", found \"$allowBackup\"."
            )
        }
        val dataExtractionRules = appElement.getAttributeNS(ANDROID_NS, "dataExtractionRules")
            .ifEmpty { appElement.getAttribute("android:dataExtractionRules") }
        if (dataExtractionRules.isEmpty()) {
            throw GradleException(
                "Manifest check failed (R-001): android:dataExtractionRules must be configured."
            )
        }
        val fullBackupContent = appElement.getAttributeNS(ANDROID_NS, "fullBackupContent")
            .ifEmpty { appElement.getAttribute("android:fullBackupContent") }
        if (fullBackupContent.isEmpty()) {
            throw GradleException(
                "Manifest check failed (R-001): android:fullBackupContent must be configured."
            )
        }

        // R-003: no permissions at all in M0.
        val foundPermissions = mutableListOf<String>()
        for (tag in listOf("uses-permission", "uses-permission-sdk-23", "permission")) {
            val nodes = doc.getElementsByTagName(tag)
            for (i in 0 until nodes.length) {
                val element = nodes.item(i) as Element
                val name = element.getAttributeNS(ANDROID_NS, "name")
                    .ifEmpty { element.getAttribute("android:name") }
                foundPermissions.add("<$tag android:name=\"$name\" />")
            }
        }
        if (foundPermissions.isNotEmpty()) {
            throw GradleException(
                "Manifest check failed (R-003): M0 merged manifest must declare zero permissions, " +
                    "found: ${foundPermissions.joinToString(", ")}"
            )
        }

        logger.lifecycle(
            "M0 manifest check passed (R-001, R-003): allowBackup=false, backup exclusion rules set, 0 permissions in ${manifestFile.name}"
        )
    }

    private companion object {
        const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
    }
}

androidComponents.onVariants { variant ->
    val variantCap = variant.name.replaceFirstChar { it.uppercaseChar() }

    val noInternetGuard = tasks.register<VerifyNoInternetPermissionTask>(
        "verify${variantCap}NoInternetPermission"
    ) {
        group = "verification"
        description = "Fails the build if the ${variant.name} merged manifest contains android.permission.INTERNET (R-002)."
        mergedManifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
    }

    val m0ManifestCheck = tasks.register<VerifyM0ManifestRulesTask>(
        "verify${variantCap}M0ManifestRules"
    ) {
        group = "verification"
        description = "Verifies allowBackup=false and zero permissions in the ${variant.name} merged manifest (R-001, R-003)."
        mergedManifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
    }

    tasks.matching { it.name == "assemble$variantCap" }.configureEach {
        dependsOn(noInternetGuard, m0ManifestCheck)
    }
    tasks.named("check").configure {
        dependsOn(noInternetGuard, m0ManifestCheck)
    }
}
