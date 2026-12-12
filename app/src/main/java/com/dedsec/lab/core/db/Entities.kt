package com.dedsec.lab.core.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "authorized_targets")
data class TargetEntity(
    @PrimaryKey val targetId: String,
    val target: String,
    val scope: String,
    val publicKey: String,
    val encryptedPrivateKey: String?,
    val demo: Boolean,
    val createdAt: Long
)

@Entity(tableName = "authorization_tokens")
data class TokenEntity(
    @PrimaryKey val tokenId: String,
    val targetId: String,
    val target: String,
    val scope: String,
    val payload: String,
    val signature: String,
    val issuedAt: Long,
    val expiresAt: Long,
    val revoked: Boolean = false
)

@Entity(tableName = "audit_entries")
data class AuditEntity(
    @PrimaryKey(autoGenerate = true) val seq: Long = 0,
    val kind: String,
    val message: String,
    val payload: String,
    val prevHash: String,
    val signature: String,
    val hash: String,
    val createdAt: Long
)

@Entity(tableName = "consented_contacts")
data class ContactEntity(
    @PrimaryKey val email: String,
    val displayName: String,
    val consentToken: String,
    val canonical: String,
    val note: String,
    val consentedAt: Long
)

@Entity(tableName = "module_status")
data class ModuleStatusEntity(
    @PrimaryKey val module: String,
    val lastRun: Long,
    val findings: Int,
    val detail: String
)
