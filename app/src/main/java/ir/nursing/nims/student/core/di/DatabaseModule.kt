package ir.nursing.nims.student.core.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import ir.nursing.nims.student.core.offline.ConflictBackupDao
import ir.nursing.nims.student.core.offline.OutboxDao
import ir.nursing.nims.student.data.local.NimsDatabase
import ir.nursing.nims.student.data.local.daos.LogbookDao
import ir.nursing.nims.student.data.local.daos.MessageDao
import ir.nursing.nims.student.data.local.daos.SessionDao
import ir.nursing.nims.student.data.local.daos.SkillDao
import ir.nursing.nims.student.data.local.daos.SkillRecordDao
import ir.nursing.nims.student.data.local.daos.SyncMetaDao
import ir.nursing.nims.student.data.local.daos.UserDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): NimsDatabase =
        Room.databaseBuilder(context, NimsDatabase::class.java, "nims.db")
            // نسخهٔ ۱ پایگاه‌داده است؛ در تغییر schema داده‌های کش بازسازی می‌شوند
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideLogbookDao(database: NimsDatabase): LogbookDao = database.logbookDao()

    @Provides
    fun provideSkillRecordDao(database: NimsDatabase): SkillRecordDao = database.skillRecordDao()

    @Provides
    fun provideSessionDao(database: NimsDatabase): SessionDao = database.sessionDao()

    @Provides
    fun provideSkillDao(database: NimsDatabase): SkillDao = database.skillDao()

    @Provides
    fun provideMessageDao(database: NimsDatabase): MessageDao = database.messageDao()

    @Provides
    fun provideUserDao(database: NimsDatabase): UserDao = database.userDao()

    @Provides
    fun provideSyncMetaDao(database: NimsDatabase): SyncMetaDao = database.syncMetaDao()

    @Provides
    fun provideOutboxDao(database: NimsDatabase): OutboxDao = database.outboxDao()

    @Provides
    fun provideConflictBackupDao(database: NimsDatabase): ConflictBackupDao = database.conflictBackupDao()
}
