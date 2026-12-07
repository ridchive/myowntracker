package com.ridchive.myowntracker.data.fake

import com.ridchive.myowntracker.domain.repository.PreferencesRepository
import com.ridchive.myowntracker.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FakePreferencesRepository @Inject constructor() : PreferencesRepository {

    private val themeModeFlow = MutableStateFlow(AppThemeMode.SYSTEM)

    override fun observeThemeMode(): Flow<AppThemeMode> = themeModeFlow

    override suspend fun setThemeMode(mode: AppThemeMode) {
        themeModeFlow.value = mode
    }
}
