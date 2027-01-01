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
    id("androidx.room3")
    id("com.google.devtools.ksp")
    id("com.gitlab.grrfe.android-build-plugin")
    id("de.infix.testBalloon")
}

android {
    namespace = "app.linksheet.feature.engine"
    compileSdk = app.linksheet.buildsrc.Sdk.CompileSdk
    compileSdkMinor = app.linksheet.buildsrc.Sdk.CompileSdkMinor

    defaultConfig {
        minSdk = AndroidSdk.MIN_SDK
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    kotlin {
        jvmToolchain(Version.JVM)
        compilerOptions.freeCompilerArgs.addCompilerOptions(CompilerOption.ContextParameters)
    }
}

room3 {
    schemaDirectory("$projectDir/schemas")

}

dependencies {
    implementation(project(":lib-util"))
    implementation(project(":lib-api"))
    implementation(_1fexd.composeKit.ext.mozillaSupportBase)
    implementation(project(":lib-compose"))
    implementation(project(":feature-app"))
    implementation(project(":feature-browser"))
    implementation(project(":feature-downloader"))
    implementation(project(":feature-libredirect"))
    implementation("com.github.linksheet.clearurlkt:core:_")
    implementation(project(":integration-embed-resolve"))
    implementation(project(":integration-amp2html"))
//    implementation(project(":sdk-common"))
    implementation("com.github.linksheet.flavors:sdk-common:_")

    implementation("androidx.room3:room3-runtime:_")
    ksp("androidx.room3:room3-compiler:_")


    implementation("io.coil-kt.coil3:coil-core:_")
    implementation("io.coil-kt.coil3:coil-compose:_")
    implementation("sh.calvin.reorderable:reorderable:_")
    implementation("org.jsoup:jsoup:_")
    implementation("me.saket.unfurl:unfurl:_")
    implementation(project(":integration-fastforward"))
    implementation(AndroidX.lifecycle.viewModel)
    implementation(AndroidX.room.common)
    implementation(AndroidX.compose.ui)
    implementation(AndroidX.compose.ui.toolingPreview)
    implementation(AndroidX.compose.material3)
    implementation(AndroidX.navigation.compose)
    implementation(_1fexd.composeKit.compose.core)
    implementation(_1fexd.composeKit.compose.component)
    implementation(_1fexd.composeKit.compose.app)
    implementation(_1fexd.composeKit.compose.dialog)
    implementation(_1fexd.composeKit.compose.route)
    implementation(_1fexd.composeKit.core)
    implementation(AndroidX.compose.material.icons.core)
    implementation(AndroidX.compose.material.icons.extended)
    implementation(Grrfe.std.core)
    implementation(Grrfe.std.time.core)
    implementation(Grrfe.std.uri)
    implementation(Grrfe.httpkt.core)
    implementation(Grrfe.gsonExt.core)
    implementation(Koin.android)
    implementation(Koin.compose)
    implementation(JetBrains.ktor.client.core)
    implementation(JetBrains.ktor.client.gson)
    implementation(JetBrains.ktor.client.okHttp)
    implementation(JetBrains.ktor.client.android)
    implementation(JetBrains.ktor.client.logging)
    implementation(JetBrains.ktor.client.contentNegotiation)
    implementation(JetBrains.ktor.client.json)
    implementation(JetBrains.ktor.client.encoding)
    implementation(JetBrains.ktor.plugins.serialization.gson)
    implementation("io.ktor:ktor-client-okhttp-jvm:_")
    implementation(KotlinX.coroutines.android)
    implementation("com.chrisjenx.yakcov:library-android:1.13.0-beta02")

    implementation(AndroidX.core.ktx)
    implementation(AndroidX.sqlite.ktx)

    implementation(KotlinX.serialization.json)
    implementation(KotlinX.serialization.protobuf)
    implementation(KotlinX.serialization.cbor)


    testImplementation("de.infix.testBalloon:testBalloon-framework-core:_")
    testImplementation("de.infix.testBalloon:testBalloon-integration-robolectric:_")
    implementation(testFixtures(project(":feature-app")))
    testImplementation(project(":test-core"))
    testImplementation(JetBrains.ktor.client.mock)
    testImplementation(Testing.robolectric)
    testImplementation(AndroidX.compose.ui.testJunit4)
    testImplementation(Koin.junit4)
    testImplementation("androidx.compose.runtime:runtime-saveable:_")
    debugImplementation(AndroidX.compose.ui.testManifest)
    testImplementation(KotlinX.coroutines.test)
    testImplementation(AndroidX.test.ext.junit.ktx)
    testImplementation(Grrfe.std.test)
    testImplementation(Grrfe.std.result.assert)
    testImplementation("com.willowtreeapps.assertk:assertk:_")
}
