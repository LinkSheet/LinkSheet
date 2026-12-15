package app.linksheet.feature.shizuku.usecase

import android.content.pm.HexSha256Hash
import android.content.pm.PackageSignatureCheckResult
import android.content.pm.PackageSignatureInfo
import android.content.pm.StoredSignature
import android.content.pm.checkSignature
import app.linksheet.feature.shizuku.preference.ShizukuManager
import fe.linksheet.util.CryptoUtil
import fe.std.result.isFailure
import fe.std.result.tryCatch

sealed interface ManagerCheck {
    data object NotSelected : ManagerCheck
    data class Verified(val packageName: String) : ManagerCheck
    data object NotInstalled : ManagerCheck
    data object CertMismatch : ManagerCheck
}

internal val ManagerCheck.isUsable: Boolean
    get() = this is ManagerCheck.Verified

class ShizukuManagerIdentityUseCase(
    private val getSignatureInfo: (String) -> PackageSignatureInfo?,
) {
    fun checkManager(selection: ShizukuManager?): ManagerCheck {
        if (selection == null) return ManagerCheck.NotSelected
        val storedSignature = selection.toStoredSignature() ?: return ManagerCheck.CertMismatch
        val signatureInfo = getSignatureInfo(selection.packageName) ?: return ManagerCheck.NotInstalled

        val checkResult = checkSignature(signatureInfo, storedSignature)
        return when (checkResult) {
            PackageSignatureCheckResult.Valid -> ManagerCheck.Verified(selection.packageName)
            is PackageSignatureCheckResult.ValidButRotated -> ManagerCheck.Verified(selection.packageName)
            PackageSignatureCheckResult.NotInstalled -> ManagerCheck.NotInstalled
            PackageSignatureCheckResult.Mismatch -> ManagerCheck.CertMismatch
            PackageSignatureCheckResult.Incompatible -> ManagerCheck.CertMismatch
        }
    }

    fun createShizukuManager(packageName: String): ShizukuManager? {
        val signatureInfo = getSignatureInfo(packageName) ?: return null
        require(packageName.isNotBlank()) { "Package name must not be blank" }

        return when (signatureInfo) {
            is PackageSignatureInfo.History -> {
                val latestSignature = signatureInfo.signatures.last()
                val cert = CryptoUtil.sha256Hex(latestSignature.toByteArray())
                ShizukuManager(packageName, listOf(cert), multipleSigners = false)
            }

            is PackageSignatureInfo.MultipleSigners -> {
                val certs = signatureInfo.signatures.map { signature ->
                    CryptoUtil.sha256Hex(signature.toByteArray())
                }
                ShizukuManager(packageName, certs, multipleSigners = true)
            }
        }
    }

    private fun ShizukuManager.toStoredSignature(): StoredSignature? {
        if (packageName.isBlank() || certs.isEmpty()) return null
        if (!multipleSigners && certs.size != 1) return null

        val result = tryCatch { certs.map(::HexSha256Hash) }
        if (result.isFailure()) return null
        val hashes = result.value

        return if (multipleSigners) {
            StoredSignature.MultipleSigners(hashes)
        } else {
            StoredSignature.SingleSigner(hashes.single())
        }
    }
}
