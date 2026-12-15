package app.linksheet.feature.shizuku.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.linksheet.api.preference.AppPreferenceRepository
import app.linksheet.feature.shizuku.preference.ShizukuPreferences
import app.linksheet.feature.shizuku.service.ShizukuManagementService
import app.linksheet.feature.shizuku.usecase.ShizukuManagerIdentityUseCase
import app.linksheet.feature.shizuku.usecase.ShizukuManagerUseCase
import app.linksheet.feature.shizuku.usecase.ShizukuStatusUseCase
import fe.composekit.core.AndroidVersion
import fe.composekit.preference.asFlow
import fe.std.result.StdResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ShizukuSettingsViewModel(
    preferenceRepository: AppPreferenceRepository,
    shizukuPreferences: ShizukuPreferences,
    val statusUseCase: ShizukuStatusUseCase,
    private val shizukuManagementService: ShizukuManagementService,
    private val managerUseCase: ShizukuManagerUseCase,
    identityUseCase: ShizukuManagerIdentityUseCase,
    private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    val enableShizuku = preferenceRepository.asViewModelState(shizukuPreferences.enable)

    private val selectedManager = preferenceRepository.asFlow(shizukuPreferences.manager)
    val managerAppInfo = identityUseCase.observeManagers(selectedManager)
        .map { manager -> manager?.let(managerUseCase::getInfo) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(0),
            initialValue = null
        )
    val autoDisableLinkHandling = preferenceRepository.asViewModelState(shizukuPreferences.autoDisableLinkHandling)

    fun enqueueResetAppLinks(resultHandler: (StdResult<Int>) -> Unit) {
        if (!AndroidVersion.isAtLeastApi31S()) return
        viewModelScope.launch {
            withContext(ioDispatcher) {
                shizukuManagementService.reset(resultHandler)
            }
        }
    }
}
