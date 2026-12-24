package app.linksheet.feature.shizuku.ui

import android.app.Activity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.linksheet.feature.shizuku.R
import app.linksheet.feature.shizuku.service.ShizukuStatus
import app.linksheet.feature.shizuku.service.allOk
import app.linksheet.feature.shizuku.usecase.ShizukuStatusUseCase
import fe.android.compose.icon.iconPainter
import fe.android.compose.text.StringResourceContent.Companion.textContent
import fe.composekit.component.card.AlertCard
import app.linksheet.compose.R as CommonR


@Composable
fun ShizukuCard(
    activity: Activity,
    useCase: ShizukuStatusUseCase,
    selectManager: () -> Unit,
) {
    val status by useCase.statusFlow.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED
    )

    ShizukuCardInternal(
        status = status,
        openWeb = { useCase.openShizukuWeb(activity) },
        requestPermission = useCase::requestPermission,
        openManager = { useCase.startManager(activity) },
        selectManager = selectManager,
    )
}

@Composable
private fun ShizukuCardInternal(
    status: ShizukuStatus,
    openWeb: () -> Unit,
    openManager: () -> Unit,
    requestPermission: () -> Unit,
    selectManager: () -> Unit,
) {
    AlertCard(
        onClick = {
            when (status) {
                is ShizukuStatus.SelectedManagerNotInstalled -> openWeb()
                is ShizukuStatus.SelectedHasIncorrectSignature -> selectManager()
                is ShizukuStatus.RuntimeStatus if !status.running -> openManager()
                is ShizukuStatus.RuntimeStatus if status.permission == false -> requestPermission()
                else -> {}
            }
        },
        colors = CardDefaults.cardColors(
            containerColor = if (status.allOk) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.tertiaryContainer
        ),
        icon = if (status.allOk) Icons.Rounded.Check.iconPainter else Icons.Rounded.Warning.iconPainter,
        iconContentDescription = stringResource(if (status.allOk) CommonR.string.checkmark else CommonR.string.error),
        headline = textContent(R.string.shizuku_integration),
        subtitle = textContent(status.stringRes)
    )
}

internal val ShizukuStatus.stringRes: Int
    get() = when(this) {
        is ShizukuStatus.SelectedManagerNotInstalled -> R.string.shizuku_integration_not_setup_explainer
        is ShizukuStatus.SelectedHasIncorrectSignature-> R.string.settings_shizuku__text_signature_mismatch
        is ShizukuStatus.RuntimeStatus if !running -> R.string.shizuku_not_running_explainer
        is ShizukuStatus.RuntimeStatus if permission == false -> R.string.shizuku_integration_no_permission_explainer
        else -> R.string.shizuku_integration_enabled_explainer
    }
