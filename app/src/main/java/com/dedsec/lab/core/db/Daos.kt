package com.dedsec.lab.core.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TargetDao {
    @Query("SELECT * FROM authorized_targets ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<TargetEntity>>

    @Query("SELECT * FROM authorized_targets ORDER BY createdAt DESC")
    suspend fun all(): List<TargetEntity>

    @Query("SELECT * FROM authorized_targets WHERE targetId = :id")
    suspend fun byId(id: String): TargetEntity?

    @Query("SELECT * FROM authorized_targets WHERE lower(target) = lower(:target) LIMIT 1")
    suspend fun byTarget(target: String): TargetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(target: TargetEntity)

    @Query("DELETE FROM authorized_targets WHERE targetId = :id")
    suspend fun delete(id: String)
}

@Dao
interface TokenDao {
    @Query("SELECT * FROM authorization_tokens ORDER BY issuedAt DESC")
    fun observeAll(): Flow<List<TokenEntity>>

    @Query("SELECT * FROM authorization_tokens WHERE tokenId = :id")
    suspend fun byId(id: String): TokenEntity?

    @Query("SELECT * FROM authorization_tokens WHERE revoked = 0 AND expiresAt > :now ORDER BY issuedAt DESC LIMIT 1")
    suspend fun latestValid(now: Long): TokenEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(token: TokenEntity)

    @Query("UPDATE authorization_tokens SET revoked = 1 WHERE tokenId = :id")
    suspend fun revoke(id: String)
}

@Dao
interface AuditDao {
    @Query("SELECT * FROM audit_entries ORDER BY seq ASC")
    fun observeAll(): Flow<List<AuditEntity>>

    @Query("SELECT * FROM audit_entries ORDER BY seq DESC LIMIT 1")
    suspend fun last(): AuditEntity?

    @Query("SELECT * FROM audit_entries ORDER BY seq ASC")
    suspend fun all(): List<AuditEntity>

    @Insert
    suspend fun insert(entry: AuditEntity): Long
}

@Dao
interface ContactDao {
    @Query("SELECT * FROM consented_contacts ORDER BY displayName")
    fun observeAll(): Flow<List<ContactEntity>>

    @Query("SELECT * FROM consented_contacts ORDER BY displayName")
    suspend fun all(): List<ContactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(contact: ContactEntity)

    @Query("DELETE FROM consented_contacts WHERE email = :email")
    suspend fun delete(email: String)
}

@Dao
interface ModuleStatusDao {
    @Query("SELECT * FROM module_status")
    fun observeAll(): Flow<List<ModuleStatusEntity>>

    @Query("SELECT * FROM module_status WHERE module = :module")
    suspend fun byId(module: String): ModuleStatusEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(status: ModuleStatusEntity)
}
