package fe.linksheet.activity.onboarding

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.linksheet.compose.theme.HkGroteskFontFamily
import app.linksheet.feature.shizuku.service.ShizukuStatus
import app.linksheet.feature.shizuku.ui.ShizukuManagerSettingsRoute
import app.linksheet.feature.shizuku.usecase.ShizukuStatusUseCase
import fe.composekit.preference.BooleanVmPref
import fe.composekit.preference.collectAsStateWithLifecycle
import fe.linksheet.R


internal fun ShizukuStatus.stringRes(enabled: Boolean): Int {
    return when (this) {
        is ShizukuStatus.SelectedManagerNotInstalled -> R.string.onboarding_2_install_shizuku
        is ShizukuStatus.SelectedHasIncorrectSignature -> R.string.onboarding_2_select_manager
        is ShizukuStatus.RuntimeStatus if !running -> R.string.onboarding_2_start_shizuku
        is ShizukuStatus.RuntimeStatus if permission == false -> R.string.onboarding_2_request_shizuku_permission
        else -> if (enabled) R.string.onboarding_2_enable_shizuku else R.string.onboarding_2_shizuku_enabled
    }
}

@Composable
fun Screen2(
    useCase: ShizukuStatusUseCase,
    enableShizuku: BooleanVmPref,
    padding: PaddingValues,
    onNextClick: () -> Unit
) {
    val activity = LocalActivity.current!!
    val enabled by enableShizuku.collectAsStateWithLifecycle()
    var showManagerPicker by rememberSaveable { mutableStateOf(false) }

    val status by useCase.statusFlow.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED
    )

    if (showManagerPicker) {
        Dialog(
            onDismissRequest = { showManagerPicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            ShizukuManagerSettingsRoute(
                onBackPressed = { showManagerPicker = false },
//                onSelected = { showManagerPicker = false }
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxHeight(),
            contentPadding = PaddingValues(horizontal = 30.dp)
        ) {
            item {
                Text(
                    text = stringResource(id = R.string.onboarding_2_subtitle),
                    overflow = TextOverflow.Visible,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                    fontFamily = HkGroteskFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                shape = RoundedCornerShape(
                    topStart = 25.dp,
                    bottomStart = 0.dp,
                    topEnd = 25.dp,
                    bottomEnd = 0.dp
                )
            ) {
                Column(modifier = Modifier.padding(all = 25.dp)) {
                    Text(
                        text = stringResource(id = R.string.onboarding_2_card_title),
                        overflow = TextOverflow.Visible,
                        fontSize = 20.sp,
                        fontFamily = HkGroteskFontFamily,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(5.dp))
                    Text(text = stringResource(id = R.string.onboarding_2_card_explainer))
                    Spacer(modifier = Modifier.height(10.dp))


                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Button(
                            modifier = Modifier.height(50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            onClick = {
                                when(status) {
                                    is ShizukuStatus.SelectedManagerNotInstalled -> useCase.openShizukuWeb(activity)
                                    is ShizukuStatus.SelectedHasIncorrectSignature -> showManagerPicker = true
                                    is ShizukuStatus.RuntimeStatus if !(status as ShizukuStatus.RuntimeStatus).running -> useCase.startManager(activity)
                                    is ShizukuStatus.RuntimeStatus if (status as ShizukuStatus.RuntimeStatus).permission == false -> useCase.requestPermission()
                                    else -> if(!enabled) enableShizuku(true) else onNextClick()
                                }
                            }
                        ) {
                            Text(text = stringResource(id = status.stringRes(enabled)))
                        }

                        TextButton(onClick = onNextClick) {
                            Text(text = stringResource(id = R.string.onboarding_2_skip_button))
                        }
                    }

                    TextButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { showManagerPicker = true }
                    ) {
                        Text(text = stringResource(id = R.string.onboarding_2_select_manager))
                    }
                }
            }
        }
    }
}
