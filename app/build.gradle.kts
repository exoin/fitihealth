import com.android.build.api.artifact.SingleArtifact
import javax.xml.parsers.DocumentBuilderFactory
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.w3c.dom.Element

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.fiti.health.sensing"

    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.fiti.health.sensing"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0-m1b"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            ndk {
                abiFilters += listOf("arm64-v8a", "armeabi-v7a")
            }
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
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.sqlcipher.android)

    testImplementation(libs.junit)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)

    debugImplementation(platform(libs.androidx.compose.bom))
    debugImplementation(libs.androidx.compose.ui.test.manifest)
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

    @get:Input
    abstract val allowedSelfPermission: Property<String>

    @TaskAction
    fun verify() {
        val manifestFile = mergedManifest.get().asFile
        val expectedSelfPerm = allowedSelfPermission.get()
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

        // R-003: allow ONLY the single androidx.core signature-level DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION
        // self-permission (<permission> + <uses-permission>). Any other permission entry must fail the build.
        val sdk23Nodes = doc.getElementsByTagName("uses-permission-sdk-23")
        if (sdk23Nodes.length > 0) {
            val found = (0 until sdk23Nodes.length).map { i ->
                val el = sdk23Nodes.item(i) as Element
                el.getAttributeNS(ANDROID_NS, "name").ifEmpty { el.getAttribute("android:name") }
            }
            throw GradleException(
                "Manifest check failed (R-003): unexpected <uses-permission-sdk-23> entries: ${found.joinToString(", ")}"
            )
        }

        val usesPermNodes = doc.getElementsByTagName("uses-permission")
        val usesPermissions = (0 until usesPermNodes.length).map { i ->
            val el = usesPermNodes.item(i) as Element
            el.getAttributeNS(ANDROID_NS, "name").ifEmpty { el.getAttribute("android:name") }
        }
        val unexpectedUses = usesPermissions.filter { it != expectedSelfPerm }
        if (unexpectedUses.isNotEmpty() || usesPermissions.size != 1) {
            throw GradleException(
                "Manifest check failed (R-003): expected exactly one <uses-permission> " +
                    "('$expectedSelfPerm'), found ${usesPermissions.size}: ${usesPermissions.joinToString(", ")}"
            )
        }

        val permNodes = doc.getElementsByTagName("permission")
        val declaredPermissions = (0 until permNodes.length).map { i ->
            val el = permNodes.item(i) as Element
            val name = el.getAttributeNS(ANDROID_NS, "name").ifEmpty { el.getAttribute("android:name") }
            val level = el.getAttributeNS(ANDROID_NS, "protectionLevel")
                .ifEmpty { el.getAttribute("android:protectionLevel") }
            name to level
        }
        val invalidDeclared = declaredPermissions.filter { (name, level) ->
            name != expectedSelfPerm || level != "signature"
        }
        if (invalidDeclared.isNotEmpty() || declaredPermissions.size != 1) {
            throw GradleException(
                "Manifest check failed (R-003): expected exactly one signature-level <permission> " +
                    "('$expectedSelfPerm'), found ${declaredPermissions.size}: " +
                    declaredPermissions.joinToString(", ") { (n, l) -> "$n (protectionLevel=$l)" }
            )
        }

        logger.lifecycle(
            "M0 manifest check passed (R-001, R-003): allowBackup=false, backup exclusion rules set, " +
                "only signature-level $expectedSelfPerm present in ${manifestFile.name}"
        )
    }

    private companion object {
        const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
    }
}

abstract class VerifyDesignSystemGuardsTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceDir: DirectoryProperty

    @get:Input
    abstract val allowedThemeRelativePath: Property<String>

    @TaskAction
    fun verify() {
        val root = sourceDir.get().asFile
        val themeRelPath = allowedThemeRelativePath.get()
        val violations = mutableListOf<String>()

        val colorLiteralRegex = Regex("""\bColor\s*\(\s*0[xX][0-9a-fA-F_]+""")
        val dpLiteralRegex = Regex("""(?<![A-Za-z0-9_])(-?\d+(?:\.\d+)?|\(-?\d+(?:\.\d+)?\))\.dp\b""")
        val spLiteralRegex = Regex("""(?<![A-Za-z0-9_])(-?\d+(?:\.\d+)?|\(-?\d+(?:\.\d+)?\))\.sp\b""")
        val zeroDpRegex = Regex("""^\(?0(?:\.0+)?\)?\.dp$""")
        val forbiddenApis = listOf(
            "Brush gradient" to Regex("""\bBrush\s*\.\s*(linear|radial|sweep|horizontal|vertical)Gradient\b"""),
            "Modifier.blur" to Regex("""\.\s*blur\s*\("""),
            "Modifier.shadow" to Regex("""\.\s*shadow\s*\("""),
            "elevation API" to Regex("""\b(shadowElevation|tonalElevation|elevation)\b"""),
        )

        root.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .sortedBy { it.path }
            .forEach { file ->
                val relPath = file.relativeTo(root).invariantSeparatorsPath
                val isThemeFile = relPath == themeRelPath
                val strippedLines = stripKotlinCommentsPreservingLines(file.readText())

                strippedLines.forEachIndexed { index, line ->
                    val lineNumber = index + 1

                    for ((label, regex) in forbiddenApis) {
                        val match = regex.find(line)
                        if (match != null) {
                            violations += "$relPath:$lineNumber: forbidden $label ('${match.value}')"
                        }
                    }

                    if (!isThemeFile) {
                        colorLiteralRegex.findAll(line).forEach { match ->
                            violations += "$relPath:$lineNumber: color literal outside theme file ('${match.value}')"
                        }
                        dpLiteralRegex.findAll(line).forEach { match ->
                            if (!zeroDpRegex.matches(match.value)) {
                                violations += "$relPath:$lineNumber: .dp literal outside theme file ('${match.value}')"
                            }
                        }
                        spLiteralRegex.findAll(line).forEach { match ->
                            violations += "$relPath:$lineNumber: .sp literal outside theme file ('${match.value}')"
                        }
                    }
                }
            }

        if (violations.isNotEmpty()) {
            throw GradleException(
                "Design system guard failed (R-008) with ${violations.size} violation(s):\n" +
                    violations.joinToString("\n") { "  - $it" }
            )
        }

        logger.lifecycle(
            "Design system guard passed (R-008): zero unauthorized color/dimension literals or " +
                "gradient/blur/shadow/elevation APIs in ${root.path}"
        )
    }

    private fun stripKotlinCommentsPreservingLines(source: String): List<String> {
        val out = StringBuilder(source.length)
        var i = 0
        var inBlockComment = false
        var inString = false
        while (i < source.length) {
            val c = source[i]
            val next = if (i + 1 < source.length) source[i + 1] else '\u0000'
            when {
                inBlockComment -> {
                    if (c == '*' && next == '/') {
                        inBlockComment = false
                        i += 2
                    } else {
                        if (c == '\n') out.append('\n')
                        i++
                    }
                }
                inString -> {
                    out.append(c)
                    if (c == '\\' && i + 1 < source.length) {
                        out.append(next)
                        i += 2
                    } else {
                        if (c == '"') inString = false
                        i++
                    }
                }
                c == '/' && next == '/' -> {
                    while (i < source.length && source[i] != '\n') i++
                }
                c == '/' && next == '*' -> {
                    inBlockComment = true
                    i += 2
                }
                c == '"' -> {
                    inString = true
                    out.append(c)
                    i++
                }
                else -> {
                    out.append(c)
                    i++
                }
            }
        }
        return out.toString().lines()
    }
}

val designSystemGuard = tasks.register<VerifyDesignSystemGuardsTask>("verifyDesignSystemGuards") {
    group = "verification"
    description = "Fails the build on color/.dp/.sp literals outside FiTiTheme.kt (except 0.dp/Dp.Hairline) or gradient/blur/shadow/elevation APIs (R-008)."
    sourceDir.set(layout.projectDirectory.dir("src/main/java"))
    allowedThemeRelativePath.set("com/fiti/health/sensing/ui/theme/FiTiTheme.kt")
}

tasks.named("check").configure {
    dependsOn(designSystemGuard)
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
        description = "Verifies allowBackup=false and that only the androidx.core signature-level self-permission is present in the ${variant.name} merged manifest (R-001, R-003, R-006)."
        mergedManifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
        allowedSelfPermission.set(
            variant.applicationId.map { "$it.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION" }
        )
        mustRunAfter(noInternetGuard)
    }

    tasks.matching { it.name == "assemble$variantCap" }.configureEach {
        dependsOn(noInternetGuard, m0ManifestCheck, designSystemGuard)
    }
    tasks.named("check").configure {
        dependsOn(noInternetGuard, m0ManifestCheck)
    }
}
