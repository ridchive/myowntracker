package com.ridchive.myowntracker.domain.repository

import com.ridchive.myowntracker.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow

interface PreferencesRepository {
    fun observeThemeMode(): Flow<AppThemeMode>
    suspend fun setThemeMode(mode: AppThemeMode)
}
