package ir.nursing.nims.student.core.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ir.nursing.nims.student.data.repository.AuthRepositoryImpl
import ir.nursing.nims.student.data.repository.LogbookRepositoryImpl
import ir.nursing.nims.student.data.repository.MessageRepositoryImpl
import ir.nursing.nims.student.data.repository.PerformanceRepositoryImpl
import ir.nursing.nims.student.data.repository.ProfileRepositoryImpl
import ir.nursing.nims.student.data.repository.SessionRepositoryImpl
import ir.nursing.nims.student.data.repository.SkillRepositoryImpl
import ir.nursing.nims.student.data.repository.SyncRepositoryImpl
import ir.nursing.nims.student.domain.repository.AuthRepository
import ir.nursing.nims.student.domain.repository.LogbookRepository
import ir.nursing.nims.student.domain.repository.MessageRepository
import ir.nursing.nims.student.domain.repository.PerformanceRepository
import ir.nursing.nims.student.domain.repository.ProfileRepository
import ir.nursing.nims.student.domain.repository.SessionRepository
import ir.nursing.nims.student.domain.repository.SkillRepository
import ir.nursing.nims.student.domain.repository.SyncRepository

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    abstract fun bindProfileRepository(impl: ProfileRepositoryImpl): ProfileRepository

    @Binds
    abstract fun bindSessionRepository(impl: SessionRepositoryImpl): SessionRepository

    @Binds
    abstract fun bindSkillRepository(impl: SkillRepositoryImpl): SkillRepository

    @Binds
    abstract fun bindMessageRepository(impl: MessageRepositoryImpl): MessageRepository

    @Binds
    abstract fun bindLogbookRepository(impl: LogbookRepositoryImpl): LogbookRepository

    @Binds
    abstract fun bindSyncRepository(impl: SyncRepositoryImpl): SyncRepository

    @Binds
    abstract fun bindPerformanceRepository(impl: PerformanceRepositoryImpl): PerformanceRepository
}
