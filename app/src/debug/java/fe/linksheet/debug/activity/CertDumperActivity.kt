package fe.linksheet.debug.activity

import android.content.Context
import android.content.pm.getSignatureInfo
import android.os.Bundle
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.linksheet.util.CryptoUtil
import com.google.gson.JsonObject
import fe.composekit.core.PackageSignatureInfo
import fe.gson.dsl.jsonArray
import fe.gson.dsl.jsonObject
import fe.linksheet.activity.BaseComponentActivity
import fe.linksheet.composable.ui.AppTheme
import org.koin.core.component.KoinComponent

class CertDumperActivity : BaseComponentActivity(), KoinComponent {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent(edgeToEdge = true) {
            AppTheme {
                Box(modifier = Modifier.systemBarsPadding()) {
                    Column(
                        modifier = Modifier.padding(all = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CertDumperScreen(this@CertDumperActivity)
                    }
                }
            }
        }
    }
}

@Composable
private fun CertDumperScreen(context: Context) {
    val packageName = rememberTextFieldState()
    var signatureText by remember { mutableStateOf("") }
    Button(onClick = {
        val signatureInfo = context.packageManager.getSignatureInfo(packageName.text.toString())
        signatureText = if (signatureInfo == null) {
            "<null>"
        } else {
            buildJson(signatureInfo).toString()
        }
    }) {
        Text(text = "Dump")
    }
    TextField(state = packageName)

    SelectionContainer {
        Text(text = signatureText)
    }
}


private fun buildJson(packageSignatureInfo: PackageSignatureInfo): JsonObject {
    val name = when (packageSignatureInfo) {
        is PackageSignatureInfo.History -> "history"
        is PackageSignatureInfo.MultipleSigners -> "multiple"
    }
    val signatures = when (packageSignatureInfo) {
        is PackageSignatureInfo.History -> packageSignatureInfo.signatures
        is PackageSignatureInfo.MultipleSigners -> packageSignatureInfo.signatures
    }
    val hexSha256Signatures = signatures.map { CryptoUtil.sha256Hex(it.toByteArray()) }
    return jsonObject {
        "name" += name
        "signatures" += jsonArray(hexSha256Signatures)
    }
}
