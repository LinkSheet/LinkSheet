
import com.gitlab.grrfe.gradlebuild.Version
import com.gitlab.grrfe.gradlebuild.android.AndroidSdk
import com.gitlab.grrfe.gradlebuild.common.CompilerOption
import com.gitlab.grrfe.gradlebuild.extension.addCompilerOptions
import fe.build.dependencies.Grrfe
import fe.build.dependencies._1fexd

plugins {
    kotlin("plugin.compose")
    kotlin("plugin.serialization")
    id("com.android.library")
    id("kotlin-parcelize")
    id("com.gitlab.grrfe.android-build-plugin")
}

android {
    namespace = "app.linksheet.feature.app"
    compileSdk = app.linksheet.buildsrc.Sdk.CompileSdk
    compileSdkMinor = app.linksheet.buildsrc.Sdk.CompileSdkMinor

    defaultConfig {
        minSdk = AndroidSdk.MIN_SDK
    }

    kotlin {
        jvmToolchain(Version.JVM)
        compilerOptions.freeCompilerArgs.addCompilerOptions(CompilerOption.SkipPreReleaseCheck)
    }

    testFixtures.enable = true
}

dependencies {
    implementation(project(":lib-compose"))
    implementation(project(":lib-util"))
    implementation(project(":lib-api"))
    compileOnly(project(":lib-hidden-api"))

    api(Grrfe.std.coroutines)
    implementation(AndroidX.compose.material3)
    implementation(AndroidX.compose.ui)
    implementation(AndroidX.compose.ui.toolingPreview)
    implementation(AndroidX.compose.foundation)
    implementation(AndroidX.compose.material.icons.core)

    implementation(Grrfe.std.core)
    implementation(Grrfe.std.result.core)
    implementation("io.insert-koin:koin-compose:4.2.2")

    implementation(_1fexd.composeKit.core)
    implementation(_1fexd.composeKit.compose.core)
    implementation(_1fexd.composeKit.compose.component)
    implementation(_1fexd.composeKit.koin)
    implementation("com.github.linksheet.flavors:core:_")
    implementation("io.coil-kt.coil3:coil-core:_")
    implementation("io.coil-kt.coil3:coil-compose:_")
    implementation(Grrfe.gsonExt.core)
    implementation("io.github.reandroid:ARSCLib:_")
    implementation(AndroidX.core.ktx)

    testImplementation(Testing.robolectric)
    testImplementation(AndroidX.test.ext.junit.ktx)
    testImplementation(project(":test-core"))
    testImplementation(Grrfe.std.test)
    testImplementation(Grrfe.std.result.assert)
    testImplementation("com.willowtreeapps.assertk:assertk:_")

    testFixturesImplementation(platform("androidx.compose:compose-bom-alpha:_"))
    testFixturesImplementation(AndroidX.compose.ui)
}
