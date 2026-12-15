package app.linksheet.feature.shizuku.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.linksheet.api.preference.AppPreferenceRepository
import app.linksheet.feature.app.applist.AppListModel
import app.linksheet.feature.app.core.IAppInfo
import app.linksheet.feature.shizuku.preference.ShizukuPreferences
import app.linksheet.feature.shizuku.usecase.ShizukuManagerIdentityUseCase
import app.linksheet.feature.shizuku.usecase.ShizukuManagerUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class ShizukuManagerViewModel internal constructor(
    private val preferenceRepository: AppPreferenceRepository,
    private val shizukuPreferences: ShizukuPreferences,
    private val managerUseCase: ShizukuManagerUseCase,
    private val identityUseCase: ShizukuManagerIdentityUseCase,
) : ViewModel() {

    val appListModel by lazy {
        AppListModel(queryApps = managerUseCase::queryManagers, scope = viewModelScope)
    }

    val selectedManager = preferenceRepository.asViewModelState(shizukuPreferences.manager)
    val managerAppInfo = identityUseCase.observeManagers(selectedManager.stateFlow)
        .map { manager -> manager?.let(managerUseCase::getInfo) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(0),
            initialValue = null
        )

    fun select(app: IAppInfo): Boolean {
        val selection = identityUseCase.createShizukuManager(app.packageName) ?: return false
        selectedManager(selection)
        return true
    }
}
