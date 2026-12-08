package com.ridchive.myowntracker.data.di

import com.ridchive.myowntracker.data.fake.FakeBackupRepository
import com.ridchive.myowntracker.data.fake.FakeHabitRepository
import com.ridchive.myowntracker.data.fake.FakePreferencesRepository
import com.ridchive.myowntracker.data.fake.FakeSpaceRepository
import com.ridchive.myowntracker.data.fake.FakeTaskRepository
import com.ridchive.myowntracker.domain.repository.BackupRepository
import com.ridchive.myowntracker.domain.repository.HabitRepository
import com.ridchive.myowntracker.domain.repository.PreferencesRepository
import com.ridchive.myowntracker.domain.repository.SpaceRepository
import com.ridchive.myowntracker.domain.repository.TaskRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Layer 0/1/1.5 DI bindings pointing to in-memory Fake repositories.
 * Swapped cleanly to Room*Repository & DataStorePreferencesRepository in Layer 2.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindSpaceRepository(impl: FakeSpaceRepository): SpaceRepository

    @Binds
    @Singleton
    abstract fun bindHabitRepository(impl: FakeHabitRepository): HabitRepository

    @Binds
    @Singleton
    abstract fun bindTaskRepository(impl: FakeTaskRepository): TaskRepository

    @Binds
    @Singleton
    abstract fun bindBackupRepository(impl: FakeBackupRepository): BackupRepository

    @Binds
    @Singleton
    abstract fun bindPreferencesRepository(impl: FakePreferencesRepository): PreferencesRepository
}
