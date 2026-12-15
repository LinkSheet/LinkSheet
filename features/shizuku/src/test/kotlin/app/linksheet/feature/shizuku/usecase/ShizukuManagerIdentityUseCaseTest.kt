package app.linksheet.feature.shizuku.usecase

import app.linksheet.feature.shizuku.createCertificateHash
import app.linksheet.feature.shizuku.createSignature
import app.linksheet.feature.shizuku.createTestManager
import app.linksheet.feature.shizuku.preference.ShizukuManager
import app.linksheet.feature.shizuku.shizukuRobolectricTestSuite
import assertk.assertThat
import assertk.assertions.*
import de.infix.testBalloon.framework.core.TestConfig
import de.infix.testBalloon.framework.core.testSuite
import de.infix.testBalloon.integration.robolectric.RobolectricTestSuiteContent
import fe.composekit.core.PackageSignatureInfo
import fe.linksheet.testlib.core.baseTest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList

val ShizukuManagerIdentityUseCaseTestSuite by testSuite(testConfig = TestConfig.baseTest()) {
    shizukuRobolectricTestSuite<ShizukuManagerIdentityUseCaseTestSuiteImpl>()
}

internal class ShizukuManagerIdentityUseCaseTestSuiteImpl : RobolectricTestSuiteContent({
    val packageName = "com.example.manager"
    val signatureA = createSignature("A")
    val signatureB = createSignature("B")
    val pinA = createCertificateHash("A")
    val pinB = createCertificateHash("B")
    val selection = createTestManager(packageName = packageName)

    fun checkManager(
        selection: ShizukuManager?,
        getSignatureInfo: (String) -> PackageSignatureInfo?,
    ): ShizukuManagerIdentity {
        return ShizukuManagerIdentityUseCase(getSignatureInfo).checkManager(selection)
    }

    test("no selection is not selected") {
        val check = checkManager(selection = null, getSignatureInfo = { error("Must not read signatures") })

        assertThat(check).isEqualTo(ShizukuManagerIdentity.NotSelected)
    }

    test("invalid selections fail closed without reading signatures") {
        val invalidSelections = listOf(
            selection.copy(packageName = " "),
            selection.copy(certs = emptyList()),
            selection.copy(certs = listOf(" ")),
            selection.copy(certs = listOf(pinA.value, pinB.value)),
            selection.copy(certs = listOf("abc123")),
        )

        for (invalidSelection in invalidSelections) {
            val check = checkManager(
                selection = invalidSelection,
                getSignatureInfo = { error("Must not read signatures") }
            )
            assertThat(check).isEqualTo(ShizukuManagerIdentity.CertMismatch)
        }
    }

    test("valid single signer is verified") {
        var checkedPackage: String? = null

        val check = checkManager(
            selection = selection,
            getSignatureInfo = { packageName ->
                checkedPackage = packageName
                PackageSignatureInfo.History(arrayOf(signatureA))
            }
        )

        assertThat(check).isEqualTo(ShizukuManagerIdentity.Verified(packageName))
        assertThat(checkedPackage).isEqualTo(packageName)
    }

    test("valid rotated single signer is verified") {
        val check = checkManager(
            selection = selection,
            getSignatureInfo = { PackageSignatureInfo.History(arrayOf(signatureA, signatureB)) }
        )

        assertThat(check).isEqualTo(ShizukuManagerIdentity.Verified(packageName))
    }

    test("missing package is not installed") {
        val check = checkManager(selection = selection, getSignatureInfo = { null })

        assertThat(check).isEqualTo(ShizukuManagerIdentity.NotInstalled)
    }

    test("untrusted signature models are certificate mismatches") {
        val signatureModels = listOf(
            PackageSignatureInfo.History(arrayOf(signatureB)),
            PackageSignatureInfo.MultipleSigners(arrayOf(signatureA)),
        )

        for (signatureModel in signatureModels) {
            val check = checkManager(selection = selection, getSignatureInfo = { signatureModel })
            assertThat(check).isEqualTo(ShizukuManagerIdentity.CertMismatch)
        }
    }

    test("multiple signer model contains every pin") {
        val multipleSelection = selection.copy(
            certs = listOf(pinA.value, pinB.value),
            multipleSigners = true,
        )

        val check = checkManager(
            selection = multipleSelection,
            getSignatureInfo = { PackageSignatureInfo.MultipleSigners(arrayOf(signatureA, signatureB)) }
        )

        assertThat(check).isEqualTo(ShizukuManagerIdentity.Verified(packageName))
    }

    test("only verified is usable") {
        assertThat(ShizukuManagerIdentity.NotSelected.isUsable).isFalse()
        assertThat(ShizukuManagerIdentity.Verified(packageName).isUsable).isTrue()
        assertThat(ShizukuManagerIdentity.NotInstalled.isUsable).isFalse()
        assertThat(ShizukuManagerIdentity.CertMismatch.isUsable).isFalse()
    }

    test("observed manager identities include their matching verification results") {
        val otherSelection = selection.copy(certs = listOf(pinB.value))
        val useCase = ShizukuManagerIdentityUseCase(
            getSignatureInfo = { PackageSignatureInfo.History(arrayOf(signatureA)) }
        )

        val managers = useCase.observeManagersWithIdentity(flowOf(selection, otherSelection)).toList()

        assertThat(managers).containsExactly(
            ShizukuManagerWithIdentity(selection, ShizukuManagerIdentity.Verified(packageName)),
            ShizukuManagerWithIdentity(otherSelection, ShizukuManagerIdentity.CertMismatch),
        )
    }

    test("observed managers emit null for unverified selections") {
        val otherSelection = selection.copy(certs = listOf(pinB.value))
        val useCase = ShizukuManagerIdentityUseCase(
            getSignatureInfo = { PackageSignatureInfo.History(arrayOf(signatureA)) }
        )

        val managers = useCase.observeManagers(flowOf(selection, otherSelection)).toList()

        assertThat(managers).containsExactly(selection, null)
    }

    test("history selection pins only the latest certificate") {
        val signatureModels = listOf(
            PackageSignatureInfo.History(arrayOf(signatureA)) to selection,
            PackageSignatureInfo.History(arrayOf(signatureA, signatureB)) to
                selection.copy(certs = listOf(pinB.value)),
        )

        for ((signatureModel, expected) in signatureModels) {
            val useCase = ShizukuManagerIdentityUseCase(getSignatureInfo = { signatureModel })
            assertThat(useCase.createShizukuManager(packageName)).isEqualTo(expected)
        }
    }

    test("multiple signer selection pins every certificate") {
        val signatureModels = listOf(
            PackageSignatureInfo.MultipleSigners(arrayOf(signatureA)) to selection.copy(multipleSigners = true),
            PackageSignatureInfo.MultipleSigners(arrayOf(signatureA, signatureB)) to
                selection.copy(certs = listOf(pinA.value, pinB.value), multipleSigners = true),
        )

        for ((signatureModel, expected) in signatureModels) {
            val useCase = ShizukuManagerIdentityUseCase(getSignatureInfo = { signatureModel })
            assertThat(useCase.createShizukuManager(packageName)).isEqualTo(expected)
        }
    }

    test("selection returns null when signatures cannot be read") {
        val useCase = ShizukuManagerIdentityUseCase(getSignatureInfo = { null })

        assertThat(useCase.createShizukuManager(packageName)).isNull()
    }
})
