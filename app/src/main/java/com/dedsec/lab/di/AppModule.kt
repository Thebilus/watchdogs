package com.dedsec.lab.di

import android.content.Context
import androidx.room.Room
import com.dedsec.lab.core.db.AuditDao
import com.dedsec.lab.core.db.ContactDao
import com.dedsec.lab.core.db.LabDatabase
import com.dedsec.lab.core.db.ModuleStatusDao
import com.dedsec.lab.core.db.TargetDao
import com.dedsec.lab.core.db.TokenDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): LabDatabase =
        Room.databaseBuilder(context, LabDatabase::class.java, "dedsec_lab.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun targetDao(db: LabDatabase): TargetDao = db.targetDao()
    @Provides fun tokenDao(db: LabDatabase): TokenDao = db.tokenDao()
    @Provides fun auditDao(db: LabDatabase): AuditDao = db.auditDao()
    @Provides fun contactDao(db: LabDatabase): ContactDao = db.contactDao()
    @Provides fun moduleDao(db: LabDatabase): ModuleStatusDao = db.moduleStatusDao()
}

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun okHttp(): OkHttpClient = OkHttpClient.Builder()
        .connectionPool(ConnectionPool(64, 5, TimeUnit.MINUTES))
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .followRedirects(false)
        .retryOnConnectionFailure(true)
        .build()
}
