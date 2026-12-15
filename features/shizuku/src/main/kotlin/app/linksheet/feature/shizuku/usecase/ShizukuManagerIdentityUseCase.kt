package app.linksheet.feature.shizuku.usecase

import app.linksheet.feature.shizuku.preference.ShizukuManager
import fe.composekit.core.*
import app.linksheet.util.CryptoUtil
import fe.std.result.isFailure
import fe.std.result.tryCatch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

sealed interface ShizukuManagerIdentity {
    data object NotSelected : ShizukuManagerIdentity
    data class Verified(val packageName: String) : ShizukuManagerIdentity
    data object NotInstalled : ShizukuManagerIdentity
    data object CertMismatch : ShizukuManagerIdentity
}

internal val ShizukuManagerIdentity.isUsable: Boolean
    get() = this is ShizukuManagerIdentity.Verified

data class ShizukuManagerWithIdentity(
    val manager: ShizukuManager,
    val identity: ShizukuManagerIdentity,
)

class ShizukuManagerIdentityUseCase internal constructor(
    private val getSignatureInfo: (String) -> PackageSignatureInfo?,
) {
    fun observeManagers(
        managers: Flow<ShizukuManager>,
    ): Flow<ShizukuManager?> {
        return observeManagersWithIdentity(managers).map { result ->
            result.manager.takeIf { result.identity is ShizukuManagerIdentity.Verified }
        }
    }

    fun observeManagersWithIdentity(
        managers: Flow<ShizukuManager>,
    ): Flow<ShizukuManagerWithIdentity> {
        return managers.map { manager ->
            ShizukuManagerWithIdentity(manager, checkManager(manager))
        }
    }

    fun checkManager(selection: ShizukuManager?): ShizukuManagerIdentity {
        if (selection == null) return ShizukuManagerIdentity.NotSelected
        val storedSignature = selection.toStoredSignature() ?: return ShizukuManagerIdentity.CertMismatch
        val signatureInfo = getSignatureInfo(selection.packageName) ?: return ShizukuManagerIdentity.NotInstalled

        val checkResult = checkSignature(signatureInfo, storedSignature)
        return when (checkResult) {
            PackageSignatureCheckResult.Valid -> ShizukuManagerIdentity.Verified(selection.packageName)
            is PackageSignatureCheckResult.ValidButRotated -> ShizukuManagerIdentity.Verified(selection.packageName)
            PackageSignatureCheckResult.NotInstalled -> ShizukuManagerIdentity.NotInstalled
            PackageSignatureCheckResult.Mismatch -> ShizukuManagerIdentity.CertMismatch
            PackageSignatureCheckResult.Incompatible -> ShizukuManagerIdentity.CertMismatch
        }
    }

    fun createShizukuManager(packageName: String): ShizukuManager? {
        val signatureInfo = getSignatureInfo(packageName) ?: return null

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
