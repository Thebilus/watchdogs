package com.dedsec.lab.core.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        TargetEntity::class,
        TokenEntity::class,
        AuditEntity::class,
        ContactEntity::class,
        ModuleStatusEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class LabDatabase : RoomDatabase() {
    abstract fun targetDao(): TargetDao
    abstract fun tokenDao(): TokenDao
    abstract fun auditDao(): AuditDao
    abstract fun contactDao(): ContactDao
    abstract fun moduleStatusDao(): ModuleStatusDao
}
