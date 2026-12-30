
import com.gitlab.grrfe.gradlebuild.Version
import com.gitlab.grrfe.gradlebuild.android.AndroidSdk
import com.gitlab.grrfe.gradlebuild.common.CompilerOption
import com.gitlab.grrfe.gradlebuild.common.KotlinCompilerArgs
import fe.build.dependencies.Grrfe
import fe.build.dependencies._1fexd

plugins {
    kotlin("plugin.compose")
    kotlin("plugin.serialization")
    id("com.android.library")
    id("com.gitlab.grrfe.android-build-plugin")
    id("de.infix.testBalloon")
}

android {
    namespace = "app.linksheet.feature.shizuku"
    compileSdk = app.linksheet.buildsrc.Sdk.CompileSdk
    compileSdkMinor = app.linksheet.buildsrc.Sdk.CompileSdkMinor

    defaultConfig {
        minSdk = AndroidSdk.MIN_SDK
    }

    kotlin {
        jvmToolchain(Version.JVM)
        with(compilerOptions.freeCompilerArgs) {
            addAll(KotlinCompilerArgs.createCompilerOptions(CompilerOption.CollectionLiterals))
        }
    }

    buildFeatures {
        aidl = true
        buildConfig = true
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
            enableAndroidTestCoverage = true
        }
    }
}

dependencies {
    implementation(project(":lib-api"))
    implementation(_1fexd.composeKit.ext.mozillaSupportBase)
    implementation(project(":lib-util"))
    implementation(project(":lib-compose"))
    implementation(project(":feature-app"))
    compileOnly(project(":lib-hidden-api"))
    implementation(AndroidX.lifecycle.viewModelKtx)
    implementation(AndroidX.compose.ui)
    implementation(AndroidX.compose.ui.toolingPreview)
    implementation(AndroidX.compose.material3)
    implementation(AndroidX.navigation.compose)

    implementation(_1fexd.composeKit.compose.core)
    implementation(_1fexd.composeKit.compose.layout)
    implementation(_1fexd.composeKit.compose.component)
    implementation(_1fexd.composeKit.compose.app)
    implementation(_1fexd.composeKit.compose.theme.core)
    implementation(_1fexd.composeKit.compose.theme.preference)
    implementation(_1fexd.composeKit.compose.dialog)
    implementation(_1fexd.composeKit.compose.route)
    implementation(_1fexd.composeKit.lifecycle.koin)
    implementation(_1fexd.composeKit.core)
    implementation(_1fexd.composeKit.koin)
    implementation(_1fexd.composeKit.process)
    implementation(_1fexd.composeKit.preference.core)
    implementation(_1fexd.composeKit.preference.compose.core)
    implementation(_1fexd.composeKit.preference.compose.core2)
    implementation(_1fexd.composeKit.preference.compose.mock)
    implementation(_1fexd.composeKit.preference.compose.mock2)
    implementation(_1fexd.composeKit.lifecycle.compose)
    implementation(Grrfe.gsonExt.core)
    implementation(AndroidX.compose.material.icons.core)
    implementation(AndroidX.compose.material.icons.extended)

    implementation(Koin.android)
    implementation(Koin.compose)

    implementation(Grrfe.std.core)
    implementation(Grrfe.std.process.core)
    implementation(Grrfe.std.coroutines)
    implementation(Grrfe.std.result.core)

    implementation("dev.rikka.shizuku:api:_")
    implementation("dev.rikka.shizuku:provider:_")
    implementation("org.lsposed.hiddenapibypass:hiddenapibypass:_")
    implementation("com.github.1fexd.hiddenapirefineplugin:runtime:_")

    implementation(AndroidX.core.ktx)

    testImplementation("de.infix.testBalloon:testBalloon-framework-core:_")
    testImplementation("de.infix.testBalloon:testBalloon-integration-robolectric:_")
    testImplementation(Testing.junit.jupiter.api)
    testRuntimeOnly(Testing.junit.jupiter.engine)
    testRuntimeOnly("org.junit.vintage:junit-vintage-engine:_")
    testImplementation(Testing.junit4)
    testImplementation(AndroidX.test.ext.junit.ktx)
    testImplementation(KotlinX.coroutines.test)
    testImplementation(project(":test-core"))
    testImplementation(testFixtures(project(":feature-app")))
    testImplementation(Grrfe.std.test)
    testImplementation(Grrfe.std.result.assert)
    testImplementation("com.willowtreeapps.assertk:assertk:_")
    testImplementation("org.robolectric:robolectric:_")
    debugImplementation(AndroidX.compose.ui.tooling)
}
